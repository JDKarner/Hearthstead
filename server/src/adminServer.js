import fs from 'node:fs';
import path from 'node:path';
import http from 'node:http';
import { fileURLToPath } from 'node:url';
import {
  generateSessionToken,
  hashPassword,
  timingSafeStringEquals,
  verifyPassword
} from './crypto.js';
import { IpRateLimiter } from './rateLimit.js';
import {
  extractBearerToken,
  getClientIp,
  readJsonBody,
  sendJson,
  sendText
} from './httpHelpers.js';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const PUBLIC_DIR = path.join(__dirname, 'public');
const SESSION_TTL_MS = 8 * 60 * 60 * 1000; // 8 hours

/**
 * Creates the LAN-Only Admin WebUI & Management API server (default port 3481).
 * Never expose this port through your external reverse proxy.
 */
export function createAdminServer({
  store,
  adminPasswordEnv = '',
  runCveScanFn,
  trustProxy = false,
  rateLimiter = new IpRateLimiter({ maxRequests: 180, maxAuthFailures: 6, lockoutMs: 15 * 60_000 })
}) {
  const sessions = new Map(); // token -> { expiresAt, createdAt }
  const envPassword = String(adminPasswordEnv || '').trim();

  function isAdminConfigured() {
    return Boolean(envPassword) || Boolean(store.getAdminPasswordHash());
  }

  function verifyAdminPassword(candidate) {
    if (typeof candidate !== 'string' || !candidate) return false;
    if (envPassword) {
      return timingSafeStringEquals(candidate, envPassword);
    }
    const stored = store.getAdminPasswordHash();
    if (!stored) return false;
    return verifyPassword(candidate, stored);
  }

  function issueSession() {
    const now = Date.now();
    // Prune expired sessions
    for (const [tok, meta] of sessions.entries()) {
      if (meta.expiresAt <= now) sessions.delete(tok);
    }
    const token = generateSessionToken();
    sessions.set(token, { createdAt: now, expiresAt: now + SESSION_TTL_MS });
    return token;
  }

  function requireAdminSession(req) {
    const token = extractBearerToken(req);
    if (!token) return null;
    const meta = sessions.get(token);
    if (!meta) return null;
    if (meta.expiresAt <= Date.now()) {
      sessions.delete(token);
      return null;
    }
    return token;
  }

  function serveStaticAsset(res, filename, contentType, isHtml = false) {
    const fullPath = path.join(PUBLIC_DIR, filename);
    const content = fs.readFileSync(fullPath, 'utf8');
    return sendText(res, 200, content, contentType, { isHtml });
  }

  return http.createServer(async (req, res) => {
    const ip = getClientIp(req, trustProxy);
    const url = new URL(req.url || '/', 'http://localhost');
    const pathname = url.pathname;
    const method = (req.method || 'GET').toUpperCase();

    // Serve static WebUI assets (HTML/CSS/JS) with strict CSP
    if (method === 'GET' && (pathname === '/' || pathname === '/index.html')) {
      return serveStaticAsset(res, 'index.html', 'text/html; charset=utf-8', true);
    }
    if (method === 'GET' && pathname === '/admin.css') {
      return serveStaticAsset(res, 'admin.css', 'text/css; charset=utf-8');
    }
    if (method === 'GET' && pathname === '/admin.js') {
      return serveStaticAsset(res, 'admin.js', 'application/javascript; charset=utf-8');
    }

    const limitCheck = rateLimiter.checkRequest(ip);
    if (!limitCheck.allowed) {
      return sendJson(
        res,
        429,
        { error: limitCheck.reason, retryAfterSec: limitCheck.retryAfterSec },
        { 'Retry-After': String(limitCheck.retryAfterSec) }
      );
    }

    // Public admin auth status endpoint (reveals only whether initial password setup is needed)
    if (method === 'GET' && pathname === '/admin/api/status') {
      return sendJson(res, 200, {
        configured: isAdminConfigured(),
        usesEnvPassword: Boolean(envPassword),
        maintenanceMode: store.isMaintenanceMode()
      });
    }

    // One-time secure first-run admin password setup (disabled when ADMIN_PASSWORD env var or stored hash exists)
    if (method === 'POST' && pathname === '/admin/api/setup') {
      if (isAdminConfigured()) {
        return sendJson(res, 409, { error: 'already_configured', message: 'Admin password is already configured.' });
      }
      try {
        const body = await readJsonBody(req);
        const password = String(body.password || '');
        if (password.length < 10 || password.length > 128) {
          return sendJson(res, 400, { error: 'weak_password', message: 'Admin password must be at least 10 characters.' });
        }
        store.setAdminPasswordHash(hashPassword(password));
        store.logAudit('admin_setup', 'admin', ip, 'Completed initial admin password setup');
        const token = issueSession();
        return sendJson(res, 201, { token, expiresInMs: SESSION_TTL_MS });
      } catch (err) {
        return sendJson(res, err.statusCode || 400, { error: 'bad_request', message: err.message });
      }
    }

    // Admin login
    if (method === 'POST' && pathname === '/admin/api/login') {
      if (!isAdminConfigured()) {
        return sendJson(res, 409, { error: 'setup_required', message: 'Complete initial admin password setup first.' });
      }
      try {
        const body = await readJsonBody(req);
        const password = String(body.password || '');
        if (!verifyAdminPassword(password)) {
          const fail = rateLimiter.recordAuthFailure(ip);
          store.logAudit('admin_login_failed', 'anonymous', ip, 'Invalid admin login attempt');
          if (fail.locked) {
            return sendJson(
              res,
              429,
              { error: 'locked_out', message: 'Too many failed logins. Locked temporarily.', retryAfterSec: fail.retryAfterSec },
              { 'Retry-After': String(fail.retryAfterSec) }
            );
          }
          return sendJson(res, 401, { error: 'invalid_credentials', message: 'Incorrect admin password.' });
        }
        rateLimiter.recordAuthSuccess(ip);
        store.logAudit('admin_login', 'admin', ip, 'Signed into LAN Admin WebUI');
        const token = issueSession();
        return sendJson(res, 200, { token, expiresInMs: SESSION_TTL_MS });
      } catch (err) {
        return sendJson(res, err.statusCode || 400, { error: 'bad_request', message: err.message });
      }
    }

    // Everything below requires a valid Admin Bearer session token
    const sessionToken = requireAdminSession(req);
    if (!sessionToken) {
      return sendJson(res, 401, { error: 'unauthorized', message: 'Admin session expired or missing.' });
    }

    try {
      if (method === 'POST' && pathname === '/admin/api/logout') {
        sessions.delete(sessionToken);
        return sendJson(res, 200, { ok: true });
      }

      if (method === 'GET' && pathname === '/admin/api/dashboard') {
        return sendJson(res, 200, {
          serverRevision: store.getServerRevision(),
          catalogEpoch: store.getCatalogEpoch(),
          maintenanceMode: store.isMaintenanceMode(),
          nodeVersion: process.version,
          uptimeSec: Math.floor(process.uptime()),
          users: store.listUsers(),
          household: store.getHouseholdDirectoryAndSettings(),
          latestCveReport: store.getLatestCveReport(),
          auditEvents: store.getRecentAuditEvents(35)
        });
      }

      if (method === 'POST' && pathname === '/admin/api/users') {
        const body = await readJsonBody(req);
        const created = store.createUser({
          username: body.username,
          role: body.role,
          actor: 'admin'
        });
        return sendJson(res, 201, created);
      }

      const userMatch = /^\/admin\/api\/users\/([A-Za-z0-9-]+)$/.exec(pathname);
      if (method === 'PATCH' && userMatch) {
        const body = await readJsonBody(req);
        const updated = store.updateUser(userMatch[1], {
          username: body.username,
          role: body.role,
          isActive: body.isActive
        });
        if (!updated) return sendJson(res, 404, { error: 'not_found', message: 'User not found.' });
        return sendJson(res, 200, { user: updated });
      }

      const rotateMatch = /^\/admin\/api\/users\/([A-Za-z0-9-]+)\/rotate-key$/.exec(pathname);
      if (method === 'POST' && rotateMatch) {
        const rotated = store.rotateUserKey(rotateMatch[1], 'admin');
        if (!rotated) return sendJson(res, 404, { error: 'not_found', message: 'User not found.' });
        return sendJson(res, 200, rotated);
      }

      if (method === 'PUT' && pathname === '/admin/api/settings') {
        const body = await readJsonBody(req);
        const updated = store.updateHouseholdSettings(
          {
            toddlerName: body.toddlerName,
            weeklyStarGoal: body.weeklyStarGoal,
            weeklyRewardTitle: body.weeklyRewardTitle,
            youngChildHelperEnabled: body.youngChildHelperEnabled
          },
          'admin'
        );
        return sendJson(res, 200, { household: updated });
      }

      if (method === 'POST' && pathname === '/admin/api/maintenance') {
        const body = await readJsonBody(req);
        const enabled = Boolean(body.enabled);
        store.setMaintenanceMode(enabled, 'admin');
        return sendJson(res, 200, { maintenanceMode: store.isMaintenanceMode() });
      }

      if (method === 'POST' && pathname === '/admin/api/cve/scan') {
        const report = await runCveScanFn();
        store.saveCveReport(report);
        store.logAudit(
          'cve_scan',
          'admin',
          ip,
          `Security advisory scan complete: ${report.recommendedAction} (${report.findings.length} finding(s))`
        );
        return sendJson(res, 200, { report });
      }

      // ==================== FULL CATALOG EDITOR API ====================

      if (method === 'GET' && pathname === '/admin/api/catalog') {
        return sendJson(res, 200, {
          ...store.getAdminCatalog(),
          catalogEpoch: store.getCatalogEpoch()
        });
      }

      if (method === 'POST' && pathname === '/admin/api/catalog/deduplicate') {
        const result = store.deduplicateCatalog('admin');
        return sendJson(res, 200, result);
      }

      if (method === 'POST' && pathname === '/admin/api/catalog/reset') {
        const result = store.resetCatalogToMaster('admin');
        return sendJson(res, 200, result);
      }

      if (method === 'POST' && pathname === '/admin/api/tasks') {
        const body = await readJsonBody(req);
        const task = store.adminCreateTask(body, 'admin');
        return sendJson(res, 201, { task, serverRevision: store.getServerRevision() });
      }

      const taskPromoteMatch = /^\/admin\/api\/tasks\/([A-Za-z0-9._-]+)\/promote$/.exec(pathname);
      if (method === 'POST' && taskPromoteMatch) {
        const body = await readJsonBody(req);
        const task = store.adminPromoteTask(taskPromoteMatch[1], body, 'admin');
        if (!task) return sendJson(res, 404, { error: 'not_found', message: 'Task not found.' });
        return sendJson(res, 200, { task, serverRevision: store.getServerRevision() });
      }

      const taskHistoryMatch = /^\/admin\/api\/tasks\/([A-Za-z0-9._-]+)\/history$/.exec(pathname);
      if (method === 'GET' && taskHistoryMatch) {
        const history = store.getTaskHistory(taskHistoryMatch[1]);
        if (!history) return sendJson(res, 404, { error: 'not_found', message: 'Task not found.' });
        return sendJson(res, 200, history);
      }

      const taskRevertMatch = /^\/admin\/api\/tasks\/([A-Za-z0-9._-]+)\/revert\/([0-9]+)$/.exec(pathname);
      if (method === 'POST' && taskRevertMatch) {
        const result = store.adminRevertTask(taskRevertMatch[1], Number(taskRevertMatch[2]), 'admin');
        if (!result) return sendJson(res, 404, { error: 'not_found', message: 'Task not found.' });
        return sendJson(res, 200, result);
      }

      const taskMatch = /^\/admin\/api\/tasks\/([A-Za-z0-9._-]+)$/.exec(pathname);
      if (method === 'PUT' && taskMatch) {
        const body = await readJsonBody(req);
        const task = store.adminUpdateTask(taskMatch[1], body, 'admin');
        if (!task) return sendJson(res, 404, { error: 'not_found', message: 'Task not found.' });
        return sendJson(res, 200, { task, serverRevision: store.getServerRevision() });
      }
      if (method === 'DELETE' && taskMatch) {
        const deleted = store.adminDeleteTask(taskMatch[1], 'admin');
        if (!deleted) return sendJson(res, 404, { error: 'not_found', message: 'Task not found.' });
        return sendJson(res, 200, { ok: true, serverRevision: store.getServerRevision() });
      }

      if (method === 'POST' && pathname === '/admin/api/systems') {
        const body = await readJsonBody(req);
        const system = store.adminCreateSystem(body, 'admin');
        return sendJson(res, 201, { system, serverRevision: store.getServerRevision() });
      }

      const systemMatch = /^\/admin\/api\/systems\/([A-Za-z0-9._-]+)$/.exec(pathname);
      if (method === 'PUT' && systemMatch) {
        const body = await readJsonBody(req);
        const system = store.adminUpdateSystem(systemMatch[1], body, 'admin');
        if (!system) return sendJson(res, 404, { error: 'not_found', message: 'Home system not found.' });
        return sendJson(res, 200, { system, serverRevision: store.getServerRevision() });
      }
      if (method === 'DELETE' && systemMatch) {
        const deleted = store.adminDeleteSystem(systemMatch[1], 'admin');
        if (!deleted) return sendJson(res, 404, { error: 'not_found', message: 'Home system not found.' });
        return sendJson(res, 200, { ok: true, serverRevision: store.getServerRevision() });
      }

      if (method === 'POST' && pathname === '/admin/api/toddler-chores') {
        const body = await readJsonBody(req);
        const chore = store.adminCreateToddlerChore(body, 'admin');
        return sendJson(res, 201, { chore, serverRevision: store.getServerRevision() });
      }

      const toddlerMatch = /^\/admin\/api\/toddler-chores\/([A-Za-z0-9._-]+)$/.exec(pathname);
      if (method === 'PUT' && toddlerMatch) {
        const body = await readJsonBody(req);
        const chore = store.adminUpdateToddlerChore(toddlerMatch[1], body, 'admin');
        if (!chore) return sendJson(res, 404, { error: 'not_found', message: 'Helper chore not found.' });
        return sendJson(res, 200, { chore, serverRevision: store.getServerRevision() });
      }
      if (method === 'DELETE' && toddlerMatch) {
        const deleted = store.adminDeleteToddlerChore(toddlerMatch[1], 'admin');
        if (!deleted) return sendJson(res, 404, { error: 'not_found', message: 'Helper chore not found.' });
        return sendJson(res, 200, { ok: true, serverRevision: store.getServerRevision() });
      }

      if (method === 'POST' && pathname === '/admin/api/supplies') {
        const body = await readJsonBody(req);
        const supply = store.adminCreateSupplyItem(body, 'admin');
        return sendJson(res, 201, { supply, serverRevision: store.getServerRevision() });
      }

      const supplyMatch = /^\/admin\/api\/supplies\/([A-Za-z0-9._-]+)$/.exec(pathname);
      if (method === 'PUT' && supplyMatch) {
        const body = await readJsonBody(req);
        const supply = store.adminUpdateSupplyItem(supplyMatch[1], body, 'admin');
        if (!supply) return sendJson(res, 404, { error: 'not_found', message: 'Supply item not found.' });
        return sendJson(res, 200, { supply, serverRevision: store.getServerRevision() });
      }
      if (method === 'DELETE' && supplyMatch) {
        const deleted = store.adminDeleteSupplyItem(supplyMatch[1], 'admin');
        if (!deleted) return sendJson(res, 404, { error: 'not_found', message: 'Supply item not found.' });
        return sendJson(res, 200, { ok: true, serverRevision: store.getServerRevision() });
      }

      return sendJson(res, 404, { error: 'not_found' });
    } catch (err) {
      const status = err.statusCode || 400;
      return sendJson(res, status, { error: 'request_failed', message: err.message });
    }
  });
}
