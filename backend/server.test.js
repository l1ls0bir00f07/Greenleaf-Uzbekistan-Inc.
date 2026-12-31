import test from 'node:test';
import assert from 'node:assert/strict';
import { createSign, generateKeyPairSync } from 'node:crypto';
import {
  checkRateLimit,
  createServer,
  resolveConfig,
  sanitizeGeocodeQuery,
  startKeepAlive,
  verifyFirebaseBearerToken,
  validateUzbekistanCoords,
} from './server.js';

const FIREBASE_CERTS_URL =
  'https://www.googleapis.com/robot/v1/metadata/x509/securetoken@system.gserviceaccount.com';
const TEST_KID = 'test-firebase-kid-1';
const { publicKey: TEST_PUBLIC_KEY, privateKey: TEST_PRIVATE_KEY } = generateKeyPairSync('rsa', {
  modulusLength: 2048,
  publicKeyEncoding: { type: 'spki', format: 'pem' },
  privateKeyEncoding: { type: 'pkcs8', format: 'pem' },
});

function signTestFirebaseToken({
  uid = 'uid_test',
  aud = 'proj-greenleaf',
  iss = `https://securetoken.google.com/${aud}`,
  exp = Math.floor(Date.now() / 1000) + 3600,
  iat = Math.floor(Date.now() / 1000) - 10,
  emailVerified = true,
  kid = TEST_KID,
} = {}) {
  const headerB64 = Buffer.from(JSON.stringify({ alg: 'RS256', typ: 'JWT', kid })).toString('base64url');
  const payloadB64 = Buffer.from(JSON.stringify({
    aud,
    iss,
    sub: uid,
    user_id: uid,
    exp,
    iat,
    auth_time: iat,
    email_verified: emailVerified,
  })).toString('base64url');
  const signer = createSign('RSA-SHA256');
  signer.update(`${headerB64}.${payloadB64}`);
  signer.end();
  const signatureB64 = signer.sign(TEST_PRIVATE_KEY).toString('base64url');
  return `${headerB64}.${payloadB64}.${signatureB64}`;
}

function makeCertsResponse() {
  return {
    ok: true,
    headers: { get: (name) => (name.toLowerCase() === 'cache-control' ? 'public, max-age=3600' : null) },
    json: async () => ({ [TEST_KID]: TEST_PUBLIC_KEY }),
  };
}

test('resolveConfig binds to 0.0.0.0, honors PORT env, and has no hardcoded secrets or project IDs', () => {
  const prevPort = process.env.PORT;
  const prevProject = process.env.FIREBASE_PROJECT_ID;
  const prevYandex = process.env.YANDEX_GEOCODER_SERVER_API_KEY;
  try {
    delete process.env.PORT;
    delete process.env.FIREBASE_PROJECT_ID;
    delete process.env.YANDEX_GEOCODER_SERVER_API_KEY;

    const defaults = resolveConfig();
    assert.equal(defaults.host, '0.0.0.0');
    assert.equal(defaults.port, 10_000);
    assert.equal(defaults.firebaseProjectId, '');
    assert.equal(defaults.yandexServerKey, '');

    process.env.PORT = '4321';
    process.env.FIREBASE_PROJECT_ID = 'demo-project-id';
    const custom = resolveConfig();
    assert.equal(custom.port, 4321);
    assert.equal(custom.firebaseProjectId, 'demo-project-id');
  } finally {
    if (prevPort === undefined) delete process.env.PORT;
    else process.env.PORT = prevPort;
    if (prevProject === undefined) delete process.env.FIREBASE_PROJECT_ID;
    else process.env.FIREBASE_PROJECT_ID = prevProject;
    if (prevYandex === undefined) delete process.env.YANDEX_GEOCODER_SERVER_API_KEY;
    else process.env.YANDEX_GEOCODER_SERVER_API_KEY = prevYandex;
  }
});

test('validateUzbekistanCoords accepts Tashkent and rejects out-of-bounds or empty inputs', () => {
  const valid = validateUzbekistanCoords('41.3111', '69.2797');
  assert.deepEqual(valid, { lat: 41.3111, lon: 69.2797 });
  assert.equal(validateUzbekistanCoords('12.0', '69.2'), null);
  assert.equal(validateUzbekistanCoords('41.3', '120.0'), null);
  assert.equal(validateUzbekistanCoords('', '69.2'), null);
  assert.equal(validateUzbekistanCoords('not-a-number', '69.2'), null);
});

test('sanitizeGeocodeQuery strips control characters and caps length', () => {
  assert.equal(sanitizeGeocodeQuery('  пр. <Амира> `$Темура\u0000  '), 'пр. Амира Темура');
  assert.equal(sanitizeGeocodeQuery('a'.repeat(200)).length, 120);
});

test('checkRateLimit enforces 60 req/min per uid', () => {
  const buckets = new Map();
  const now = 1_700_000_000_000;
  for (let i = 0; i < 60; i += 1) {
    assert.equal(checkRateLimit('uid_rate_test', now + i, buckets), true);
  }
  assert.equal(checkRateLimit('uid_rate_test', now + 60, buckets), false);
  assert.equal(checkRateLimit('uid_rate_test', now + 61_000, buckets), true);
});

test('GET /health returns only basic status ok without secrets or PII', async () => {
  const srv = createServer({
    firebaseProjectId: 'test-project',
    yandexServerKey: 'secret-test-key',
  });
  await new Promise((resolve) => srv.listen(0, '0.0.0.0', resolve));
  try {
    const addr = srv.address();
    const res = await fetch(`http://127.0.0.1:${addr.port}/health`);
    assert.equal(res.status, 200);
    const json = await res.json();
    assert.deepEqual(json, { status: 'ok' });

    const headRes = await fetch(`http://127.0.0.1:${addr.port}/health`, { method: 'HEAD' });
    assert.equal(headRes.status, 200);
  } finally {
    await new Promise((resolve) => srv.close(resolve));
  }
});

test('verifyFirebaseBearerToken validates RS256 signature, aud, iss, exp, and fails closed when unconfigured', async () => {
  const validToken = signTestFirebaseToken({ uid: 'uid_abc', aud: 'proj-greenleaf', emailVerified: true });
  const expiredToken = signTestFirebaseToken({ uid: 'uid_abc', aud: 'proj-greenleaf', exp: Math.floor(Date.now() / 1000) - 60 });
  const tamperedToken = `${validToken.slice(0, -4)}AAAA`;
  const mockFetch = async (url) => {
    if (url === FIREBASE_CERTS_URL) return makeCertsResponse();
    throw new Error(`Unexpected URL: ${url}`);
  };

  assert.equal(await verifyFirebaseBearerToken(`Bearer ${validToken}`, '', mockFetch), null);
  assert.equal(await verifyFirebaseBearerToken(`Bearer ${validToken}`, 'other-project', mockFetch), null);
  assert.equal(await verifyFirebaseBearerToken(`Bearer ${expiredToken}`, 'proj-greenleaf', mockFetch), null);
  assert.equal(await verifyFirebaseBearerToken(`Bearer ${tamperedToken}`, 'proj-greenleaf', mockFetch), null);

  const caller = await verifyFirebaseBearerToken(`Bearer ${validToken}`, 'proj-greenleaf', mockFetch);
  assert.deepEqual(caller, { uid: 'uid_abc', emailVerified: true });
});

test('geocoding endpoints enforce Firebase auth, CORS allowlist, and Yandex proxy bounds', async () => {
  const geoToken = signTestFirebaseToken({ uid: 'uid_geo_1', aud: 'proj-greenleaf' });
  const mockFetch = async (url) => {
    if (url === FIREBASE_CERTS_URL) {
      return makeCertsResponse();
    }
    if (url.startsWith('https://geocode-maps.yandex.ru/1.x/')) {
      assert.ok(url.includes('apikey=server-yandex-key'));
      return {
        ok: true,
        json: async () => ({
          response: {
            GeoObjectCollection: {
              featureMember: [
                {
                  GeoObject: {
                    name: 'пр. Амира Темура, 107',
                    description: 'Ташкент, Узбекистан',
                    Point: { pos: '69.2846 41.3455' },
                  },
                },
                {
                  GeoObject: {
                    name: 'Outside Bounds Result',
                    description: 'London',
                    Point: { pos: '-0.1278 51.5074' },
                  },
                },
              ],
            },
          },
        }),
      };
    }
    throw new Error(`Unexpected upstream URL: ${url}`);
  };

  const srv = createServer({
    firebaseProjectId: 'proj-greenleaf',
    yandexServerKey: 'server-yandex-key',
    allowedOrigins: ['https://admin.greenleaf-example.com'],
    fetchImpl: mockFetch,
    rateBuckets: new Map(),
  });
  await new Promise((resolve) => srv.listen(0, '0.0.0.0', resolve));
  try {
    const addr = srv.address();
    const unauth = await fetch(`http://127.0.0.1:${addr.port}/api/v1/geocode/forward?q=Navoi`);
    assert.equal(unauth.status, 401);

    const forward = await fetch(`http://127.0.0.1:${addr.port}/api/v1/geocode/forward?q=Amir&city=Ташкент`, {
      headers: {
        Authorization: `Bearer ${geoToken}`,
        Origin: 'https://admin.greenleaf-example.com',
      },
    });
    assert.equal(forward.status, 200);
    assert.equal(forward.headers.get('access-control-allow-origin'), 'https://admin.greenleaf-example.com');
    const forwardBody = await forward.json();
    assert.equal(forwardBody.results.length, 1);
    assert.equal(forwardBody.results[0].title, 'пр. Амира Темура, 107');

    const reverse = await fetch(`http://127.0.0.1:${addr.port}/api/v1/geocode/reverse?lat=41.3455&lon=69.2846`, {
      headers: { Authorization: `Bearer ${geoToken}` },
    });
    assert.equal(reverse.status, 200);
    const reverseBody = await reverse.json();
    assert.equal(reverseBody.address, 'пр. Амира Темура, 107');
  } finally {
    await new Promise((resolve) => srv.close(resolve));
  }
});

test('geocoding endpoint returns 503 when YANDEX_GEOCODER_SERVER_API_KEY is missing', async () => {
  const token = signTestFirebaseToken({ uid: 'uid_nokey_1', aud: 'proj-greenleaf' });
  const mockFetch = async () => makeCertsResponse();

  const srv = createServer({
    firebaseProjectId: 'proj-greenleaf',
    yandexServerKey: '',
    fetchImpl: mockFetch,
    rateBuckets: new Map(),
  });
  await new Promise((resolve) => srv.listen(0, '0.0.0.0', resolve));
  try {
    const addr = srv.address();
    const res = await fetch(`http://127.0.0.1:${addr.port}/api/v1/geocode/reverse?lat=41.31&lon=69.27`, {
      headers: { Authorization: `Bearer ${token}` },
    });
    assert.equal(res.status, 503);
  } finally {
    await new Promise((resolve) => srv.close(resolve));
  }
});

test('Google Play compliance pages render bilingual CSP-protected HTML and deletion API verifies auth', async () => {
  const deleteToken = signTestFirebaseToken({ uid: 'uid_delete_1', aud: 'proj-greenleaf' });
  const mockFetch = async () => makeCertsResponse();

  const srv = createServer({
    firebaseProjectId: 'proj-greenleaf',
    yandexServerKey: '',
    fetchImpl: mockFetch,
    rateBuckets: new Map(),
  });
  await new Promise((resolve) => srv.listen(0, '0.0.0.0', resolve));
  try {
    const addr = srv.address();
    for (const path of ['/privacy-policy', '/data-safety', '/account-deletion', '/terms']) {
      const pageRes = await fetch(`http://127.0.0.1:${addr.port}${path}`);
      assert.equal(pageRes.status, 200);
      assert.match(pageRes.headers.get('content-type') || '', /text\/html/);
      assert.match(pageRes.headers.get('content-security-policy') || '', /default-src 'none'/);
      const html = await pageRes.text();
      assert.ok(html.includes('GREENLEAF'));
    }

    const unauthDelete = await fetch(`http://127.0.0.1:${addr.port}/api/v1/account/delete-request`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ reason: 'no_longer_needed' }),
    });
    assert.equal(unauthDelete.status, 401);

    const authDelete = await fetch(`http://127.0.0.1:${addr.port}/api/v1/account/delete-request`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${deleteToken}`,
      },
      body: JSON.stringify({ reason: 'privacy' }),
    });
    assert.equal(authDelete.status, 200);
    const delBody = await authDelete.json();
    assert.equal(delBody.status, 'accepted');
    assert.ok(Array.isArray(delBody.deletedScopes) && delBody.deletedScopes.includes('profile'));
  } finally {
    await new Promise((resolve) => srv.close(resolve));
  }
});

const OWNER_FIREBASE_TOKEN = signTestFirebaseToken({ uid: 'uid_owner', aud: 'proj-greenleaf' });
const OTHER_FIREBASE_TOKEN = signTestFirebaseToken({ uid: 'uid_other', aud: 'proj-greenleaf' });

async function createPhoneVerifyTestServer({ clock = () => Date.now() } = {}) {
  const telegramMessages = [];
  const mockFetch = async (url, init = {}) => {
    if (url === FIREBASE_CERTS_URL) {
      return makeCertsResponse();
    }
    if (url.startsWith('https://api.telegram.org/bot')) {
      telegramMessages.push(JSON.parse(init.body));
      return { ok: true };
    }
    throw new Error('Unexpected upstream URL');
  };
  const srv = createServer({
    firebaseProjectId: 'proj-greenleaf',
    telegramBotToken: 'test-bot-token',
    telegramBotUsername: 'greenleaf_test_bot',
    telegramWebhookSecret: 'test-webhook-secret',
    fetchImpl: mockFetch,
    rateBuckets: new Map(),
    now: clock,
  });
  await new Promise((resolve) => srv.listen(0, '127.0.0.1', resolve));
  return { srv, telegramMessages, baseUrl: `http://127.0.0.1:${srv.address().port}` };
}

async function startPhoneVerifySession(baseUrl, authToken = OWNER_FIREBASE_TOKEN) {
  return fetch(`${baseUrl}/api/v1/phone-verify/start`, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${authToken}`,
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({ lang: 'ru' }),
  });
}

async function sendTelegramUpdate(baseUrl, update, secret = 'test-webhook-secret') {
  return fetch(`${baseUrl}/api/v1/telegram/webhook`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(secret === null ? {} : { 'X-Telegram-Bot-Api-Secret-Token': secret }),
    },
    body: JSON.stringify(update),
  });
}

function telegramStartUpdate(token) {
  return {
    message: {
      chat: { id: 7001 },
      from: { id: 8001, language_code: 'ru' },
      text: `/start ${token}`,
    },
  };
}

function telegramContactUpdate(phoneNumber, userId = 8001) {
  return {
    message: {
      chat: { id: 7001 },
      from: { id: 8001, language_code: 'ru' },
      contact: { user_id: userId, phone_number: phoneNumber },
    },
  };
}

test('phone verification start requires Firebase auth and returns a Telegram bot URL', async () => {
  const { srv, baseUrl } = await createPhoneVerifyTestServer();
  try {
    const unauthenticated = await fetch(`${baseUrl}/api/v1/phone-verify/start`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ lang: 'ru' }),
    });
    assert.equal(unauthenticated.status, 401);

    const response = await startPhoneVerifySession(baseUrl);
    assert.equal(response.status, 201);
    const body = await response.json();
    assert.match(body.sessionId, /^[A-Za-z0-9_-]{32}$/);
    assert.equal(body.botUrl, `https://t.me/greenleaf_test_bot?start=${body.sessionId}`);
    assert.equal(body.expiresInSec, 300);
  } finally {
    await new Promise((resolve) => srv.close(resolve));
  }
});

test('Telegram webhook rejects absent and incorrect secret tokens', async () => {
  const { srv, baseUrl } = await createPhoneVerifyTestServer();
  try {
    assert.equal((await sendTelegramUpdate(baseUrl, {}, null)).status, 401);
    assert.equal((await sendTelegramUpdate(baseUrl, {}, 'incorrect-secret')).status, 401);
  } finally {
    await new Promise((resolve) => srv.close(resolve));
  }
});

test('Telegram contact verification rejects forwarded and non-Uzbek numbers, then verifies only its owner once', async () => {
  const { srv, baseUrl, telegramMessages } = await createPhoneVerifyTestServer();
  try {
    const startResponse = await startPhoneVerifySession(baseUrl);
    const { sessionId } = await startResponse.json();
    assert.equal((await sendTelegramUpdate(baseUrl, telegramStartUpdate(sessionId))).status, 200);
    assert.equal(telegramMessages.at(-1).reply_markup.keyboard[0][0].request_contact, true);

    const conflictingStart = {
      message: {
        chat: { id: 7002 },
        from: { id: 8002, language_code: 'ru' },
        text: `/start ${sessionId}`,
      },
    };
    assert.equal((await sendTelegramUpdate(baseUrl, conflictingStart)).status, 200);
    assert.match(telegramMessages.at(-1).text, /Сессия истекла/);

    assert.equal((await sendTelegramUpdate(baseUrl, telegramContactUpdate('+998901234567', 9999))).status, 200);
    assert.match(telegramMessages.at(-1).text, /Чужой контакт не принимается/);

    assert.equal((await sendTelegramUpdate(baseUrl, telegramContactUpdate('+1 202 555 0100'))).status, 200);
    assert.match(telegramMessages.at(-1).text, /номер телефона Узбекистана/);

    const pendingStatus = await fetch(`${baseUrl}/api/v1/phone-verify/status?session=${sessionId}`, {
      headers: { Authorization: `Bearer ${OWNER_FIREBASE_TOKEN}` },
    });
    assert.deepEqual(await pendingStatus.json(), { status: 'pending', phoneE164: null });

    assert.equal((await sendTelegramUpdate(baseUrl, telegramContactUpdate('998 (90) 123-45-67'))).status, 200);
    assert.deepEqual(telegramMessages.at(-1).reply_markup, { remove_keyboard: true });

    const otherUserStatus = await fetch(`${baseUrl}/api/v1/phone-verify/status?session=${sessionId}`, {
      headers: { Authorization: `Bearer ${OTHER_FIREBASE_TOKEN}` },
    });
    assert.equal(otherUserStatus.status, 403);

    const ownerStatus = await fetch(`${baseUrl}/api/v1/phone-verify/status?session=${sessionId}`, {
      headers: { Authorization: `Bearer ${OWNER_FIREBASE_TOKEN}` },
    });
    assert.equal(ownerStatus.status, 200);
    assert.deepEqual(await ownerStatus.json(), { status: 'verified', phoneE164: '+998901234567' });

    const replayStatus = await fetch(`${baseUrl}/api/v1/phone-verify/status?session=${sessionId}`, {
      headers: { Authorization: `Bearer ${OWNER_FIREBASE_TOKEN}` },
    });
    assert.deepEqual(await replayStatus.json(), { status: 'expired', phoneE164: null });
  } finally {
    await new Promise((resolve) => srv.close(resolve));
  }
});

test('phone verification sessions expire after five minutes', async () => {
  let now = Date.now();
  const { srv, baseUrl } = await createPhoneVerifyTestServer({ clock: () => now });
  try {
    const startResponse = await startPhoneVerifySession(baseUrl);
    const { sessionId } = await startResponse.json();
    now += 5 * 60 * 1000 + 1;
    const status = await fetch(`${baseUrl}/api/v1/phone-verify/status?session=${sessionId}`, {
      headers: { Authorization: `Bearer ${OWNER_FIREBASE_TOKEN}` },
    });
    assert.equal(status.status, 200);
    assert.deepEqual(await status.json(), { status: 'expired', phoneE164: null });
  } finally {
    await new Promise((resolve) => srv.close(resolve));
  }
});

test('Telegram webhook safely rejects malformed and oversized JSON bodies', async () => {
  const { srv, baseUrl } = await createPhoneVerifyTestServer();
  try {
    const headers = { 'X-Telegram-Bot-Api-Secret-Token': 'test-webhook-secret' };
    const malformed = await fetch(`${baseUrl}/api/v1/telegram/webhook`, {
      method: 'POST',
      headers,
      body: '{',
    });
    assert.equal(malformed.status, 400);
    const oversized = await fetch(`${baseUrl}/api/v1/telegram/webhook`, {
      method: 'POST',
      headers,
      body: 'x'.repeat(16_385),
    });
    assert.equal(oversized.status, 413);
  } finally {
    await new Promise((resolve) => srv.close(resolve));
  }
});

test('startKeepAlive pings HTTPS /health on interval and skips non-HTTPS or disabled configs', async () => {
  const pingUrls = [];
  const mockFetch = async (url) => {
    pingUrls.push(url);
    return { ok: true };
  };

  assert.equal(startKeepAlive(resolveConfig({ keepAliveUrl: 'http://example.com' }), mockFetch), null);
  assert.equal(
    startKeepAlive(resolveConfig({ keepAliveUrl: 'https://example.onrender.com', keepAliveEnabled: false }), mockFetch),
    null
  );

  const cfg = resolveConfig({
    keepAliveUrl: 'https://greenleaf-uzbekistan-inc.onrender.com/',
    keepAliveEnabled: true,
    keepAliveIntervalMs: 25,
  });
  assert.equal(cfg.keepAliveUrl, 'https://greenleaf-uzbekistan-inc.onrender.com');
  const handle = startKeepAlive(cfg, mockFetch);
  assert.ok(handle);
  try {
    assert.equal(handle.healthUrl, 'https://greenleaf-uzbekistan-inc.onrender.com/health');
    await new Promise((resolve) => setTimeout(resolve, 90));
    assert.ok(pingUrls.length >= 2);
    assert.ok(pingUrls.every((url) => url === 'https://greenleaf-uzbekistan-inc.onrender.com/health'));
  } finally {
    handle.stop();
  }
});

import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { createAdminAuthService } from './adminAuth.js';
import {
  createFirestoreAdminClient,
  fromFirestoreDoc,
  parseServiceAccountWithDiagnostics,
  sanitizePublicImageUrl,
  toFirestoreValue,
} from './firestoreAdmin.js';

test('sanitizePublicImageUrl allows HTTPS/HTTP and safe /uploads/ paths while rejecting local and script schemes', () => {
  assert.equal(sanitizePublicImageUrl('https://cdn.taven.uz/img/a.jpg'), 'https://cdn.taven.uz/img/a.jpg');
  assert.equal(sanitizePublicImageUrl('/uploads/img_abc123.png'), '/uploads/img_abc123.png');
  assert.equal(sanitizePublicImageUrl('file:///data/user/0/com.example/files/a.jpg'), '');
  assert.equal(sanitizePublicImageUrl('content://media/picker/1'), '');
  assert.equal(sanitizePublicImageUrl('javascript:alert(1)'), '');
  assert.equal(sanitizePublicImageUrl('/uploads/../server.js'), '');
});

test('Firestore REST value conversion round-trips primitives, arrays, and maps', () => {
  const sample = {
    name: 'products/prod_1',
    fields: {
      nameRu: toFirestoreValue('Крем'),
      priceUzs: toFirestoreValue(120000),
      active: toFirestoreValue(true),
      specs: toFirestoreValue(['Объём: 50 мл']),
      meta: toFirestoreValue({ featured: true }),
    },
  };
  const decoded = fromFirestoreDoc(sample);
  assert.equal(decoded.id, 'prod_1');
  assert.equal(decoded.nameRu, 'Крем');
  assert.equal(decoded.priceUzs, 120000);
  assert.equal(decoded.active, true);
  assert.deepEqual(decoded.specs, ['Объём: 50 мл']);
  assert.deepEqual(decoded.meta, { featured: true });
});

test('Admin Panel serves CSP-protected assets, enforces first-run setup lock, login, and safe image uploads', async () => {
  const tmpUploads = fs.mkdtempSync(path.join(os.tmpdir(), 'taven-uploads-test-'));
  const adminAuth = createAdminAuthService({ adminPassword: '', adminEmail: '' });
  const srv = createServer({
    firebaseProjectId: 'proj-greenleaf',
    adminAuth,
    uploadsDir: tmpUploads,
    rateBuckets: new Map(),
  });
  await new Promise((resolve) => srv.listen(0, '127.0.0.1', resolve));
  try {
    const baseUrl = `http://127.0.0.1:${srv.address().port}`;

    // Static admin assets with strict script CSP
    const htmlRes = await fetch(`${baseUrl}/admin`);
    assert.equal(htmlRes.status, 200);
    assert.match(htmlRes.headers.get('content-security-policy') || '', /script-src 'self'/);
    assert.match(await htmlRes.text(), /TAVEN/);

    // First-run setup flow locks itself after completion
    const statusBefore = await (await fetch(`${baseUrl}/api/v1/admin/auth/status`)).json();
    assert.equal(statusBefore.requiresSetup, true);

    const setupRes = await fetch(`${baseUrl}/api/v1/admin/auth/setup`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: 'owner@taven.uz', password: 'StrongPassword123!' }),
    });
    assert.equal(setupRes.status, 201);
    const { token } = await setupRes.json();
    assert.ok(token);

    const setupRepeat = await fetch(`${baseUrl}/api/v1/admin/auth/setup`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: 'attacker@taven.uz', password: 'OtherPassword123!' }),
    });
    assert.equal(setupRepeat.status, 403);

    // Wrong password rejected; valid password accepted
    const badLogin = await fetch(`${baseUrl}/api/v1/admin/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: 'owner@taven.uz', password: 'WrongPassword!' }),
    });
    assert.equal(badLogin.status, 401);

    const goodLogin = await fetch(`${baseUrl}/api/v1/admin/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: 'owner@taven.uz', password: 'StrongPassword123!' }),
    });
    assert.equal(goodLogin.status, 200);

    // Unauthenticated dashboard/upload rejected
    assert.equal((await fetch(`${baseUrl}/api/v1/admin/dashboard`)).status, 401);
    assert.equal(
      (await fetch(`${baseUrl}/api/v1/admin/upload-image`, { method: 'POST', body: Buffer.from('not-an-image') })).status,
      401
    );

    // Missing Firestore Service Account returns explicit 503 with safe non-secret diagnostics
    const dashRes = await fetch(`${baseUrl}/api/v1/admin/dashboard`, {
      headers: { Authorization: `Bearer ${token}` },
    });
    assert.equal(dashRes.status, 503);
    const dashBody = await dashRes.json();
    assert.equal(dashBody.diagnostics?.serviceAccountStatus, 'missing');
    assert.equal(dashBody.diagnostics?.hasProjectId, true);

    const publicCatRes = await fetch(`${baseUrl}/api/v1/public/catalog`);
    assert.equal(publicCatRes.status, 503);

    // Fake payload rejected by magic bytes check
    const fakeUpload = await fetch(`${baseUrl}/api/v1/admin/upload-image`, {
      method: 'POST',
      headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'image/png' },
      body: Buffer.from('this is plain text, not a png image!'),
    });
    assert.equal(fakeUpload.status, 415);

    // Valid PNG magic bytes accepted and served with nosniff
    const validPng = Buffer.from([
      0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a,
      0x00, 0x00, 0x00, 0x0d, 0x49, 0x48, 0x44, 0x52,
    ]);
    const okUpload = await fetch(`${baseUrl}/api/v1/admin/upload-image`, {
      method: 'POST',
      headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'image/png' },
      body: validPng,
    });
    assert.equal(okUpload.status, 201);
    const { relativeUrl } = await okUpload.json();
    assert.match(relativeUrl, /^\/uploads\/img_[a-f0-9]+\.png$/);

    const servedImg = await fetch(`${baseUrl}${relativeUrl}`);
    assert.equal(servedImg.status, 200);
    assert.equal(servedImg.headers.get('content-type'), 'image/png');
    assert.equal(servedImg.headers.get('x-content-type-options'), 'nosniff');

    // Path traversal blocked
    const traversal = await fetch(`${baseUrl}/uploads/..%2Fserver.js`);
    assert.equal(traversal.status, 404);
  } finally {
    await new Promise((resolve) => srv.close(resolve));
    fs.rmSync(tmpUploads, { recursive: true, force: true });
  }
});

test('parseServiceAccountWithDiagnostics tolerates Render paste formats and empty projectId falls back to key', () => {
  const sample = {
    type: 'service_account',
    project_id: 'proj-from-key',
    client_email: 'admin@proj-from-key.iam.gserviceaccount.com',
    private_key: '-----BEGIN PRIVATE KEY-----\nABC123\n-----END PRIVATE KEY-----\n',
  };
  const plainJson = JSON.stringify(sample);

  // Standard JSON with UTF-8 BOM and whitespace
  const bomResult = parseServiceAccountWithDiagnostics(`\uFEFF  ${plainJson}\n`);
  assert.equal(bomResult.status, 'ok');
  assert.equal(bomResult.account.projectId, 'proj-from-key');

  // Wrapped in single quotes
  const quotedResult = parseServiceAccountWithDiagnostics(`'${plainJson}'`);
  assert.equal(quotedResult.status, 'ok');

  // Double-stringified JSON
  const doubleEncodedResult = parseServiceAccountWithDiagnostics(JSON.stringify(plainJson));
  assert.equal(doubleEncodedResult.status, 'ok');

  // Raw unescaped newline inside JSON string literal
  const rawNewlineJson = plainJson.replace('\\nABC123\\n', '\nABC123\n');
  const rawNewlineResult = parseServiceAccountWithDiagnostics(rawNewlineJson);
  assert.equal(rawNewlineResult.status, 'ok');
  assert.equal(rawNewlineResult.account.privateKey.includes('\nABC123\n'), true);

  // Base64-encoded JSON
  const base64Json = Buffer.from(plainJson, 'utf8').toString('base64');
  const base64Result = parseServiceAccountWithDiagnostics(base64Json);
  assert.equal(base64Result.status, 'ok');

  // Flattened single-line PEM private key repaired automatically
  const flattenedKey = JSON.stringify({
    ...sample,
    private_key: '-----BEGIN PRIVATE KEY----- ABC123DEF456 -----END PRIVATE KEY-----',
  });
  const flattenedResult = parseServiceAccountWithDiagnostics(flattenedKey);
  assert.equal(flattenedResult.status, 'ok');
  assert.equal(
    flattenedResult.account.privateKey,
    '-----BEGIN PRIVATE KEY-----\nABC123DEF456\n-----END PRIVATE KEY-----\n'
  );

  // Diagnostics classify bad inputs safely without exposing values
  assert.equal(parseServiceAccountWithDiagnostics('').status, 'missing');
  assert.equal(parseServiceAccountWithDiagnostics('/etc/secrets/firebase.json').status, 'looks_like_path');
  assert.equal(parseServiceAccountWithDiagnostics('{"project_info":{},"client":[]}').status, 'wrong_file_google_services');
  assert.equal(parseServiceAccountWithDiagnostics('{broken').status, 'invalid_json');
  assert.equal(parseServiceAccountWithDiagnostics('{"project_id":"only"}').status, 'missing_fields');

  // Empty FIREBASE_PROJECT_ID falls back to service account project_id
  const client = createFirestoreAdminClient({
    firebaseProjectId: '',
    firestoreDatabaseId: '',
    serviceAccountJson: base64Json,
  });
  assert.equal(client.isConfigured(), true);
  assert.deepEqual(client.getConfigDiagnostics(), {
    hasProjectId: true,
    hasExplicitProjectId: false,
    hasDatabaseId: false,
    serviceAccountStatus: 'ok',
    hasWhitespaceEnvKey: false,
    hasCaseMismatchEnvKey: false,
  });
});


