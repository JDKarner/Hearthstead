import http from 'node:http';
import { IpRateLimiter } from './rateLimit.js';
import { extractBearerToken, getClientIp, readJsonBody, sendJson } from './httpHelpers.js';

/**
 * Creates the Public Sync HTTP server (default port 3480).
 * Strictly exposes ONLY the four sync endpoints — zero admin routes exist on this listener.
 */
export function createSyncServer({
  store,
  trustProxy = false,
  rateLimiter = new IpRateLimiter()
}) {
  return http.createServer(async (req, res) => {
    const ip = getClientIp(req, trustProxy);
    const url = new URL(req.url || '/', 'http://localhost');
    const pathname = url.pathname;
    const method = (req.method || 'GET').toUpperCase();

    // Reject oversized URLs or non-standard methods early
    if (pathname.length > 256) {
      return sendJson(res, 414, { error: 'uri_too_long' });
    }

    // Health check stays lightweight for Docker / Unraid healthchecks (no auth, no sensitive details)
    if (method === 'GET' && pathname === '/api/v1/health') {
      return sendJson(res, 200, {
        status: store.isMaintenanceMode() ? 'maintenance' : 'ok',
        maintenanceMode: store.isMaintenanceMode(),
        serverTimeMs: Date.now()
      });
    }

    // Strict allowlist of public sync routes — everything else (including /admin*) returns 404
    const isAllowedRoute =
      (method === 'GET' && pathname === '/api/v1/auth/whoami') ||
      (method === 'GET' && pathname === '/api/v1/sync/version') ||
      (method === 'POST' && pathname === '/api/v1/sync');

    if (!isAllowedRoute) {
      return sendJson(res, 404, { error: 'not_found' });
    }

    // Per-IP rate limiting + brute-force lockout before auth check
    const limitCheck = rateLimiter.checkRequest(ip);
    if (!limitCheck.allowed) {
      return sendJson(
        res,
        429,
        {
          error: limitCheck.reason,
          message: 'Too many requests or failed authentication attempts. Please try again later.',
          retryAfterSec: limitCheck.retryAfterSec
        },
        { 'Retry-After': String(limitCheck.retryAfterSec) }
      );
    }

    // Authenticate per-user secret key via Authorization: Bearer <key>
    const token = extractBearerToken(req);
    const user = token ? store.authenticateApiKey(token) : null;
    if (!user) {
      const failure = rateLimiter.recordAuthFailure(ip);
      if (failure.locked) {
        store.logAudit(
          'sync_auth_lockout',
          'anonymous',
          ip,
          `Blocked IP after repeated invalid secret key attempts on ${pathname}`
        );
        return sendJson(
          res,
          429,
          {
            error: 'locked_out',
            message: 'Too many invalid key attempts. Temporarily locked out.',
            retryAfterSec: failure.retryAfterSec
          },
          { 'Retry-After': String(failure.retryAfterSec) }
        );
      }
      return sendJson(res, 401, {
        error: 'unauthorized',
        message: 'Invalid or revoked Hearthstead user secret key.'
      });
    }

    rateLimiter.recordAuthSuccess(ip);

    // Maintenance mode gate pauses sync operations while keeping offline apps safely informed (503)
    if (store.isMaintenanceMode() && pathname !== '/api/v1/auth/whoami') {
      return sendJson(
        res,
        503,
        {
          error: 'maintenance_mode',
          message: 'Hearthstead server is in Maintenance Mode for updates. Your changes are safely queued offline.'
        },
        { 'Retry-After': '300' }
      );
    }

    try {
      if (method === 'GET' && pathname === '/api/v1/auth/whoami') {
        return sendJson(res, 200, {
          authenticatedUser: {
            id: user.id,
            username: user.username,
            role: user.role
          },
          household: store.getHouseholdDirectoryAndSettings(),
          serverRevision: store.getServerRevision(),
          catalogEpoch: store.getCatalogEpoch(),
          maintenanceMode: store.isMaintenanceMode(),
          serverTimeMs: Date.now()
        });
      }

      if (method === 'GET' && pathname === '/api/v1/sync/version') {
        return sendJson(res, 200, {
          serverRevision: store.getServerRevision(),
          catalogEpoch: store.getCatalogEpoch(),
          maintenanceMode: false,
          serverTimeMs: Date.now()
        });
      }

      if (method === 'POST' && pathname === '/api/v1/sync') {
        const body = await readJsonBody(req);
        const result = store.applySyncBatch(user, body);
        return sendJson(res, 200, result);
      }
    } catch (err) {
      const status = err.statusCode || 500;
      return sendJson(res, status, {
        error: status === 500 ? 'internal_error' : 'bad_request',
        message: status === 500 ? 'Server error processing sync request.' : err.message
      });
    }
  });
}
