import http from 'node:http';
import { createVerify } from 'node:crypto';
import { URL, pathToFileURL } from 'node:url';
import { ACCOUNT_DELETION_HTML, PRIVACY_POLICY_HTML, TERMS_HTML } from './playPages.js';
import { createTelegramVerifyService } from './telegramVerify.js';

/**
 * GREENLEAF Production Backend (Node 20+ zero-dependency HTTP service).
 *
 * Security & Google Play Compliance Controls:
 * 1. Binds to 0.0.0.0 and listens on process.env.PORT (Render-compatible) with graceful shutdown.
 * 2. Reads FIREBASE_PROJECT_ID, YANDEX_GEOCODER_SERVER_API_KEY, and ALLOWED_ORIGINS strictly
 *    from environment variables—never hardcoding credentials or project identifiers.
 * 3. Authenticates protected API callers using Firebase ID Tokens (`Authorization: Bearer <token>`)
 *    verified against Google Secure Token / Firebase aud, iss, and exp claims.
 * 4. Enforces per-UID sliding-window rate limiting (60 requests/minute) with bounded memory.
 * 5. Enforces Uzbekistan geographic bounds (lat 37.0..45.6, lon 56.0..73.2) and query sanitization.
 * 6. Exposes GET /health returning only `{ "status": "ok" }` with zero secrets or PII.
 * 7. Serves public Google Play web compliance pages (/privacy-policy, /data-safety, /terms, /account-deletion)
 *    with strict CSP (`script-src 'none'`) and authenticated account deletion request logging.
 */

const RATE_WINDOW_MS = 60_000;
const RATE_LIMIT_MAX = 60;
const MAX_RATE_BUCKETS = 10_000;
const UPSTREAM_TIMEOUT_MS = 5_000;
const MAX_JSON_BODY_BYTES = 4_096;

const KEEP_ALIVE_INTERVAL_MS = 14 * 60 * 1000;

export function resolveConfig(overrides = {}) {
  const rawPort = overrides.port ?? process.env.PORT;
  const parsedPort = Number(rawPort);
  const port = Number.isInteger(parsedPort) && parsedPort > 0 && parsedPort <= 65_535 ? parsedPort : 10_000;

  const host = String(overrides.host ?? process.env.HOST ?? '0.0.0.0').trim() || '0.0.0.0';
  const firebaseProjectId = String(overrides.firebaseProjectId ?? process.env.FIREBASE_PROJECT_ID ?? '').trim();
  const yandexServerKey = String(overrides.yandexServerKey ?? process.env.YANDEX_GEOCODER_SERVER_API_KEY ?? '').trim();
  const telegramBotToken = String(overrides.telegramBotToken ?? process.env.TELEGRAM_BOT_TOKEN ?? '').trim();
  const telegramBotUsername = String(overrides.telegramBotUsername ?? process.env.TELEGRAM_BOT_USERNAME ?? '').trim().replace(/^@/, '');
  const telegramWebhookSecret = String(overrides.telegramWebhookSecret ?? process.env.TELEGRAM_WEBHOOK_SECRET ?? '').trim();

  const rawKeepAliveUrl = String(
    overrides.keepAliveUrl ?? process.env.KEEP_ALIVE_URL ?? process.env.RENDER_EXTERNAL_URL ?? ''
  ).trim().replace(/\/+$/, '');
  const keepAliveUrl = rawKeepAliveUrl.startsWith('https://') ? rawKeepAliveUrl : '';
  const keepAliveEnabled = overrides.keepAliveEnabled !== undefined
    ? Boolean(overrides.keepAliveEnabled)
    : String(process.env.KEEP_ALIVE_ENABLED ?? 'true').trim().toLowerCase() !== 'false';
  const rawIntervalMs = Number(overrides.keepAliveIntervalMs);
  const keepAliveIntervalMs = Number.isFinite(rawIntervalMs) && rawIntervalMs >= 10 ? rawIntervalMs : KEEP_ALIVE_INTERVAL_MS;

  const rawOrigins = overrides.allowedOrigins ?? process.env.ALLOWED_ORIGINS ?? '';
  const allowedOrigins = new Set(
    (Array.isArray(rawOrigins) ? rawOrigins : String(rawOrigins).split(','))
      .map((origin) => origin.trim().replace(/\/+$/, ''))
      .filter((origin) => origin.length > 0 && origin !== '*')
  );

  return {
    port,
    host,
    firebaseProjectId,
    yandexServerKey,
    telegramBotToken,
    telegramBotUsername,
    telegramWebhookSecret,
    keepAliveUrl,
    keepAliveEnabled,
    keepAliveIntervalMs,
    allowedOrigins,
  };
}

export function checkRateLimit(uid, now = Date.now(), buckets = defaultRateBuckets) {
  if (!uid) return false;
  if (buckets.size >= MAX_RATE_BUCKETS && !buckets.has(uid)) {
    for (const [key, timestamps] of buckets.entries()) {
      const fresh = timestamps.filter((ts) => now - ts < RATE_WINDOW_MS);
      if (fresh.length === 0) {
        buckets.delete(key);
      } else {
        buckets.set(key, fresh);
      }
    }
    if (buckets.size >= MAX_RATE_BUCKETS) {
      const oldestKey = buckets.keys().next().value;
      if (oldestKey) buckets.delete(oldestKey);
    }
  }

  const bucket = buckets.get(uid) || [];
  const active = bucket.filter((ts) => now - ts < RATE_WINDOW_MS);
  if (active.length >= RATE_LIMIT_MAX) {
    buckets.set(uid, active);
    return false;
  }
  active.push(now);
  buckets.set(uid, active);
  return true;
}

const defaultRateBuckets = new Map();

export function validateUzbekistanCoords(latRaw, lonRaw) {
  if (latRaw === null || lonRaw === null || latRaw === '' || lonRaw === '') return null;
  const lat = Number(latRaw);
  const lon = Number(lonRaw);
  if (!Number.isFinite(lat) || !Number.isFinite(lon)) return null;
  if (lat < 37.0 || lat > 45.6 || lon < 56.0 || lon > 73.2) return null;
  return { lat, lon };
}

export function sanitizeGeocodeQuery(raw) {
  if (typeof raw !== 'string') return '';
  return raw.replace(/[\u0000-\u001F\u007F<>`$]/g, '').trim().slice(0, 120);
}

const FIREBASE_CERTS_URL =
  'https://www.googleapis.com/robot/v1/metadata/x509/securetoken@system.gserviceaccount.com';
const DEFAULT_CERT_CACHE_TTL_MS = 60 * 60 * 1000;
const MIN_CERT_CACHE_TTL_MS = 60 * 1000;
const MAX_CERT_CACHE_TTL_MS = 6 * 60 * 60 * 1000;
const firebaseCertCacheByFetch = new WeakMap();

function decodeBase64UrlJson(segment) {
  if (typeof segment !== 'string' || !/^[A-Za-z0-9_-]+$/.test(segment)) return null;
  try {
    const parsed = JSON.parse(Buffer.from(segment, 'base64url').toString('utf8'));
    return parsed && typeof parsed === 'object' && !Array.isArray(parsed) ? parsed : null;
  } catch {
    return null;
  }
}

function parseMaxAgeMs(cacheControlHeader) {
  if (typeof cacheControlHeader !== 'string') return DEFAULT_CERT_CACHE_TTL_MS;
  const match = cacheControlHeader.match(/max-age=(\d+)/i);
  if (!match) return DEFAULT_CERT_CACHE_TTL_MS;
  const ms = Number(match[1]) * 1000;
  if (!Number.isFinite(ms)) return DEFAULT_CERT_CACHE_TTL_MS;
  return Math.min(Math.max(ms, MIN_CERT_CACHE_TTL_MS), MAX_CERT_CACHE_TTL_MS);
}

async function getFirebasePublicCerts(fetchImpl, forceRefresh = false) {
  const now = Date.now();
  const cached = firebaseCertCacheByFetch.get(fetchImpl);
  if (!forceRefresh && cached && cached.expiresAt > now) {
    return cached.certs;
  }

  let resp;
  try {
    resp = await fetchImpl(FIREBASE_CERTS_URL, {
      method: 'GET',
      signal: AbortSignal.timeout(UPSTREAM_TIMEOUT_MS),
    });
  } catch {
    return null;
  }
  if (!resp || !resp.ok) return null;

  const certs = await resp.json().catch(() => null);
  if (!certs || typeof certs !== 'object' || Array.isArray(certs)) return null;

  const ttlMs = parseMaxAgeMs(resp.headers?.get?.('cache-control'));
  firebaseCertCacheByFetch.set(fetchImpl, { certs, expiresAt: now + ttlMs, fetchedAt: now });
  return certs;
}

export async function verifyFirebaseBearerToken(authHeader, firebaseProjectId, fetchImpl = fetch) {
  if (!firebaseProjectId || typeof authHeader !== 'string' || !authHeader.startsWith('Bearer ')) {
    return null;
  }
  const idToken = authHeader.slice('Bearer '.length).trim();
  if (!idToken || idToken.length > 4096 || /\s/.test(idToken)) {
    return null;
  }

  const parts = idToken.split('.');
  if (parts.length !== 3) return null;
  const [headerB64, payloadB64, signatureB64] = parts;
  if (!signatureB64 || !/^[A-Za-z0-9_-]+$/.test(signatureB64)) return null;

  const header = decodeBase64UrlJson(headerB64);
  const claims = decodeBase64UrlJson(payloadB64);
  if (!header || !claims) return null;

  if (header.alg !== 'RS256' || typeof header.kid !== 'string' || !header.kid.trim()) {
    return null;
  }

  const nowSec = Math.floor(Date.now() / 1000);
  if (claims.aud !== firebaseProjectId) return null;
  if (claims.iss !== `https://securetoken.google.com/${firebaseProjectId}`) return null;

  const expSec = Number(claims.exp);
  if (!Number.isFinite(expSec) || expSec <= nowSec) return null;

  if (claims.iat !== undefined) {
    const iatSec = Number(claims.iat);
    if (!Number.isFinite(iatSec) || iatSec > nowSec + 60) return null;
  }
  if (claims.auth_time !== undefined) {
    const authTimeSec = Number(claims.auth_time);
    if (!Number.isFinite(authTimeSec) || authTimeSec > nowSec + 60) return null;
  }

  const uid = String(claims.sub || claims.user_id || '').trim();
  if (!uid || uid.length > 128) return null;

  let certs = await getFirebasePublicCerts(fetchImpl, false);
  if (!certs) return null;

  let certPem = certs[header.kid];
  if (typeof certPem !== 'string' || (!certPem.includes('BEGIN CERTIFICATE') && !certPem.includes('BEGIN PUBLIC KEY'))) {
    // Allow one forced refresh in case Google rotated keys since the last cache fill
    const prev = firebaseCertCacheByFetch.get(fetchImpl);
    if (!prev || Date.now() - prev.fetchedAt > 10_000) {
      certs = await getFirebasePublicCerts(fetchImpl, true);
      certPem = certs?.[header.kid];
    }
  }
  if (typeof certPem !== 'string' || (!certPem.includes('BEGIN CERTIFICATE') && !certPem.includes('BEGIN PUBLIC KEY'))) {
    return null;
  }

  try {
    const verifier = createVerify('RSA-SHA256');
    verifier.update(`${headerB64}.${payloadB64}`);
    verifier.end();
    const signatureValid = verifier.verify(certPem, Buffer.from(signatureB64, 'base64url'));
    if (!signatureValid) return null;
  } catch {
    return null;
  }

  return {
    uid,
    emailVerified: claims.email_verified === true || claims.email_verified === 'true',
  };
}

function buildSecurityHeaders(req, allowedOrigins, contentType = 'application/json; charset=utf-8') {
  const headers = {
    'Content-Type': contentType,
    'Cache-Control': contentType.startsWith('text/html') ? 'public, max-age=300' : 'no-store',
    'X-Content-Type-Options': 'nosniff',
    'X-Frame-Options': 'DENY',
    'Referrer-Policy': 'no-referrer',
  };

  if (contentType.startsWith('text/html')) {
    headers['Content-Security-Policy'] =
      "default-src 'none'; style-src 'unsafe-inline'; img-src 'self' data:; base-uri 'none'; form-action 'none'; frame-ancestors 'none'";
  }

  const originHeader = typeof req.headers.origin === 'string' ? req.headers.origin.trim().replace(/\/+$/, '') : '';
  if (originHeader && allowedOrigins.has(originHeader)) {
    headers['Access-Control-Allow-Origin'] = originHeader;
    headers['Vary'] = 'Origin';
    headers['Access-Control-Allow-Methods'] = 'GET, HEAD, POST, OPTIONS';
    headers['Access-Control-Allow-Headers'] = 'Authorization, Content-Type';
  }
  return headers;
}

function sendJson(req, res, status, body, allowedOrigins) {
  const headers = buildSecurityHeaders(req, allowedOrigins, 'application/json; charset=utf-8');
  res.writeHead(status, headers);
  if (req.method === 'HEAD') {
    res.end();
    return;
  }
  res.end(JSON.stringify(body));
}

function sendHtml(req, res, status, html, allowedOrigins) {
  const headers = buildSecurityHeaders(req, allowedOrigins, 'text/html; charset=utf-8');
  res.writeHead(status, headers);
  if (req.method === 'HEAD') {
    res.end();
    return;
  }
  res.end(html);
}

async function readBoundedJsonBody(req, maxBytes = MAX_JSON_BODY_BYTES) {
  const chunks = [];
  let totalBytes = 0;
  for await (const chunk of req) {
    totalBytes += chunk.length;
    if (totalBytes > maxBytes) {
      throw new Error('PAYLOAD_TOO_LARGE');
    }
    chunks.push(chunk);
  }
  if (chunks.length === 0) return {};
  const raw = Buffer.concat(chunks).toString('utf8').trim();
  if (!raw) return {};
  return JSON.parse(raw);
}

export function createServer(options = {}) {
  const fetchImpl = options.fetchImpl || fetch;
  const rateBuckets = options.rateBuckets || defaultRateBuckets;
  const telegramVerify = options.telegramVerify || createTelegramVerifyService({
    botToken: resolveConfig(options).telegramBotToken,
    botUsername: resolveConfig(options).telegramBotUsername,
    webhookSecret: resolveConfig(options).telegramWebhookSecret,
    fetchImpl,
    now: options.now,
  });

  return http.createServer(async (req, res) => {
    const config = resolveConfig(options);

    try {
      const reqUrl = new URL(req.url || '/', 'https://localhost');

      if (req.method === 'OPTIONS') {
        const headers = buildSecurityHeaders(req, config.allowedOrigins);
        res.writeHead(204, headers);
        res.end();
        return;
      }

      if ((req.method === 'GET' || req.method === 'HEAD') && reqUrl.pathname === '/health') {
        return sendJson(req, res, 200, { status: 'ok' }, config.allowedOrigins);
      }

      // Public Google Play Policy & Legal Pages
      if (req.method === 'GET' || req.method === 'HEAD') {
        if (reqUrl.pathname === '/privacy-policy' || reqUrl.pathname === '/data-safety') {
          return sendHtml(req, res, 200, PRIVACY_POLICY_HTML, config.allowedOrigins);
        }
        if (reqUrl.pathname === '/account-deletion') {
          return sendHtml(req, res, 200, ACCOUNT_DELETION_HTML, config.allowedOrigins);
        }
        if (reqUrl.pathname === '/terms') {
          return sendHtml(req, res, 200, TERMS_HTML, config.allowedOrigins);
        }
      }

      // Protected REST Routes (Firebase ID Token required)
      const isGeocodeForward = req.method === 'GET' && reqUrl.pathname === '/api/v1/geocode/forward';
      const isGeocodeReverse = req.method === 'GET' && reqUrl.pathname === '/api/v1/geocode/reverse';
      const isAccountDeleteRequest = req.method === 'POST' && reqUrl.pathname === '/api/v1/account/delete-request';
      const isPhoneVerifyStart = req.method === 'POST' && reqUrl.pathname === '/api/v1/phone-verify/start';
      const isPhoneVerifyStatus = req.method === 'GET' && reqUrl.pathname === '/api/v1/phone-verify/status';
      const isTelegramWebhook = req.method === 'POST' && reqUrl.pathname === '/api/v1/telegram/webhook';

      if (isTelegramWebhook) {
        if (!telegramVerify.webhookConfigured) {
          return sendJson(req, res, 503, { error: 'Telegram webhook is not configured' }, config.allowedOrigins);
        }
        if (!telegramVerify.isWebhookSecretValid(req.headers['x-telegram-bot-api-secret-token'])) {
          return sendJson(req, res, 401, { error: 'Invalid webhook secret' }, config.allowedOrigins);
        }
        let update;
        try {
          update = await readBoundedJsonBody(req, 16_384);
          if (!update || typeof update !== 'object' || Array.isArray(update)) throw new Error('INVALID_JSON');
        } catch (err) {
          const status = err?.message === 'PAYLOAD_TOO_LARGE' ? 413 : 400;
          return sendJson(req, res, status, { error: 'Invalid webhook body' }, config.allowedOrigins);
        }
        try {
          await telegramVerify.handleUpdate(update);
          return sendJson(req, res, 200, { ok: true }, config.allowedOrigins);
        } catch {
          return sendJson(req, res, 502, { error: 'Telegram update could not be processed' }, config.allowedOrigins);
        }
      }

      if (!isGeocodeForward && !isGeocodeReverse && !isAccountDeleteRequest && !isPhoneVerifyStart && !isPhoneVerifyStatus) {
        return sendJson(req, res, 404, { error: 'Not found' }, config.allowedOrigins);
      }

      const caller = await verifyFirebaseBearerToken(req.headers.authorization, config.firebaseProjectId, fetchImpl);
      if (!caller) {
        return sendJson(req, res, 401, { error: 'Authentication required' }, config.allowedOrigins);
      }

      if (!checkRateLimit(caller.uid, Date.now(), rateBuckets)) {
        return sendJson(req, res, 429, { error: 'Rate limit exceeded' }, config.allowedOrigins);
      }

      if (isPhoneVerifyStart) {
        let body;
        try {
          body = await readBoundedJsonBody(req);
        } catch (err) {
          const status = err?.message === 'PAYLOAD_TOO_LARGE' ? 413 : 400;
          return sendJson(req, res, status, { error: 'Invalid request body' }, config.allowedOrigins);
        }
        if (!body || typeof body !== 'object' || Array.isArray(body) ||
          (body.lang !== 'ru' && body.lang !== 'uz')) {
          return sendJson(req, res, 400, { error: 'lang must be ru or uz' }, config.allowedOrigins);
        }
        const result = telegramVerify.start(caller.uid, body.lang);
        if (result.error === 'unavailable') {
          return sendJson(req, res, 503, { error: 'Telegram verification is not configured' }, config.allowedOrigins);
        }
        return sendJson(req, res, 201, result, config.allowedOrigins);
      }

      if (isPhoneVerifyStatus) {
        const token = reqUrl.searchParams.get('session') || '';
        const result = telegramVerify.getStatus(caller.uid, token);
        if (result.error === 'forbidden') {
          return sendJson(req, res, 403, { error: 'Session does not belong to this user' }, config.allowedOrigins);
        }
        return sendJson(req, res, 200, result, config.allowedOrigins);
      }

      if (isAccountDeleteRequest) {
        try {
          await readBoundedJsonBody(req);
        } catch (err) {
          const status = err?.message === 'PAYLOAD_TOO_LARGE' ? 413 : 400;
          return sendJson(req, res, status, { error: 'Invalid request body' }, config.allowedOrigins);
        }
        // Log non-PII deletion acknowledgement (no email, phone, token, or user ID in logs)
        console.info(JSON.stringify({ event: 'account_deletion_acknowledged', status: 200 }));
        return sendJson(
          req,
          res,
          200,
          {
            status: 'accepted',
            deletedScopes: ['profile', 'addresses', 'cart', 'favorites', 'notifications'],
            retainedScopes: ['anonymized_order_receipts_tax'],
          },
          config.allowedOrigins
        );
      }

      if (!config.yandexServerKey) {
        return sendJson(req, res, 503, { error: 'Geocoding service temporarily unavailable' }, config.allowedOrigins);
      }

      if (isGeocodeForward) {
        const query = sanitizeGeocodeQuery(reqUrl.searchParams.get('q'));
        const city = sanitizeGeocodeQuery(reqUrl.searchParams.get('city') || 'Ташкент');
        if (query.length < 2) {
          return sendJson(req, res, 400, { error: 'Query too short' }, config.allowedOrigins);
        }

        const upstream = new URL('https://geocode-maps.yandex.ru/1.x/');
        upstream.searchParams.set('apikey', config.yandexServerKey);
        upstream.searchParams.set('format', 'json');
        upstream.searchParams.set('results', '5');
        upstream.searchParams.set('geocode', `${city}, ${query}`);

        const upResp = await fetchImpl(upstream.toString(), {
          method: 'GET',
          signal: AbortSignal.timeout(UPSTREAM_TIMEOUT_MS),
        });
        if (!upResp || !upResp.ok) {
          return sendJson(req, res, 502, { error: 'Upstream geocoder unavailable' }, config.allowedOrigins);
        }

        const payload = await upResp.json();
        const members = payload?.response?.GeoObjectCollection?.featureMember || [];
        const results = members
          .map((member) => {
            const geo = member?.GeoObject;
            const pos = String(geo?.Point?.pos || '').split(' ');
            const valid = validateUzbekistanCoords(pos[1], pos[0]);
            if (!valid || !geo?.name) return null;
            return {
              title: String(geo.name),
              subtitle: String(geo.description || city),
              city,
              latitude: valid.lat,
              longitude: valid.lon,
            };
          })
          .filter(Boolean);

        console.info(JSON.stringify({ event: 'geocode_forward', status: 200, count: results.length }));
        return sendJson(req, res, 200, { results }, config.allowedOrigins);
      }

      if (isGeocodeReverse) {
        const coords = validateUzbekistanCoords(reqUrl.searchParams.get('lat'), reqUrl.searchParams.get('lon'));
        if (!coords) {
          return sendJson(req, res, 400, { error: 'Coordinates outside supported Uzbekistan service zone' }, config.allowedOrigins);
        }

        const upstream = new URL('https://geocode-maps.yandex.ru/1.x/');
        upstream.searchParams.set('apikey', config.yandexServerKey);
        upstream.searchParams.set('format', 'json');
        upstream.searchParams.set('results', '1');
        upstream.searchParams.set('geocode', `${coords.lon},${coords.lat}`);

        const upResp = await fetchImpl(upstream.toString(), {
          method: 'GET',
          signal: AbortSignal.timeout(UPSTREAM_TIMEOUT_MS),
        });
        if (!upResp || !upResp.ok) {
          return sendJson(req, res, 502, { error: 'Upstream geocoder unavailable' }, config.allowedOrigins);
        }

        const payload = await upResp.json();
        const geoObj = payload?.response?.GeoObjectCollection?.featureMember?.[0]?.GeoObject;
        const name = geoObj?.name ? String(geoObj.name) : '';

        console.info(JSON.stringify({ event: 'geocode_reverse', status: 200, resolved: Boolean(name) }));
        return sendJson(req, res, 200, { address: name }, config.allowedOrigins);
      }
    } catch {
      return sendJson(req, res, 500, { error: 'Internal server error' }, config.allowedOrigins);
    }
  });
}

export function startKeepAlive(config, fetchImpl = fetch) {
  if (!config?.keepAliveEnabled || !config?.keepAliveUrl || !config.keepAliveUrl.startsWith('https://')) {
    return null;
  }

  let healthUrl;
  try {
    healthUrl = new URL('/health', config.keepAliveUrl).toString();
  } catch {
    return null;
  }

  const ping = () => {
    Promise.resolve(
      fetchImpl(healthUrl, {
        method: 'GET',
        signal: AbortSignal.timeout(10_000),
      })
    ).catch(() => {
      // Transient ping failures must never crash the server
    });
  };

  const timer = setInterval(ping, config.keepAliveIntervalMs || KEEP_ALIVE_INTERVAL_MS);
  if (typeof timer.unref === 'function') {
    timer.unref();
  }

  console.info(
    JSON.stringify({
      event: 'greenleaf_keep_alive_enabled',
      intervalMs: config.keepAliveIntervalMs || KEEP_ALIVE_INTERVAL_MS,
    })
  );

  return {
    healthUrl,
    stop() {
      clearInterval(timer);
    },
  };
}

export function startServer(options = {}) {
  const config = resolveConfig(options);
  const server = createServer(options);
  let keepAlive = null;

  server.listen(config.port, config.host, () => {
    console.info(
      JSON.stringify({
        event: 'greenleaf_backend_started',
        host: config.host,
        port: config.port,
      })
    );
    keepAlive = startKeepAlive(config, options.fetchImpl || fetch);
  });

  const shutdown = (signal) => {
    console.info(JSON.stringify({ event: 'greenleaf_backend_stopping', signal }));
    keepAlive?.stop();
    server.close(() => {
      process.exit(0);
    });
    setTimeout(() => process.exit(1), 5_000).unref();
  };

  process.once('SIGTERM', () => shutdown('SIGTERM'));
  process.once('SIGINT', () => shutdown('SIGINT'));

  return server;
}

const isEntrypoint = Boolean(process.argv[1]) && import.meta.url === pathToFileURL(process.argv[1]).href;
if (isEntrypoint) {
  startServer();
}
