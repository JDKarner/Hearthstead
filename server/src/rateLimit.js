/**
 * Sliding-window per-IP rate limiter with progressive auth-failure lockout
 * to protect the public sync subdomain from brute-force probing.
 */
export class IpRateLimiter {
  constructor({
    windowMs = 60_000,
    maxRequests = 120,
    maxAuthFailures = 6,
    lockoutMs = 15 * 60_000
  } = {}) {
    this.windowMs = windowMs;
    this.maxRequests = maxRequests;
    this.maxAuthFailures = maxAuthFailures;
    this.lockoutMs = lockoutMs;
    this.buckets = new Map();
  }

  _getBucket(ip, now) {
    let bucket = this.buckets.get(ip);
    if (!bucket) {
      bucket = {
        windowStart: now,
        count: 0,
        authFailures: 0,
        lockedUntil: 0
      };
      this.buckets.set(ip, bucket);
    }
    if (now - bucket.windowStart > this.windowMs) {
      bucket.windowStart = now;
      bucket.count = 0;
    }
    if (bucket.lockedUntil > 0 && now >= bucket.lockedUntil) {
      bucket.lockedUntil = 0;
      bucket.authFailures = 0;
    }
    return bucket;
  }

  checkRequest(ip, now = Date.now()) {
    const bucket = this._getBucket(ip, now);
    if (bucket.lockedUntil > now) {
      return {
        allowed: false,
        reason: 'locked_out',
        retryAfterSec: Math.ceil((bucket.lockedUntil - now) / 1000)
      };
    }
    bucket.count += 1;
    if (bucket.count > this.maxRequests) {
      return {
        allowed: false,
        reason: 'rate_limited',
        retryAfterSec: Math.max(1, Math.ceil((bucket.windowStart + this.windowMs - now) / 1000))
      };
    }
    return { allowed: true, retryAfterSec: 0 };
  }

  recordAuthFailure(ip, now = Date.now()) {
    const bucket = this._getBucket(ip, now);
    bucket.authFailures += 1;
    if (bucket.authFailures >= this.maxAuthFailures) {
      bucket.lockedUntil = now + this.lockoutMs;
      return { locked: true, retryAfterSec: Math.ceil(this.lockoutMs / 1000) };
    }
    return { locked: false, attemptsRemaining: this.maxAuthFailures - bucket.authFailures };
  }

  recordAuthSuccess(ip) {
    const bucket = this.buckets.get(ip);
    if (bucket) {
      bucket.authFailures = 0;
      bucket.lockedUntil = 0;
    }
  }

  prune(now = Date.now()) {
    for (const [ip, bucket] of this.buckets.entries()) {
      if (now - bucket.windowStart > this.windowMs * 5 && bucket.lockedUntil < now) {
        this.buckets.delete(ip);
      }
    }
  }
}
