import {
  createHmac,
  randomBytes,
  scrypt as scryptCallback,
  timingSafeEqual,
} from 'node:crypto';
import { promisify } from 'node:util';

const scrypt = promisify(scryptCallback);
const SESSION_TTL_MS = 12 * 60 * 60 * 1000;
const LOGIN_WINDOW_MS = 15 * 60 * 1000;
const LOGIN_MAX_ATTEMPTS = 10;
const MAX_LOGIN_BUCKETS = 5_000;
const MIN_PASSWORD_LENGTH = 8;
const MAX_PASSWORD_LENGTH = 128;

function constantTimeStringEqual(a, b) {
  const bufA = Buffer.from(String(a), 'utf8');
  const bufB = Buffer.from(String(b), 'utf8');
  if (bufA.length !== bufB.length) return false;
  return timingSafeEqual(bufA, bufB);
}

export async function hashPassword(password) {
  const salt = randomBytes(16).toString('hex');
  const derived = await scrypt(String(password), salt, 64);
  return `${salt}:${derived.toString('hex')}`;
}

export async function verifyPasswordHash(password, storedHash) {
  if (typeof password !== 'string' || typeof storedHash !== 'string') return false;
  const parts = storedHash.split(':');
  if (parts.length !== 2) return false;
  const [salt, keyHex] = parts;
  if (!salt || !keyHex || !/^[0-9a-f]+$/i.test(keyHex)) return false;
  try {
    const derived = await scrypt(password, salt, 64);
    const expected = Buffer.from(keyHex, 'hex');
    if (derived.length !== expected.length) return false;
    return timingSafeEqual(derived, expected);
  } catch {
    return false;
  }
}

export function createAdminAuthService(options = {}) {
  const nowFn = options.now || (() => Date.now());
  const envSessionSecret = String(options.sessionSecret ?? process.env.ADMIN_SESSION_SECRET ?? '').trim();
  const signingSecret = envSessionSecret || randomBytes(32).toString('hex');

  const getConfiguredPassword = () => String(options.adminPassword ?? process.env.ADMIN_PANEL_PASSWORD ?? '');
  const getConfiguredEmail = () =>
    String(options.adminEmail ?? process.env.ADMIN_LOGIN_EMAIL ?? '').trim().toLowerCase();

  // Optional one-time first-run claimed password hash (only usable when ADMIN_PANEL_PASSWORD env var is unset)
  let claimedPasswordHash = null;
  let claimedEmail = '';
  let setupLocked = false;

  const attemptBuckets = new Map();

  function checkAttemptLimit(clientKey) {
    const key = String(clientKey || 'unknown').slice(0, 128);
    const now = nowFn();
    if (attemptBuckets.size >= MAX_LOGIN_BUCKETS && !attemptBuckets.has(key)) {
      for (const [k, list] of attemptBuckets.entries()) {
        const fresh = list.filter((ts) => now - ts < LOGIN_WINDOW_MS);
        if (fresh.length === 0) attemptBuckets.delete(k);
        else attemptBuckets.set(k, fresh);
      }
      if (attemptBuckets.size >= MAX_LOGIN_BUCKETS) {
        const oldest = attemptBuckets.keys().next().value;
        if (oldest) attemptBuckets.delete(oldest);
      }
    }
    const existing = (attemptBuckets.get(key) || []).filter((ts) => now - ts < LOGIN_WINDOW_MS);
    if (existing.length >= LOGIN_MAX_ATTEMPTS) {
      attemptBuckets.set(key, existing);
      return false;
    }
    existing.push(now);
    attemptBuckets.set(key, existing);
    return true;
  }

  function signSessionToken(email) {
    const payload = {
      sub: 'admin_panel',
      email: String(email || 'admin'),
      iat: nowFn(),
      exp: nowFn() + SESSION_TTL_MS,
      nonce: randomBytes(8).toString('hex'),
    };
    const payloadB64 = Buffer.from(JSON.stringify(payload), 'utf8').toString('base64url');
    const sig = createHmac('sha256', signingSecret).update(payloadB64).digest('base64url');
    return `${payloadB64}.${sig}`;
  }

  function verifySessionToken(authHeader) {
    if (typeof authHeader !== 'string' || !authHeader.startsWith('Bearer ')) return null;
    const token = authHeader.slice('Bearer '.length).trim();
    if (!token || token.length > 2048 || /\s/.test(token)) return null;
    const parts = token.split('.');
    if (parts.length !== 2) return null;
    const [payloadB64, sigB64] = parts;
    if (!payloadB64 || !sigB64 || !/^[A-Za-z0-9_-]+$/.test(payloadB64) || !/^[A-Za-z0-9_-]+$/.test(sigB64)) {
      return null;
    }
    const expectedSig = createHmac('sha256', signingSecret).update(payloadB64).digest('base64url');
    if (!constantTimeStringEqual(sigB64, expectedSig)) return null;
    try {
      const payload = JSON.parse(Buffer.from(payloadB64, 'base64url').toString('utf8'));
      if (!payload || payload.sub !== 'admin_panel') return null;
      const exp = Number(payload.exp);
      if (!Number.isFinite(exp) || exp <= nowFn()) return null;
      return { email: String(payload.email || 'admin'), source: 'session' };
    } catch {
      return null;
    }
  }

  function getStatus() {
    const envPwdSet = getConfiguredPassword().length > 0;
    const hasLogin = envPwdSet || Boolean(claimedPasswordHash);
    return {
      configured: hasLogin,
      requiresSetup: !hasLogin && !setupLocked,
      envPasswordConfigured: envPwdSet,
      requiresEmail: envPwdSet ? getConfiguredEmail().length > 0 : Boolean(claimedEmail),
    };
  }

  async function setupFirstRun({ email, password, clientKey }) {
    if (!checkAttemptLimit(clientKey)) {
      return { ok: false, status: 429, error: 'Too many attempts. Please try again later.' };
    }
    // Always refuse setup if env password is configured or already claimed once
    if (getConfiguredPassword().length > 0 || setupLocked || claimedPasswordHash) {
      return { ok: false, status: 403, error: 'Admin setup is already completed.' };
    }
    const cleanEmail = String(email || '').trim().toLowerCase();
    if (!cleanEmail || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(cleanEmail) || cleanEmail.length > 160) {
      return { ok: false, status: 400, error: 'Enter a valid administrator email.' };
    }
    if (typeof password !== 'string' || password.length < MIN_PASSWORD_LENGTH || password.length > MAX_PASSWORD_LENGTH) {
      return { ok: false, status: 400, error: 'Password must be between 8 and 128 characters.' };
    }
    // Claim lock synchronously before awaiting scrypt to prevent concurrent setup races
    setupLocked = true;
    try {
      const hash = await hashPassword(password);
      claimedPasswordHash = hash;
      claimedEmail = cleanEmail;
      const token = signSessionToken(cleanEmail);
      return { ok: true, status: 201, token, email: cleanEmail };
    } catch {
      setupLocked = false;
      return { ok: false, status: 500, error: 'Failed to configure administrator password.' };
    }
  }

  async function login({ email, password, clientKey }) {
    if (!checkAttemptLimit(clientKey)) {
      return { ok: false, status: 429, error: 'Too many login attempts. Please wait 15 minutes.' };
    }
    const cleanEmail = String(email || '').trim().toLowerCase();
    const pwd = typeof password === 'string' ? password : '';
    if (!pwd || pwd.length > MAX_PASSWORD_LENGTH) {
      return { ok: false, status: 401, error: 'Invalid login or password.' };
    }

    const envPwd = getConfiguredPassword();
    if (envPwd.length > 0) {
      const envEmail = getConfiguredEmail();
      const emailOk = envEmail.length === 0 || constantTimeStringEqual(cleanEmail, envEmail);
      const pwdOk = constantTimeStringEqual(pwd, envPwd);
      if (!emailOk || !pwdOk) {
        return { ok: false, status: 401, error: 'Invalid login or password.' };
      }
      const token = signSessionToken(cleanEmail || envEmail || 'admin');
      return { ok: true, status: 200, token, email: cleanEmail || envEmail || 'admin' };
    }

    if (!claimedPasswordHash) {
      return { ok: false, status: 409, error: 'Admin password is not configured yet.' };
    }
    const emailOk = !claimedEmail || constantTimeStringEqual(cleanEmail, claimedEmail);
    const pwdOk = await verifyPasswordHash(pwd, claimedPasswordHash);
    if (!emailOk || !pwdOk) {
      return { ok: false, status: 401, error: 'Invalid login or password.' };
    }
    const token = signSessionToken(claimedEmail || cleanEmail || 'admin');
    return { ok: true, status: 200, token, email: claimedEmail || cleanEmail || 'admin' };
  }

  return {
    getStatus,
    setupFirstRun,
    login,
    verifySessionToken,
  };
}
