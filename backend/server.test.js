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
