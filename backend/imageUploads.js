import { randomBytes } from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';

export const MAX_UPLOAD_BYTES = 5 * 1024 * 1024;
const SAFE_FILENAME_RE = /^[A-Za-z0-9_-]+\.(jpg|png|webp)$/;

const CONTENT_TYPES = {
  '.jpg': 'image/jpeg',
  '.png': 'image/png',
  '.webp': 'image/webp',
};

export function detectImageFormat(buffer) {
  if (!Buffer.isBuffer(buffer) || buffer.length < 12) return null;
  // JPEG: FF D8 FF
  if (buffer[0] === 0xff && buffer[1] === 0xd8 && buffer[2] === 0xff) {
    return { ext: '.jpg', mime: 'image/jpeg' };
  }
  // PNG: 89 50 4E 47 0D 0A 1A 0A
  if (
    buffer[0] === 0x89 &&
    buffer[1] === 0x50 &&
    buffer[2] === 0x4e &&
    buffer[3] === 0x47 &&
    buffer[4] === 0x0d &&
    buffer[5] === 0x0a &&
    buffer[6] === 0x1a &&
    buffer[7] === 0x0a
  ) {
    return { ext: '.png', mime: 'image/png' };
  }
  // WebP: RIFF....WEBP
  if (
    buffer[0] === 0x52 &&
    buffer[1] === 0x49 &&
    buffer[2] === 0x46 &&
    buffer[3] === 0x46 &&
    buffer[8] === 0x57 &&
    buffer[9] === 0x45 &&
    buffer[10] === 0x42 &&
    buffer[11] === 0x50
  ) {
    return { ext: '.webp', mime: 'image/webp' };
  }
  return null;
}

export function resolveUploadsDir(customDir = '') {
  const configured = String(customDir || process.env.UPLOADS_DIR || '').trim();
  const base = configured ? path.resolve(configured) : path.resolve(process.cwd(), 'uploads');
  return base;
}

export function ensureUploadsDir(uploadsDir) {
  if (!fs.existsSync(uploadsDir)) {
    fs.mkdirSync(uploadsDir, { recursive: true, mode: 0o750 });
  }
}

export function saveUploadedImage(uploadsDir, buffer) {
  if (!Buffer.isBuffer(buffer) || buffer.length === 0) {
    return { ok: false, status: 400, error: 'Empty image payload' };
  }
  if (buffer.length > MAX_UPLOAD_BYTES) {
    return { ok: false, status: 413, error: 'Image exceeds 5 MB limit' };
  }
  const detected = detectImageFormat(buffer);
  if (!detected) {
    return { ok: false, status: 415, error: 'Only JPEG, PNG, and WebP images are allowed' };
  }

  const root = path.resolve(uploadsDir);
  ensureUploadsDir(root);
  const filename = `img_${randomBytes(12).toString('hex')}${detected.ext}`;
  const resolved = path.resolve(root, filename);
  if (!resolved.startsWith(root + path.sep)) {
    return { ok: false, status: 400, error: 'Invalid target path' };
  }
  fs.writeFileSync(resolved, buffer, { mode: 0o640 });
  return { ok: true, filename, mime: detected.mime, relativeUrl: `/uploads/${filename}` };
}

export function readUploadedImage(uploadsDir, rawFilename) {
  const filename = String(rawFilename || '').trim();
  if (!SAFE_FILENAME_RE.test(filename)) {
    return null;
  }
  const root = path.resolve(uploadsDir);
  const resolved = path.resolve(root, filename);
  if (!resolved.startsWith(root + path.sep)) {
    return null;
  }
  try {
    if (!fs.existsSync(resolved)) return null;
    const stat = fs.statSync(resolved);
    if (!stat.isFile()) return null;
    const ext = path.extname(filename).toLowerCase();
    const contentType = CONTENT_TYPES[ext];
    if (!contentType) return null;
    return {
      contentType,
      size: stat.size,
      buffer: fs.readFileSync(resolved),
    };
  } catch {
    return null;
  }
}

export function buildPublicUploadUrl(req, filename, configuredBaseUrl = '') {
  const cleanConfigured = String(configuredBaseUrl || '').trim().replace(/\/+$/, '');
  if (cleanConfigured.startsWith('https://')) {
    return `${cleanConfigured}/uploads/${filename}`;
  }
  const protoHeader = String(req.headers['x-forwarded-proto'] || '').split(',')[0].trim().toLowerCase();
  const host = String(req.headers['x-forwarded-host'] || req.headers.host || '').split(',')[0].trim();
  if (host && /^[A-Za-z0-9.\-:[\]]+$/.test(host)) {
    const isLocal = host.startsWith('localhost') || host.startsWith('127.0.0.1');
    const proto = protoHeader === 'https' || !isLocal ? 'https' : 'http';
    return `${proto}://${host}/uploads/${filename}`;
  }
  return `/uploads/${filename}`;
}
