import crypto from 'node:crypto';

const KEY_PREFIX_TAG = 'hs_';

export function generateSecretKey() {
  const raw = crypto.randomBytes(32).toString('hex');
  return `${KEY_PREFIX_TAG}${raw}`;
}

export function extractKeyPrefix(secretKey) {
  if (typeof secretKey !== 'string' || secretKey.length < 10) return 'hs_****';
  return `${secretKey.slice(0, 9)}…`;
}

export function hashApiKey(secretKey, pepper) {
  return crypto.createHmac('sha256', pepper).update(secretKey, 'utf8').digest('hex');
}

export function timingSafeHexEquals(hexA, hexB) {
  if (typeof hexA !== 'string' || typeof hexB !== 'string') return false;
  if (hexA.length !== hexB.length) return false;
  try {
    return crypto.timingSafeEqual(Buffer.from(hexA, 'hex'), Buffer.from(hexB, 'hex'));
  } catch {
    return false;
  }
}

export function hashPassword(password) {
  const salt = crypto.randomBytes(16).toString('hex');
  const derived = crypto.scryptSync(password, salt, 64).toString('hex');
  return `scrypt:${salt}:${derived}`;
}

export function verifyPassword(password, storedHash) {
  if (typeof password !== 'string' || typeof storedHash !== 'string') return false;
  const parts = storedHash.split(':');
  if (parts.length !== 3 || parts[0] !== 'scrypt') return false;
  const [, salt, expectedHex] = parts;
  const actualHex = crypto.scryptSync(password, salt, 64).toString('hex');
  return timingSafeHexEquals(actualHex, expectedHex);
}

export function timingSafeStringEquals(a, b) {
  if (typeof a !== 'string' || typeof b !== 'string') return false;
  const bufA = Buffer.from(a, 'utf8');
  const bufB = Buffer.from(b, 'utf8');
  const maxLen = Math.max(bufA.length, bufB.length, 1);
  const paddedA = Buffer.alloc(maxLen);
  const paddedB = Buffer.alloc(maxLen);
  bufA.copy(paddedA);
  bufB.copy(paddedB);
  const equalBytes = crypto.timingSafeEqual(paddedA, paddedB);
  return equalBytes && bufA.length === bufB.length;
}

export function generateSessionToken() {
  return crypto.randomBytes(32).toString('hex');
}

export function generatePepper() {
  return crypto.randomBytes(32).toString('hex');
}
