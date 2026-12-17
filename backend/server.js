import http from 'node:http';
import { URL, pathToFileURL } from 'node:url';

/**
 * GREENLEAF Production Backend Geocoding Proxy (Node 20+ zero-dependency HTTP service).
 *
 * Security & Deployment Controls:
 * 1. Binds to 0.0.0.0 and listens on process.env.PORT (Render-compatible) with graceful shutdown.
 * 2. Reads FIREBASE_PROJECT_ID, YANDEX_GEOCODER_SERVER_API_KEY, and ALLOWED_ORIGINS strictly
 *    from environment variables—never hardcoding credentials or project identifiers.
 * 3. Authenticates geocoding callers using Firebase ID Tokens (`Authorization: Bearer <token>`)
 *    verified against Google Secure Token / Firebase aud, iss, and exp claims.
 * 4. Enforces per-UID sliding-window rate limiting (60 requests/minute) with bounded memory.
 * 5. Enforces Uzbekistan geographic bounds (lat 37.0..45.6, lon 56.0..73.2) and query sanitization.
 * 6. Exposes GET /health returning only `{ "status": "ok" }` with zero secrets or PII.
 */

const RATE_WINDOW_MS = 60_000;
const RATE_LIMIT_MAX = 60;
const MAX_RATE_BUCKETS = 10_000;
const UPSTREAM_TIMEOUT_MS = 5_000;

export function resolveConfig(overrides = {}) {
  const rawPort = overrides.port ?? process.env.PORT;
  const parsedPort = Number(rawPort);
  const port = Number.isInteger(parsedPort) && parsedPort > 0 && parsedPort <= 65_535 ? parsedPort : 10_000;

  const host = String(overrides.host ?? process.env.HOST ?? '0.0.0.0').trim() || '0.0.0.0';
  const firebaseProjectId = String(overrides.firebaseProjectId ?? process.env.FIREBASE_PROJECT_ID ?? '').trim();
  const yandexServerKey = String(overrides.yandexServerKey ?? process.env.YANDEX_GEOCODER_SERVER_API_KEY ?? '').trim();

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

export async function verifyFirebaseBearerToken(authHeader, firebaseProjectId, fetchImpl = fetch) {
  if (!firebaseProjectId || typeof authHeader !== 'string' || !authHeader.startsWith('Bearer ')) {
    return null;
  }
  const idToken = authHeader.slice('Bearer '.length).trim();
  if (!idToken || idToken.length > 4096 || /\s/.test(idToken)) {
    return null;
  }

  const url = new URL('https://oauth2.googleapis.com/tokeninfo');
  url.searchParams.set('id_token', idToken);

  let resp;
  try {
    resp = await fetchImpl(url.toString(), {
      method: 'GET',
      signal: AbortSignal.timeout(UPSTREAM_TIMEOUT_MS),
    });
  } catch {
    return null;
  }
  if (!resp || !resp.ok) return null;

  const claims = await resp.json().catch(() => null);
  if (!claims || typeof claims !== 'object') return null;

  if (claims.aud !== firebaseProjectId) {
    return null;
  }
  if (claims.iss && claims.iss !== `https://securetoken.google.com/${firebaseProjectId}`) {
    return null;
  }
  if (claims.exp !== undefined) {
    const expMs = Number(claims.exp) * 1000;
    if (!Number.isFinite(expMs) || expMs <= Date.now()) {
      return null;
    }
  }

  const uid = String(claims.user_id || claims.sub || '').trim();
  if (!uid) return null;

  return {
    uid,
    emailVerified: claims.email_verified === 'true' || claims.email_verified === true,
  };
}

function buildSecurityHeaders(req, allowedOrigins) {
  const headers = {
    'Content-Type': 'application/json; charset=utf-8',
    'Cache-Control': 'no-store',
    'X-Content-Type-Options': 'nosniff',
    'X-Frame-Options': 'DENY',
    'Referrer-Policy': 'no-referrer',
  };

  const originHeader = typeof req.headers.origin === 'string' ? req.headers.origin.trim().replace(/\/+$/, '') : '';
  if (originHeader && allowedOrigins.has(originHeader)) {
    headers['Access-Control-Allow-Origin'] = originHeader;
    headers['Vary'] = 'Origin';
    headers['Access-Control-Allow-Methods'] = 'GET, HEAD, OPTIONS';
    headers['Access-Control-Allow-Headers'] = 'Authorization, Content-Type';
  }
  return headers;
}

function sendJson(req, res, status, body, allowedOrigins) {
  const headers = buildSecurityHeaders(req, allowedOrigins);
  res.writeHead(status, headers);
  if (req.method === 'HEAD') {
    res.end();
    return;
  }
  res.end(JSON.stringify(body));
}

export function createServer(options = {}) {
  const fetchImpl = options.fetchImpl || fetch;
  const rateBuckets = options.rateBuckets || defaultRateBuckets;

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

      if (req.method !== 'GET' || !['/api/v1/geocode/forward', '/api/v1/geocode/reverse'].includes(reqUrl.pathname)) {
        return sendJson(req, res, 404, { error: 'Not found' }, config.allowedOrigins);
      }

      const caller = await verifyFirebaseBearerToken(req.headers.authorization, config.firebaseProjectId, fetchImpl);
      if (!caller) {
        return sendJson(req, res, 401, { error: 'Authentication required' }, config.allowedOrigins);
      }

      if (!checkRateLimit(caller.uid, Date.now(), rateBuckets)) {
        return sendJson(req, res, 429, { error: 'Rate limit exceeded' }, config.allowedOrigins);
      }

      if (!config.yandexServerKey) {
        return sendJson(req, res, 503, { error: 'Geocoding service temporarily unavailable' }, config.allowedOrigins);
      }

      if (reqUrl.pathname === '/api/v1/geocode/forward') {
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

      if (reqUrl.pathname === '/api/v1/geocode/reverse') {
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

export function startServer(options = {}) {
  const config = resolveConfig(options);
  const server = createServer(options);

  server.listen(config.port, config.host, () => {
    console.info(
      JSON.stringify({
        event: 'greenleaf_backend_started',
        host: config.host,
        port: config.port,
      })
    );
  });

  const shutdown = (signal) => {
    console.info(JSON.stringify({ event: 'greenleaf_backend_stopping', signal }));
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
