import test from 'node:test';
import assert from 'node:assert/strict';
import {
  checkRateLimit,
  createServer,
  resolveConfig,
  sanitizeGeocodeQuery,
  verifyFirebaseBearerToken,
  validateUzbekistanCoords,
} from './server.js';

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

test('verifyFirebaseBearerToken validates aud, iss, exp, and fails closed when unconfigured', async () => {
  const validExp = Math.floor(Date.now() / 1000) + 3600;
  const mockFetch = async () => ({
    ok: true,
    json: async () => ({
      aud: 'proj-greenleaf',
      iss: 'https://securetoken.google.com/proj-greenleaf',
      user_id: 'uid_abc',
      exp: String(validExp),
      email_verified: 'true',
    }),
  });

  assert.equal(await verifyFirebaseBearerToken('Bearer valid.jwt.token', '', mockFetch), null);
  assert.equal(await verifyFirebaseBearerToken('Bearer valid.jwt.token', 'other-project', mockFetch), null);

  const caller = await verifyFirebaseBearerToken('Bearer valid.jwt.token', 'proj-greenleaf', mockFetch);
  assert.deepEqual(caller, { uid: 'uid_abc', emailVerified: true });
});

test('geocoding endpoints enforce Firebase auth, CORS allowlist, and Yandex proxy bounds', async () => {
  const validExp = Math.floor(Date.now() / 1000) + 3600;
  const mockFetch = async (url) => {
    if (url.startsWith('https://oauth2.googleapis.com/tokeninfo')) {
      return {
        ok: true,
        json: async () => ({
          aud: 'proj-greenleaf',
          iss: 'https://securetoken.google.com/proj-greenleaf',
          user_id: 'uid_geo_1',
          exp: String(validExp),
        }),
      };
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
        Authorization: 'Bearer test.token.123',
        Origin: 'https://admin.greenleaf-example.com',
      },
    });
    assert.equal(forward.status, 200);
    assert.equal(forward.headers.get('access-control-allow-origin'), 'https://admin.greenleaf-example.com');
    const forwardBody = await forward.json();
    assert.equal(forwardBody.results.length, 1);
    assert.equal(forwardBody.results[0].title, 'пр. Амира Темура, 107');

    const reverse = await fetch(`http://127.0.0.1:${addr.port}/api/v1/geocode/reverse?lat=41.3455&lon=69.2846`, {
      headers: { Authorization: 'Bearer test.token.123' },
    });
    assert.equal(reverse.status, 200);
    const reverseBody = await reverse.json();
    assert.equal(reverseBody.address, 'пр. Амира Темура, 107');
  } finally {
    await new Promise((resolve) => srv.close(resolve));
  }
});

test('geocoding endpoint returns 503 when YANDEX_GEOCODER_SERVER_API_KEY is missing', async () => {
  const validExp = Math.floor(Date.now() / 1000) + 3600;
  const mockFetch = async () => ({
    ok: true,
    json: async () => ({
      aud: 'proj-greenleaf',
      iss: 'https://securetoken.google.com/proj-greenleaf',
      user_id: 'uid_nokey_1',
      exp: String(validExp),
    }),
  });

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
      headers: { Authorization: 'Bearer test.token.123' },
    });
    assert.equal(res.status, 503);
  } finally {
    await new Promise((resolve) => srv.close(resolve));
  }
});

test('Google Play compliance pages render bilingual CSP-protected HTML and deletion API verifies auth', async () => {
  const validExp = Math.floor(Date.now() / 1000) + 3600;
  const mockFetch = async () => ({
    ok: true,
    json: async () => ({
      aud: 'proj-greenleaf',
      iss: 'https://securetoken.google.com/proj-greenleaf',
      user_id: 'uid_delete_1',
      exp: String(validExp),
    }),
  });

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
        Authorization: 'Bearer test.token.delete',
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

async function createPhoneVerifyTestServer({ clock = () => Date.now() } = {}) {
  const telegramMessages = [];
  const mockFetch = async (url, init = {}) => {
    if (url.startsWith('https://oauth2.googleapis.com/tokeninfo')) {
      const token = new URL(url).searchParams.get('id_token');
      return {
        ok: true,
        json: async () => ({
          aud: 'proj-greenleaf',
          iss: 'https://securetoken.google.com/proj-greenleaf',
          user_id: token === 'other-user-token' ? 'uid_other' : 'uid_owner',
          exp: String(Math.floor(Date.now() / 1000) + 3600),
        }),
      };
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

async function startPhoneVerifySession(baseUrl, authToken = 'owner-token') {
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
      headers: { Authorization: 'Bearer owner-token' },
    });
    assert.deepEqual(await pendingStatus.json(), { status: 'pending', phoneE164: null });

    assert.equal((await sendTelegramUpdate(baseUrl, telegramContactUpdate('998 (90) 123-45-67'))).status, 200);
    assert.deepEqual(telegramMessages.at(-1).reply_markup, { remove_keyboard: true });

    const otherUserStatus = await fetch(`${baseUrl}/api/v1/phone-verify/status?session=${sessionId}`, {
      headers: { Authorization: 'Bearer other-user-token' },
    });
    assert.equal(otherUserStatus.status, 403);

    const ownerStatus = await fetch(`${baseUrl}/api/v1/phone-verify/status?session=${sessionId}`, {
      headers: { Authorization: 'Bearer owner-token' },
    });
    assert.equal(ownerStatus.status, 200);
    assert.deepEqual(await ownerStatus.json(), { status: 'verified', phoneE164: '+998901234567' });

    const replayStatus = await fetch(`${baseUrl}/api/v1/phone-verify/status?session=${sessionId}`, {
      headers: { Authorization: 'Bearer owner-token' },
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
      headers: { Authorization: 'Bearer owner-token' },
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
