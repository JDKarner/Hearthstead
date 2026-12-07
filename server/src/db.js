import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import { DatabaseSync } from 'node:sqlite';
import {
  extractKeyPrefix,
  generatePepper,
  generateSecretKey,
  hashApiKey,
  timingSafeHexEquals
} from './crypto.js';
import { buildMasterCatalog } from './seedCatalog.js';

export const VALID_ROLES = new Set(['PARTNER_1', 'PARTNER_2', 'CHILD']);
export const VALID_FLOORS = new Set([
  'TOP_FLOOR',
  'MAIN_FLOOR',
  'SUB_MAIN',
  'BASEMENT',
  'EXTERIOR_GARAGE',
  'WHOLE_HOME'
]);

export const VALID_SUPPLY_CATEGORIES = new Set([
  'HOME_SYSTEM',
  'CLEANING',
  'KITCHEN',
  'PET',
  'MEDS_CARE',
  'WORKSHOP_3D',
  'OTHER'
]);
const MAX_RECEIPT_BASE64_CHARS = 165_000; // ~120 KB JPEG cap

function normalizeFloor(raw, fallback = 'WHOLE_HOME') {
  const val = String(raw || '').trim();
  return VALID_FLOORS.has(val) ? val : fallback;
}

function normalizeSupplyCategory(raw, fallback = 'HOME_SYSTEM') {
  const val = String(raw || '').trim();
  return VALID_SUPPLY_CATEGORIES.has(val) ? val : fallback;
}

function normalizeOptionalRole(raw) {
  if (raw == null || raw === '') return null;
  const val = String(raw).trim();
  return VALID_ROLES.has(val) ? val : null;
}

function normalizeReceiptBase64(raw) {
  if (!raw || typeof raw !== 'string') return '';
  const cleaned = raw.trim().replace(/^data:image\/[a-zA-Z0-9+.-]+;base64,/, '');
  if (!cleaned) return '';
  if (cleaned.length > MAX_RECEIPT_BASE64_CHARS) {
    const err = new Error('Receipt image thumbnail exceeds 120 KB limit');
    err.statusCode = 400;
    throw err;
  }
  if (!/^[A-Za-z0-9+/=\r\n]+$/.test(cleaned)) {
    const err = new Error('Invalid receipt image encoding');
    err.statusCode = 400;
    throw err;
  }
  return cleaned.replace(/\s+/g, '');
}

function normalizeMicroSteps(raw) {
  if (raw == null) return '';
  return String(raw)
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter(Boolean)
    .join('\n')
    .slice(0, 1200);
}

export class HearthsteadStore {
  constructor(dbPath) {
    if (dbPath !== ':memory:') {
      fs.mkdirSync(path.dirname(dbPath), { recursive: true });
    }
    this.db = new DatabaseSync(dbPath);
    this.db.exec('PRAGMA journal_mode = WAL;');
    this.db.exec('PRAGMA foreign_keys = ON;');
    this.db.exec('PRAGMA busy_timeout = 5000;');
    this._initSchema();
    this._ensureBootstrapDefaults();
  }

  close() {
    this.db.close();
  }

  _initSchema() {
    this.db.exec(`
      CREATE TABLE IF NOT EXISTS server_meta (
        key TEXT PRIMARY KEY,
        value TEXT NOT NULL
      );

      CREATE TABLE IF NOT EXISTS users (
        id TEXT PRIMARY KEY,
        username TEXT NOT NULL,
        role TEXT NOT NULL,
        key_hash TEXT NOT NULL,
        key_prefix TEXT NOT NULL,
        is_active INTEGER NOT NULL DEFAULT 1,
        created_at_ms INTEGER NOT NULL,
        last_seen_at_ms INTEGER,
        last_synced_at_ms INTEGER
      );

      CREATE TABLE IF NOT EXISTS household_settings (
        id INTEGER PRIMARY KEY CHECK (id = 1),
        toddler_name TEXT NOT NULL DEFAULT 'Little Helper',
        weekly_star_goal INTEGER NOT NULL DEFAULT 10,
        weekly_reward_title TEXT NOT NULL DEFAULT 'Park & Ice Cream Outing',
        young_child_helper_enabled INTEGER NOT NULL DEFAULT 1,
        updated_at_ms INTEGER NOT NULL,
        server_revision INTEGER NOT NULL DEFAULT 1
      );

      CREATE TABLE IF NOT EXISTS home_systems (
        sync_id TEXT PRIMARY KEY,
        name TEXT NOT NULL,
        category TEXT NOT NULL,
        condition TEXT NOT NULL,
        install_era TEXT NOT NULL,
        model_or_spec TEXT NOT NULL,
        filter_or_supply_note TEXT NOT NULL,
        safety_or_watch_note TEXT NOT NULL,
        icon_key TEXT NOT NULL,
        house_floor TEXT NOT NULL DEFAULT 'WHOLE_HOME',
        updated_at_ms INTEGER NOT NULL,
        deleted_at_ms INTEGER,
        server_revision INTEGER NOT NULL
      );

      CREATE TABLE IF NOT EXISTS household_tasks (
        sync_id TEXT PRIMARY KEY,
        title TEXT NOT NULL,
        description TEXT NOT NULL,
        category TEXT NOT NULL,
        season TEXT,
        system_sync_id TEXT,
        assignee TEXT NOT NULL,
        effort_points INTEGER NOT NULL,
        cadence_days INTEGER NOT NULL,
        next_due_epoch_day INTEGER NOT NULL,
        last_completed_epoch_day INTEGER,
        aurora_tip TEXT NOT NULL,
        is_seasonal_done_this_cycle INTEGER NOT NULL DEFAULT 0,
        is_quiet_after_bedtime INTEGER NOT NULL DEFAULT 0,
        alternates_partners INTEGER NOT NULL DEFAULT 0,
        is_temporary INTEGER NOT NULL DEFAULT 0,
        house_floor TEXT NOT NULL DEFAULT 'WHOLE_HOME',
        is_survival_essential INTEGER NOT NULL DEFAULT 0,
        micro_steps TEXT NOT NULL DEFAULT '',
        handoff_from TEXT,
        handoff_to TEXT,
        handoff_note TEXT NOT NULL DEFAULT '',
        handoff_at_ms INTEGER,
        updated_at_ms INTEGER NOT NULL,
        deleted_at_ms INTEGER,
        server_revision INTEGER NOT NULL
      );

      CREATE TABLE IF NOT EXISTS service_logs (
        sync_id TEXT PRIMARY KEY,
        system_sync_id TEXT NOT NULL,
        performed_epoch_day INTEGER NOT NULL,
        performed_by TEXT NOT NULL,
        summary TEXT NOT NULL,
        cost_cents INTEGER NOT NULL DEFAULT 0,
        notes TEXT NOT NULL,
        vendor_name TEXT NOT NULL DEFAULT '',
        receipt_photo_base64 TEXT NOT NULL DEFAULT '',
        updated_at_ms INTEGER NOT NULL,
        deleted_at_ms INTEGER,
        server_revision INTEGER NOT NULL
      );

      CREATE TABLE IF NOT EXISTS supply_items (
        sync_id TEXT PRIMARY KEY,
        name TEXT NOT NULL,
        category TEXT NOT NULL DEFAULT 'HOME_SYSTEM',
        spec_or_size TEXT NOT NULL DEFAULT '',
        quantity_note TEXT NOT NULL DEFAULT '',
        system_sync_id TEXT,
        needs_restock INTEGER NOT NULL DEFAULT 0,
        marked_low_by TEXT,
        updated_at_ms INTEGER NOT NULL,
        deleted_at_ms INTEGER,
        server_revision INTEGER NOT NULL
      );

      CREATE TABLE IF NOT EXISTS toddler_chores (
        sync_id TEXT PRIMARY KEY,
        title TEXT NOT NULL,
        encouragement TEXT NOT NULL,
        icon_key TEXT NOT NULL,
        stars_earned_this_week INTEGER NOT NULL DEFAULT 0,
        completed_today INTEGER NOT NULL DEFAULT 0,
        updated_at_ms INTEGER NOT NULL,
        deleted_at_ms INTEGER,
        server_revision INTEGER NOT NULL
      );

      CREATE TABLE IF NOT EXISTS task_completion_events (
        sync_id TEXT PRIMARY KEY,
        task_sync_id TEXT NOT NULL,
        task_title TEXT NOT NULL,
        completed_by TEXT NOT NULL,
        effort_points INTEGER NOT NULL,
        completed_epoch_day INTEGER NOT NULL,
        previous_due_epoch_day INTEGER NOT NULL,
        previous_last_completed_epoch_day INTEGER,
        previous_seasonal_done INTEGER NOT NULL DEFAULT 0,
        previous_assignee TEXT NOT NULL DEFAULT 'UNASSIGNED',
        linked_service_log_sync_id TEXT,
        updated_at_ms INTEGER NOT NULL,
        deleted_at_ms INTEGER,
        server_revision INTEGER NOT NULL
      );

      CREATE TABLE IF NOT EXISTS cve_reports (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        checked_at_ms INTEGER NOT NULL,
        node_version TEXT NOT NULL,
        recommended_action TEXT NOT NULL,
        summary TEXT NOT NULL,
        report_json TEXT NOT NULL
      );

      CREATE TABLE IF NOT EXISTS audit_events (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        created_at_ms INTEGER NOT NULL,
        event_type TEXT NOT NULL,
        actor TEXT NOT NULL,
        ip TEXT,
        detail TEXT NOT NULL
      );

      CREATE TABLE IF NOT EXISTS task_revisions (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        task_sync_id TEXT NOT NULL,
        changed_at_ms INTEGER NOT NULL,
        changed_by TEXT NOT NULL,
        change_source TEXT NOT NULL,
        change_summary TEXT NOT NULL DEFAULT '',
        snapshot_json TEXT NOT NULL
      );
      CREATE INDEX IF NOT EXISTS idx_task_revisions_task ON task_revisions(task_sync_id, id DESC);
    `);

    // Safe non-destructive migrations for existing SQLite databases
    const taskCols = this.db.prepare('PRAGMA table_info(household_tasks)').all();
    if (!taskCols.some((c) => c.name === 'is_temporary')) {
      this.db.exec('ALTER TABLE household_tasks ADD COLUMN is_temporary INTEGER NOT NULL DEFAULT 0;');
    }
    if (!taskCols.some((c) => c.name === 'house_floor')) {
      this.db.exec("ALTER TABLE household_tasks ADD COLUMN house_floor TEXT NOT NULL DEFAULT 'WHOLE_HOME';");
    }
    if (!taskCols.some((c) => c.name === 'is_survival_essential')) {
      this.db.exec('ALTER TABLE household_tasks ADD COLUMN is_survival_essential INTEGER NOT NULL DEFAULT 0;');
    }
    if (!taskCols.some((c) => c.name === 'micro_steps')) {
      this.db.exec("ALTER TABLE household_tasks ADD COLUMN micro_steps TEXT NOT NULL DEFAULT '';");
    }
    if (!taskCols.some((c) => c.name === 'handoff_from')) {
      this.db.exec('ALTER TABLE household_tasks ADD COLUMN handoff_from TEXT;');
    }
    if (!taskCols.some((c) => c.name === 'handoff_to')) {
      this.db.exec('ALTER TABLE household_tasks ADD COLUMN handoff_to TEXT;');
    }
    if (!taskCols.some((c) => c.name === 'handoff_note')) {
      this.db.exec("ALTER TABLE household_tasks ADD COLUMN handoff_note TEXT NOT NULL DEFAULT '';");
    }
    if (!taskCols.some((c) => c.name === 'handoff_at_ms')) {
      this.db.exec('ALTER TABLE household_tasks ADD COLUMN handoff_at_ms INTEGER;');
    }
    const systemCols = this.db.prepare('PRAGMA table_info(home_systems)').all();
    if (!systemCols.some((c) => c.name === 'house_floor')) {
      this.db.exec("ALTER TABLE home_systems ADD COLUMN house_floor TEXT NOT NULL DEFAULT 'WHOLE_HOME';");
    }
    const logCols = this.db.prepare('PRAGMA table_info(service_logs)').all();
    if (!logCols.some((c) => c.name === 'vendor_name')) {
      this.db.exec("ALTER TABLE service_logs ADD COLUMN vendor_name TEXT NOT NULL DEFAULT '';");
    }
    if (!logCols.some((c) => c.name === 'receipt_photo_base64')) {
      this.db.exec("ALTER TABLE service_logs ADD COLUMN receipt_photo_base64 TEXT NOT NULL DEFAULT '';");
    }
  }

  _ensureBootstrapDefaults() {
    if (!this.getMeta('key_pepper')) {
      this.setMeta('key_pepper', generatePepper());
    }
    if (!this.getMeta('server_revision')) {
      this.setMeta('server_revision', '1');
    }
    if (!this.getMeta('catalog_epoch')) {
      this.setMeta('catalog_epoch', '1');
    }
    if (!this.getMeta('maintenance_mode')) {
      this.setMeta('maintenance_mode', 'false');
    }
    const settingsRow = this.db.prepare('SELECT id FROM household_settings WHERE id = 1').get();
    if (!settingsRow) {
      this.db
        .prepare(
          `INSERT INTO household_settings
            (id, toddler_name, weekly_star_goal, weekly_reward_title, young_child_helper_enabled, updated_at_ms, server_revision)
           VALUES (1, 'Little Helper', 10, 'Park & Ice Cream Outing', 1, ?, 1)`
        )
        .run(Date.now());
    }
  }

  getMeta(key) {
    const row = this.db.prepare('SELECT value FROM server_meta WHERE key = ?').get(key);
    return row ? row.value : null;
  }

  setMeta(key, value) {
    this.db
      .prepare('INSERT INTO server_meta (key, value) VALUES (?, ?) ON CONFLICT(key) DO UPDATE SET value = excluded.value')
      .run(key, String(value));
  }

  getServerRevision() {
    return Number(this.getMeta('server_revision') || '1');
  }

  nextRevision() {
    const next = this.getServerRevision() + 1;
    this.setMeta('server_revision', String(next));
    return next;
  }

  getCatalogEpoch() {
    return Number(this.getMeta('catalog_epoch') || '1');
  }

  bumpCatalogEpoch() {
    const next = this.getCatalogEpoch() + 1;
    this.setMeta('catalog_epoch', String(next));
    return next;
  }

  isMaintenanceMode() {
    return this.getMeta('maintenance_mode') === 'true';
  }

  setMaintenanceMode(enabled, actor = 'admin') {
    this.setMeta('maintenance_mode', enabled ? 'true' : 'false');
    this.logAudit(
      'maintenance_mode',
      actor,
      null,
      enabled ? 'Maintenance mode enabled (public sync paused with 503)' : 'Maintenance mode disabled (public sync active)'
    );
  }

  getAdminPasswordHash() {
    return this.getMeta('admin_password_hash');
  }

  setAdminPasswordHash(hash) {
    this.setMeta('admin_password_hash', hash);
  }

  logAudit(eventType, actor, ip, detail) {
    this.db
      .prepare('INSERT INTO audit_events (created_at_ms, event_type, actor, ip, detail) VALUES (?, ?, ?, ?, ?)')
      .run(Date.now(), eventType, actor, ip || null, detail);
    // Keep audit log bounded to latest 250 entries
    this.db
      .prepare('DELETE FROM audit_events WHERE id NOT IN (SELECT id FROM audit_events ORDER BY id DESC LIMIT 250)')
      .run();
  }

  getRecentAuditEvents(limit = 40) {
    return this.db
      .prepare('SELECT id, created_at_ms, event_type, actor, ip, detail FROM audit_events ORDER BY id DESC LIMIT ?')
      .all(limit);
  }

  bootstrapInitialUsersFromEnv(env = process.env) {
    const existingCount = this.db.prepare('SELECT COUNT(*) AS cnt FROM users').get().cnt;
    if (existingCount > 0) return [];

    const minted = [];
    const defaults = [
      {
        username: (env.PARTNER_1_NAME || 'Partner 1').trim(),
        role: 'PARTNER_1',
        presetKey: (env.PARTNER_1_API_KEY || '').trim()
      },
      {
        username: (env.PARTNER_2_NAME || 'Partner 2').trim(),
        role: 'PARTNER_2',
        presetKey: (env.PARTNER_2_API_KEY || '').trim()
      }
    ];

    for (const def of defaults) {
      if (def.presetKey) {
        this.createUser({
          username: def.username,
          role: def.role,
          providedSecretKey: def.presetKey,
          actor: 'env-bootstrap'
        });
        minted.push({ username: def.username, role: def.role, fromEnv: true });
      } else {
        const created = this.createUser({
          username: def.username,
          role: def.role,
          actor: 'first-run-bootstrap'
        });
        minted.push({ username: created.user.username, role: created.user.role, fromEnv: false });
      }
    }
    return minted;
  }

  listUsers() {
    return this.db
      .prepare(
        `SELECT id, username, role, key_prefix, is_active, created_at_ms, last_seen_at_ms, last_synced_at_ms
         FROM users
         ORDER BY CASE role WHEN 'PARTNER_1' THEN 0 WHEN 'PARTNER_2' THEN 1 ELSE 2 END, created_at_ms ASC`
      )
      .all()
      .map((u) => ({
        id: u.id,
        username: u.username,
        role: u.role,
        keyPrefix: u.key_prefix,
        isActive: Boolean(u.is_active),
        createdAtMs: u.created_at_ms,
        lastSeenAtMs: u.last_seen_at_ms,
        lastSyncedAtMs: u.last_synced_at_ms
      }));
  }

  createUser({ username, role, providedSecretKey = null, actor = 'admin' }) {
    const cleanName = String(username || '').trim();
    if (!cleanName || cleanName.length > 40) {
      throw new Error('Username must be 1–40 characters');
    }
    if (!VALID_ROLES.has(role)) {
      throw new Error('Role must be PARTNER_1, PARTNER_2, or CHILD');
    }
    const secretKey = providedSecretKey || generateSecretKey();
    const pepper = this.getMeta('key_pepper');
    const keyHash = hashApiKey(secretKey, pepper);
    const keyPrefix = extractKeyPrefix(secretKey);
    const id = crypto.randomUUID();
    const now = Date.now();

    this.db
      .prepare(
        `INSERT INTO users (id, username, role, key_hash, key_prefix, is_active, created_at_ms)
         VALUES (?, ?, ?, ?, ?, 1, ?)`
      )
      .run(id, cleanName, role, keyHash, keyPrefix, now);

    this.nextRevision();
    this.logAudit('user_created', actor, null, `Created ${role} user "${cleanName}" (${keyPrefix})`);

    return {
      user: {
        id,
        username: cleanName,
        role,
        keyPrefix,
        isActive: true,
        createdAtMs: now,
        lastSeenAtMs: null,
        lastSyncedAtMs: null
      },
      secretKey
    };
  }

  updateUser(id, { username, role, isActive }, actor = 'admin') {
    const existing = this.db.prepare('SELECT * FROM users WHERE id = ?').get(id);
    if (!existing) return null;

    const nextName = username !== undefined ? String(username).trim() : existing.username;
    if (!nextName || nextName.length > 40) {
      throw new Error('Username must be 1–40 characters');
    }
    const nextRole = role !== undefined ? role : existing.role;
    if (!VALID_ROLES.has(nextRole)) {
      throw new Error('Invalid role');
    }
    const nextActive = isActive !== undefined ? (isActive ? 1 : 0) : existing.is_active;

    this.db
      .prepare('UPDATE users SET username = ?, role = ?, is_active = ? WHERE id = ?')
      .run(nextName, nextRole, nextActive, id);

    this.nextRevision();
    this.logAudit(
      'user_updated',
      actor,
      null,
      `Updated user "${nextName}" (${nextRole}, ${nextActive ? 'active' : 'disabled'})`
    );

    return this.listUsers().find((u) => u.id === id);
  }

  rotateUserKey(id, actor = 'admin') {
    const existing = this.db.prepare('SELECT * FROM users WHERE id = ?').get(id);
    if (!existing) return null;

    const newKey = generateSecretKey();
    const pepper = this.getMeta('key_pepper');
    const keyHash = hashApiKey(newKey, pepper);
    const keyPrefix = extractKeyPrefix(newKey);

    this.db
      .prepare('UPDATE users SET key_hash = ?, key_prefix = ?, is_active = 1 WHERE id = ?')
      .run(keyHash, keyPrefix, id);

    this.logAudit('key_rotated', actor, null, `Rotated secret key for "${existing.username}" (new prefix ${keyPrefix})`);
    return {
      user: this.listUsers().find((u) => u.id === id),
      secretKey: newKey
    };
  }

  authenticateApiKey(providedKey) {
    if (typeof providedKey !== 'string' || providedKey.length < 12 || providedKey.length > 256) {
      return null;
    }
    const pepper = this.getMeta('key_pepper');
    const candidateHash = hashApiKey(providedKey, pepper);
    const rows = this.db
      .prepare('SELECT id, username, role, key_hash, is_active FROM users WHERE is_active = 1')
      .all();

    for (const row of rows) {
      if (timingSafeHexEquals(candidateHash, row.key_hash)) {
        this.db.prepare('UPDATE users SET last_seen_at_ms = ? WHERE id = ?').run(Date.now(), row.id);
        return {
          id: row.id,
          username: row.username,
          role: row.role
        };
      }
    }
    return null;
  }

  getHouseholdDirectoryAndSettings() {
    const settings = this.db.prepare('SELECT * FROM household_settings WHERE id = 1').get();
    const users = this.listUsers().filter((u) => u.isActive);
    const p1 = users.find((u) => u.role === 'PARTNER_1');
    const p2 = users.find((u) => u.role === 'PARTNER_2');
    const child = users.find((u) => u.role === 'CHILD');
    return {
      partner1Name: p1 ? p1.username : 'Partner 1',
      partner2Name: p2 ? p2.username : 'Partner 2',
      childName: child ? child.username : settings.toddler_name,
      toddlerName: settings.toddler_name,
      weeklyStarGoal: settings.weekly_star_goal,
      weeklyRewardTitle: settings.weekly_reward_title,
      youngChildHelperEnabled: Boolean(settings.young_child_helper_enabled),
      updatedAtMs: settings.updated_at_ms,
      serverRevision: settings.server_revision
    };
  }

  updateHouseholdSettings(patch, actor = 'admin') {
    const current = this.db.prepare('SELECT * FROM household_settings WHERE id = 1').get();
    const incomingUpdatedAt = Number(patch.updatedAtMs || Date.now());
    if (patch.respectTimestamp && incomingUpdatedAt < current.updated_at_ms) {
      return this.getHouseholdDirectoryAndSettings();
    }

    const toddlerName = String(patch.toddlerName ?? current.toddler_name).trim().slice(0, 40) || 'Little Helper';
    const weeklyStarGoal = Math.min(30, Math.max(3, Number(patch.weeklyStarGoal ?? current.weekly_star_goal) || 10));
    const weeklyRewardTitle =
      String(patch.weeklyRewardTitle ?? current.weekly_reward_title).trim().slice(0, 80) || 'Park & Ice Cream Outing';
    const youngChildHelperEnabled =
      patch.youngChildHelperEnabled !== undefined
        ? patch.youngChildHelperEnabled
          ? 1
          : 0
        : current.young_child_helper_enabled;

    const rev = this.nextRevision();
    this.db
      .prepare(
        `UPDATE household_settings
         SET toddler_name = ?, weekly_star_goal = ?, weekly_reward_title = ?,
             young_child_helper_enabled = ?, updated_at_ms = ?, server_revision = ?
         WHERE id = 1`
      )
      .run(toddlerName, weeklyStarGoal, weeklyRewardTitle, youngChildHelperEnabled, Math.max(incomingUpdatedAt, Date.now()), rev);

    this.logAudit('settings_updated', actor, null, `Updated household settings (youngChildHelper=${Boolean(youngChildHelperEnabled)})`);
    return this.getHouseholdDirectoryAndSettings();
  }

  /**
   * Atomic delta sync: merges client pushed items using Last-Write-Wins (updatedAtMs) + tombstones,
   * and returns all changes strictly newer than clientLastRevision.
   */
  applySyncBatch(user, payload) {
    const sinceRevision = Math.max(0, Number(payload.lastSyncedRevision || 0));
    const push = payload.push || {};
    let mutated = false;
    let currentRev = this.getServerRevision();

    const bumpRev = () => {
      if (!mutated) {
        currentRev = this.nextRevision();
        mutated = true;
      }
      return currentRev;
    };

    this.db.exec('BEGIN IMMEDIATE;');
    try {
      // 1. Merge Home Systems
      if (Array.isArray(push.systems)) {
        const findStmt = this.db.prepare('SELECT updated_at_ms FROM home_systems WHERE sync_id = ?');
        const upsertStmt = this.db.prepare(`
          INSERT INTO home_systems
            (sync_id, name, category, condition, install_era, model_or_spec, filter_or_supply_note,
             safety_or_watch_note, icon_key, house_floor, updated_at_ms, deleted_at_ms, server_revision)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
          ON CONFLICT(sync_id) DO UPDATE SET
            name = excluded.name,
            category = excluded.category,
            condition = excluded.condition,
            install_era = excluded.install_era,
            model_or_spec = excluded.model_or_spec,
            filter_or_supply_note = excluded.filter_or_supply_note,
            safety_or_watch_note = excluded.safety_or_watch_note,
            icon_key = excluded.icon_key,
            house_floor = excluded.house_floor,
            updated_at_ms = excluded.updated_at_ms,
            deleted_at_ms = excluded.deleted_at_ms,
            server_revision = excluded.server_revision
        `);

        for (const item of push.systems) {
          if (!item || typeof item.syncId !== 'string' || !item.syncId) continue;
          const incomingTs = Number(item.updatedAtMs || 0);
          const existing = findStmt.get(item.syncId);
          if (!existing || incomingTs > existing.updated_at_ms) {
            upsertStmt.run(
              item.syncId,
              String(item.name || '').slice(0, 120),
              String(item.category || 'Home System').slice(0, 80),
              String(item.condition || 'REFRESHED').slice(0, 32),
              String(item.installEra || '').slice(0, 80),
              String(item.modelOrSpec || '').slice(0, 200),
              String(item.filterOrSupplyNote || '').slice(0, 400),
              String(item.safetyOrWatchNote || '').slice(0, 800),
              String(item.iconKey || 'appliance').slice(0, 32),
              normalizeFloor(item.houseFloor),
              incomingTs,
              item.deletedAtMs ? Number(item.deletedAtMs) : null,
              bumpRev()
            );
          }
        }
      }

      // 2. Merge Household Tasks
      if (Array.isArray(push.tasks)) {
        const findStmt = this.db.prepare('SELECT * FROM household_tasks WHERE sync_id = ?');
        const upsertStmt = this.db.prepare(`
          INSERT INTO household_tasks
            (sync_id, title, description, category, season, system_sync_id, assignee, effort_points,
             cadence_days, next_due_epoch_day, last_completed_epoch_day, aurora_tip,
             is_seasonal_done_this_cycle, is_quiet_after_bedtime, alternates_partners,
             is_temporary, house_floor, is_survival_essential, micro_steps,
             handoff_from, handoff_to, handoff_note, handoff_at_ms,
             updated_at_ms, deleted_at_ms, server_revision)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
          ON CONFLICT(sync_id) DO UPDATE SET
            title = excluded.title,
            description = excluded.description,
            category = excluded.category,
            season = excluded.season,
            system_sync_id = excluded.system_sync_id,
            assignee = excluded.assignee,
            effort_points = excluded.effort_points,
            cadence_days = excluded.cadence_days,
            next_due_epoch_day = excluded.next_due_epoch_day,
            last_completed_epoch_day = excluded.last_completed_epoch_day,
            aurora_tip = excluded.aurora_tip,
            is_seasonal_done_this_cycle = excluded.is_seasonal_done_this_cycle,
            is_quiet_after_bedtime = excluded.is_quiet_after_bedtime,
            alternates_partners = excluded.alternates_partners,
            is_temporary = excluded.is_temporary,
            house_floor = excluded.house_floor,
            is_survival_essential = excluded.is_survival_essential,
            micro_steps = excluded.micro_steps,
            handoff_from = excluded.handoff_from,
            handoff_to = excluded.handoff_to,
            handoff_note = excluded.handoff_note,
            handoff_at_ms = excluded.handoff_at_ms,
            updated_at_ms = excluded.updated_at_ms,
            deleted_at_ms = excluded.deleted_at_ms,
            server_revision = excluded.server_revision
        `);

        for (const item of push.tasks) {
          if (!item || typeof item.syncId !== 'string' || !item.syncId) continue;
          const incomingTs = Number(item.updatedAtMs || 0);
          const existing = findStmt.get(item.syncId);
          if (!existing || incomingTs > existing.updated_at_ms) {
            const normItem = {
              syncId: item.syncId,
              title: String(item.title || '').slice(0, 160),
              description: String(item.description || '').slice(0, 600),
              category: String(item.category || 'WEEKLY_CHORE').slice(0, 40),
              season: item.season ? String(item.season).slice(0, 20) : null,
              systemSyncId: item.systemSyncId ? String(item.systemSyncId).slice(0, 64) : null,
              assignee: String(item.assignee || 'UNASSIGNED').slice(0, 24),
              effortPoints: Math.min(3, Math.max(1, Number(item.effortPoints || 1))),
              cadenceDays: Math.max(1, Number(item.cadenceDays || 7)),
              nextDueEpochDay: Number(item.nextDueEpochDay || 0),
              lastCompletedEpochDay: item.lastCompletedEpochDay != null ? Number(item.lastCompletedEpochDay) : null,
              auroraTip: String(item.auroraTip || '').slice(0, 600),
              isSeasonalDoneThisCycle: Boolean(item.isSeasonalDoneThisCycle),
              isQuietAfterBedtime: Boolean(item.isQuietAfterBedtime),
              alternatesPartners: Boolean(item.alternatesPartners),
              isTemporary: Boolean(item.isTemporary),
              houseFloor: normalizeFloor(item.houseFloor),
              isSurvivalEssential: Boolean(item.isSurvivalEssential),
              microSteps: normalizeMicroSteps(item.microSteps),
              handoffFrom: normalizeOptionalRole(item.handoffFrom),
              handoffTo: normalizeOptionalRole(item.handoffTo),
              handoffNote: String(item.handoffNote || '').trim().slice(0, 240),
              handoffAtMs: item.handoffAtMs != null ? Number(item.handoffAtMs) : null,
              updatedAtMs: incomingTs,
              deletedAtMs: item.deletedAtMs ? Number(item.deletedAtMs) : null
            };
            if (existing) {
              this._recordTaskRevision(existing, normItem, {
                changedBy: user?.username || 'phone',
                changeSource: 'phone_sync'
              });
            }
            upsertStmt.run(
              normItem.syncId,
              normItem.title,
              normItem.description,
              normItem.category,
              normItem.season,
              normItem.systemSyncId,
              normItem.assignee,
              normItem.effortPoints,
              normItem.cadenceDays,
              normItem.nextDueEpochDay,
              normItem.lastCompletedEpochDay,
              normItem.auroraTip,
              normItem.isSeasonalDoneThisCycle ? 1 : 0,
              normItem.isQuietAfterBedtime ? 1 : 0,
              normItem.alternatesPartners ? 1 : 0,
              normItem.isTemporary ? 1 : 0,
              normItem.houseFloor,
              normItem.isSurvivalEssential ? 1 : 0,
              normItem.microSteps,
              normItem.handoffFrom,
              normItem.handoffTo,
              normItem.handoffNote,
              normItem.handoffAtMs,
              normItem.updatedAtMs,
              normItem.deletedAtMs,
              bumpRev()
            );
          }
        }
      }

      // 3. Merge Service Logs
      if (Array.isArray(push.serviceLogs)) {
        const findStmt = this.db.prepare('SELECT updated_at_ms FROM service_logs WHERE sync_id = ?');
        const upsertStmt = this.db.prepare(`
          INSERT INTO service_logs
            (sync_id, system_sync_id, performed_epoch_day, performed_by, summary, cost_cents,
             notes, vendor_name, receipt_photo_base64, updated_at_ms, deleted_at_ms, server_revision)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
          ON CONFLICT(sync_id) DO UPDATE SET
            system_sync_id = excluded.system_sync_id,
            performed_epoch_day = excluded.performed_epoch_day,
            performed_by = excluded.performed_by,
            summary = excluded.summary,
            cost_cents = excluded.cost_cents,
            notes = excluded.notes,
            vendor_name = excluded.vendor_name,
            receipt_photo_base64 = excluded.receipt_photo_base64,
            updated_at_ms = excluded.updated_at_ms,
            deleted_at_ms = excluded.deleted_at_ms,
            server_revision = excluded.server_revision
        `);

        for (const item of push.serviceLogs) {
          if (!item || typeof item.syncId !== 'string' || !item.syncId) continue;
          const incomingTs = Number(item.updatedAtMs || 0);
          const existing = findStmt.get(item.syncId);
          if (!existing || incomingTs > existing.updated_at_ms) {
            upsertStmt.run(
              item.syncId,
              String(item.systemSyncId || '').slice(0, 64),
              Number(item.performedEpochDay || 0),
              String(item.performedBy || user.role).slice(0, 24),
              String(item.summary || '').slice(0, 200),
              Math.max(0, Number(item.costCents || 0)),
              String(item.notes || '').slice(0, 800),
              String(item.vendorName || '').trim().slice(0, 100),
              normalizeReceiptBase64(item.receiptPhotoBase64 || ''),
              incomingTs,
              item.deletedAtMs ? Number(item.deletedAtMs) : null,
              bumpRev()
            );
          }
        }
      }

      // 4. Merge Toddler Chores
      if (Array.isArray(push.toddlerChores)) {
        const findStmt = this.db.prepare('SELECT updated_at_ms FROM toddler_chores WHERE sync_id = ?');
        const upsertStmt = this.db.prepare(`
          INSERT INTO toddler_chores
            (sync_id, title, encouragement, icon_key, stars_earned_this_week, completed_today,
             updated_at_ms, deleted_at_ms, server_revision)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
          ON CONFLICT(sync_id) DO UPDATE SET
            title = excluded.title,
            encouragement = excluded.encouragement,
            icon_key = excluded.icon_key,
            stars_earned_this_week = excluded.stars_earned_this_week,
            completed_today = excluded.completed_today,
            updated_at_ms = excluded.updated_at_ms,
            deleted_at_ms = excluded.deleted_at_ms,
            server_revision = excluded.server_revision
        `);

        for (const item of push.toddlerChores) {
          if (!item || typeof item.syncId !== 'string' || !item.syncId) continue;
          const incomingTs = Number(item.updatedAtMs || 0);
          const existing = findStmt.get(item.syncId);
          if (!existing || incomingTs > existing.updated_at_ms) {
            upsertStmt.run(
              item.syncId,
              String(item.title || '').slice(0, 120),
              String(item.encouragement || '').slice(0, 120),
              String(item.iconKey || 'toys').slice(0, 32),
              Math.max(0, Number(item.starsEarnedThisWeek || 0)),
              item.completedToday ? 1 : 0,
              incomingTs,
              item.deletedAtMs ? Number(item.deletedAtMs) : null,
              bumpRev()
            );
          }
        }
      }

      // 5. Merge Append-Only Task Completion Events (keyed by syncId; supports tombstone undo)
      if (Array.isArray(push.completionEvents)) {
        const findStmt = this.db.prepare('SELECT updated_at_ms FROM task_completion_events WHERE sync_id = ?');
        const upsertStmt = this.db.prepare(`
          INSERT INTO task_completion_events
            (sync_id, task_sync_id, task_title, completed_by, effort_points, completed_epoch_day,
             previous_due_epoch_day, previous_last_completed_epoch_day, previous_seasonal_done,
             previous_assignee, linked_service_log_sync_id, updated_at_ms, deleted_at_ms, server_revision)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
          ON CONFLICT(sync_id) DO UPDATE SET
            deleted_at_ms = excluded.deleted_at_ms,
            updated_at_ms = excluded.updated_at_ms,
            server_revision = excluded.server_revision
        `);

        for (const item of push.completionEvents) {
          if (!item || typeof item.syncId !== 'string' || !item.syncId) continue;
          const incomingTs = Number(item.updatedAtMs || 0);
          const existing = findStmt.get(item.syncId);
          if (!existing || incomingTs > existing.updated_at_ms) {
            upsertStmt.run(
              item.syncId,
              String(item.taskSyncId || '').slice(0, 64),
              String(item.taskTitle || '').slice(0, 160),
              String(item.completedBy || user.role).slice(0, 24),
              Math.min(3, Math.max(1, Number(item.effortPoints || 1))),
              Number(item.completedEpochDay || 0),
              Number(item.previousDueEpochDay || 0),
              item.previousLastCompletedEpochDay != null ? Number(item.previousLastCompletedEpochDay) : null,
              item.previousSeasonalDone ? 1 : 0,
              String(item.previousAssignee || 'UNASSIGNED').slice(0, 24),
              item.linkedServiceLogSyncId ? String(item.linkedServiceLogSyncId).slice(0, 64) : null,
              incomingTs,
              item.deletedAtMs ? Number(item.deletedAtMs) : null,
              bumpRev()
            );
          }
        }
      }

      // 5b. Merge Supply & Restock Items
      if (Array.isArray(push.supplyItems)) {
        const findStmt = this.db.prepare('SELECT updated_at_ms FROM supply_items WHERE sync_id = ?');
        const upsertStmt = this.db.prepare(`
          INSERT INTO supply_items
            (sync_id, name, category, spec_or_size, quantity_note, system_sync_id,
             needs_restock, marked_low_by, updated_at_ms, deleted_at_ms, server_revision)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
          ON CONFLICT(sync_id) DO UPDATE SET
            name = excluded.name,
            category = excluded.category,
            spec_or_size = excluded.spec_or_size,
            quantity_note = excluded.quantity_note,
            system_sync_id = excluded.system_sync_id,
            needs_restock = excluded.needs_restock,
            marked_low_by = excluded.marked_low_by,
            updated_at_ms = excluded.updated_at_ms,
            deleted_at_ms = excluded.deleted_at_ms,
            server_revision = excluded.server_revision
        `);

        for (const item of push.supplyItems) {
          if (!item || typeof item.syncId !== 'string' || !item.syncId) continue;
          const incomingTs = Number(item.updatedAtMs || 0);
          const existing = findStmt.get(item.syncId);
          if (!existing || incomingTs > existing.updated_at_ms) {
            upsertStmt.run(
              item.syncId,
              String(item.name || '').trim().slice(0, 140),
              normalizeSupplyCategory(item.category),
              String(item.specOrSize || '').trim().slice(0, 180),
              String(item.quantityNote || '').trim().slice(0, 120),
              item.systemSyncId ? String(item.systemSyncId).slice(0, 64) : null,
              item.needsRestock ? 1 : 0,
              normalizeOptionalRole(item.markedLowBy),
              incomingTs,
              item.deletedAtMs ? Number(item.deletedAtMs) : null,
              bumpRev()
            );
          }
        }
      }

      // 6. Optional shared household settings patch (parents only)
      if (push.settings && user.role !== 'CHILD') {
        const currentSettings = this.db.prepare('SELECT * FROM household_settings WHERE id = 1').get();
        const incomingTs = Number(push.settings.updatedAtMs || 0);
        if (incomingTs > currentSettings.updated_at_ms) {
          const rev = bumpRev();
          this.db
            .prepare(
              `UPDATE household_settings
               SET toddler_name = ?, weekly_star_goal = ?, weekly_reward_title = ?,
                   young_child_helper_enabled = ?, updated_at_ms = ?, server_revision = ?
               WHERE id = 1`
            )
            .run(
              String(push.settings.toddlerName || currentSettings.toddler_name).slice(0, 40),
              Math.min(30, Math.max(3, Number(push.settings.weeklyStarGoal || currentSettings.weekly_star_goal))),
              String(push.settings.weeklyRewardTitle || currentSettings.weekly_reward_title).slice(0, 80),
              push.settings.youngChildHelperEnabled ? 1 : 0,
              incomingTs,
              rev
            );
        }
      }

      this.db.prepare('UPDATE users SET last_synced_at_ms = ? WHERE id = ?').run(Date.now(), user.id);
      this.db.exec('COMMIT;');
    } catch (err) {
      this.db.exec('ROLLBACK;');
      throw err;
    }

    // Pull delta strictly newer than client's lastSyncedRevision
    const pullSystems = this.db
      .prepare('SELECT * FROM home_systems WHERE server_revision > ?')
      .all(sinceRevision)
      .map((r) => ({
        syncId: r.sync_id,
        name: r.name,
        category: r.category,
        condition: r.condition,
        installEra: r.install_era,
        modelOrSpec: r.model_or_spec,
        filterOrSupplyNote: r.filter_or_supply_note,
        safetyOrWatchNote: r.safety_or_watch_note,
        iconKey: r.icon_key,
        houseFloor: r.house_floor || 'WHOLE_HOME',
        updatedAtMs: r.updated_at_ms,
        deletedAtMs: r.deleted_at_ms
      }));

    const pullTasks = this.db
      .prepare('SELECT * FROM household_tasks WHERE server_revision > ?')
      .all(sinceRevision)
      .map((r) => ({
        syncId: r.sync_id,
        title: r.title,
        description: r.description,
        category: r.category,
        season: r.season,
        systemSyncId: r.system_sync_id,
        assignee: r.assignee,
        effortPoints: r.effort_points,
        cadenceDays: r.cadence_days,
        nextDueEpochDay: r.next_due_epoch_day,
        lastCompletedEpochDay: r.last_completed_epoch_day,
        auroraTip: r.aurora_tip,
        isSeasonalDoneThisCycle: Boolean(r.is_seasonal_done_this_cycle),
        isQuietAfterBedtime: Boolean(r.is_quiet_after_bedtime),
        alternatesPartners: Boolean(r.alternates_partners),
        isTemporary: Boolean(r.is_temporary),
        houseFloor: r.house_floor || 'WHOLE_HOME',
        isSurvivalEssential: Boolean(r.is_survival_essential),
        microSteps: r.micro_steps || '',
        handoffFrom: r.handoff_from || null,
        handoffTo: r.handoff_to || null,
        handoffNote: r.handoff_note || '',
        handoffAtMs: r.handoff_at_ms != null ? r.handoff_at_ms : null,
        updatedAtMs: r.updated_at_ms,
        deletedAtMs: r.deleted_at_ms
      }));

    const pullLogs = this.db
      .prepare('SELECT * FROM service_logs WHERE server_revision > ?')
      .all(sinceRevision)
      .map((r) => ({
        syncId: r.sync_id,
        systemSyncId: r.system_sync_id,
        performedEpochDay: r.performed_epoch_day,
        performedBy: r.performed_by,
        summary: r.summary,
        costCents: r.cost_cents,
        notes: r.notes,
        vendorName: r.vendor_name || '',
        receiptPhotoBase64: r.receipt_photo_base64 || '',
        updatedAtMs: r.updated_at_ms,
        deletedAtMs: r.deleted_at_ms
      }));

    const pullToddler = this.db
      .prepare('SELECT * FROM toddler_chores WHERE server_revision > ?')
      .all(sinceRevision)
      .map((r) => ({
        syncId: r.sync_id,
        title: r.title,
        encouragement: r.encouragement,
        iconKey: r.icon_key,
        starsEarnedThisWeek: r.stars_earned_this_week,
        completedToday: Boolean(r.completed_today),
        updatedAtMs: r.updated_at_ms,
        deletedAtMs: r.deleted_at_ms
      }));

    const pullCompletions = this.db
      .prepare('SELECT * FROM task_completion_events WHERE server_revision > ?')
      .all(sinceRevision)
      .map((r) => ({
        syncId: r.sync_id,
        taskSyncId: r.task_sync_id,
        taskTitle: r.task_title,
        completedBy: r.completed_by,
        effortPoints: r.effort_points,
        completedEpochDay: r.completed_epoch_day,
        previousDueEpochDay: r.previous_due_epoch_day,
        previousLastCompletedEpochDay: r.previous_last_completed_epoch_day,
        previousSeasonalDone: Boolean(r.previous_seasonal_done),
        previousAssignee: r.previous_assignee,
        linkedServiceLogSyncId: r.linked_service_log_sync_id,
        updatedAtMs: r.updated_at_ms,
        deletedAtMs: r.deleted_at_ms
      }));

    const pullSupplyItems = this.db
      .prepare('SELECT * FROM supply_items WHERE server_revision > ?')
      .all(sinceRevision)
      .map((r) => this._mapSupplyRow(r));

    return {
      serverRevision: this.getServerRevision(),
      catalogEpoch: this.getCatalogEpoch(),
      serverTimeMs: Date.now(),
      authenticatedUser: {
        id: user.id,
        username: user.username,
        role: user.role
      },
      household: this.getHouseholdDirectoryAndSettings(),
      pull: {
        systems: pullSystems,
        tasks: pullTasks,
        serviceLogs: pullLogs,
        toddlerChores: pullToddler,
        completionEvents: pullCompletions,
        supplyItems: pullSupplyItems
      }
    };
  }

  saveCveReport(report) {
    this.db
      .prepare(
        `INSERT INTO cve_reports (checked_at_ms, node_version, recommended_action, summary, report_json)
         VALUES (?, ?, ?, ?, ?)`
      )
      .run(
        report.checkedAtMs,
        report.nodeVersion,
        report.recommendedAction,
        report.summary,
        JSON.stringify(report)
      );
    this.db
      .prepare('DELETE FROM cve_reports WHERE id NOT IN (SELECT id FROM cve_reports ORDER BY id DESC LIMIT 20)')
      .run();
  }

  getLatestCveReport() {
    const row = this.db
      .prepare('SELECT report_json FROM cve_reports ORDER BY id DESC LIMIT 1')
      .get();
    if (!row) return null;
    try {
      return JSON.parse(row.report_json);
    } catch {
      return null;
    }
  }

  // ==================== ADMIN CATALOG CRUD (PORT 3481) ====================

  _todayEpochDay() {
    return Math.floor(Date.now() / 86_400_000);
  }

  _mapSystemRow(r) {
    return {
      syncId: r.sync_id,
      name: r.name,
      category: r.category,
      condition: r.condition,
      installEra: r.install_era,
      modelOrSpec: r.model_or_spec,
      filterOrSupplyNote: r.filter_or_supply_note,
      safetyOrWatchNote: r.safety_or_watch_note,
      iconKey: r.icon_key,
      houseFloor: r.house_floor || 'WHOLE_HOME',
      updatedAtMs: r.updated_at_ms,
      deletedAtMs: r.deleted_at_ms
    };
  }

  _mapTaskRow(r) {
    return {
      syncId: r.sync_id,
      title: r.title,
      description: r.description,
      category: r.category,
      season: r.season,
      systemSyncId: r.system_sync_id,
      assignee: r.assignee,
      effortPoints: r.effort_points,
      cadenceDays: r.cadence_days,
      nextDueEpochDay: r.next_due_epoch_day,
      lastCompletedEpochDay: r.last_completed_epoch_day,
      auroraTip: r.aurora_tip,
      isSeasonalDoneThisCycle: Boolean(r.is_seasonal_done_this_cycle),
      isQuietAfterBedtime: Boolean(r.is_quiet_after_bedtime),
      alternatesPartners: Boolean(r.alternates_partners),
      isTemporary: Boolean(r.is_temporary),
      houseFloor: r.house_floor || 'WHOLE_HOME',
      isSurvivalEssential: Boolean(r.is_survival_essential),
      microSteps: r.micro_steps || '',
      handoffFrom: r.handoff_from || null,
      handoffTo: r.handoff_to || null,
      handoffNote: r.handoff_note || '',
      handoffAtMs: r.handoff_at_ms != null ? r.handoff_at_ms : null,
      updatedAtMs: r.updated_at_ms,
      deletedAtMs: r.deleted_at_ms
    };
  }

  _mapToddlerRow(r) {
    return {
      syncId: r.sync_id,
      title: r.title,
      encouragement: r.encouragement,
      iconKey: r.icon_key,
      starsEarnedThisWeek: r.stars_earned_this_week,
      completedToday: Boolean(r.completed_today),
      updatedAtMs: r.updated_at_ms,
      deletedAtMs: r.deleted_at_ms
    };
  }

  _mapSupplyRow(r) {
    return {
      syncId: r.sync_id,
      name: r.name,
      category: r.category || 'HOME_SYSTEM',
      specOrSize: r.spec_or_size || '',
      quantityNote: r.quantity_note || '',
      systemSyncId: r.system_sync_id || null,
      needsRestock: Boolean(r.needs_restock),
      markedLowBy: r.marked_low_by || null,
      updatedAtMs: r.updated_at_ms,
      deletedAtMs: r.deleted_at_ms
    };
  }

  _mapServiceLogRow(r) {
    return {
      syncId: r.sync_id,
      systemSyncId: r.system_sync_id,
      performedEpochDay: r.performed_epoch_day,
      performedBy: r.performed_by,
      summary: r.summary,
      costCents: r.cost_cents,
      notes: r.notes,
      vendorName: r.vendor_name || '',
      receiptPhotoBase64: r.receipt_photo_base64 || '',
      updatedAtMs: r.updated_at_ms,
      deletedAtMs: r.deleted_at_ms
    };
  }

  getAdminCatalog() {
    const systems = this.db
      .prepare('SELECT * FROM home_systems WHERE deleted_at_ms IS NULL ORDER BY name ASC')
      .all()
      .map((r) => this._mapSystemRow(r));

    const revCountRows = this.db
      .prepare('SELECT task_sync_id, COUNT(*) AS cnt FROM task_revisions GROUP BY task_sync_id')
      .all();
    const revCountMap = new Map(revCountRows.map((row) => [row.task_sync_id, Number(row.cnt || 0)]));

    const tasks = this.db
      .prepare(
        `SELECT * FROM household_tasks
         WHERE deleted_at_ms IS NULL
         ORDER BY is_temporary DESC, next_due_epoch_day ASC, title ASC`
      )
      .all()
      .map((r) => ({
        ...this._mapTaskRow(r),
        revisionCount: revCountMap.get(r.sync_id) || 0
      }));

    const toddlerChores = this.db
      .prepare('SELECT * FROM toddler_chores WHERE deleted_at_ms IS NULL ORDER BY title ASC')
      .all()
      .map((r) => this._mapToddlerRow(r));

    const supplyItems = this.db
      .prepare('SELECT * FROM supply_items WHERE deleted_at_ms IS NULL ORDER BY needs_restock DESC, name ASC')
      .all()
      .map((r) => this._mapSupplyRow(r));

    const serviceLogs = this.db
      .prepare('SELECT * FROM service_logs WHERE deleted_at_ms IS NULL ORDER BY performed_epoch_day DESC, updated_at_ms DESC LIMIT 60')
      .all()
      .map((r) => this._mapServiceLogRow(r));

    return {
      serverRevision: this.getServerRevision(),
      todayEpochDay: this._todayEpochDay(),
      household: this.getHouseholdDirectoryAndSettings(),
      systems,
      tasks,
      toddlerChores,
      supplyItems,
      serviceLogs
    };
  }

  _validateTaskInput(input, existing = null) {
    const validCategories = new Set(['DAILY_CHORE', 'WEEKLY_CHORE', 'SYSTEM_MAINTENANCE', 'SEASONAL_AURORA']);
    const validSeasons = new Set(['SPRING', 'SUMMER', 'FALL', 'WINTER']);
    const validAssignees = new Set(['PARTNER_1', 'PARTNER_2', 'CHILD', 'UNASSIGNED']);

    const title = String(input.title ?? existing?.title ?? '').trim().slice(0, 160);
    if (!title) throw new Error('Task title is required');

    const category = String(input.category ?? existing?.category ?? 'WEEKLY_CHORE');
    if (!validCategories.has(category)) throw new Error('Invalid task category');

    let season = input.season !== undefined ? input.season : existing?.season ?? null;
    if (category !== 'SEASONAL_AURORA') {
      season = null;
    } else if (!season || !validSeasons.has(String(season))) {
      season = 'SPRING';
    }

    const assignee = String(input.assignee ?? existing?.assignee ?? 'UNASSIGNED');
    if (!validAssignees.has(assignee)) throw new Error('Invalid assignee role');

    const systemSyncIdRaw = input.systemSyncId !== undefined ? input.systemSyncId : existing?.system_sync_id ?? null;
    const systemSyncId = systemSyncIdRaw ? String(systemSyncIdRaw).trim().slice(0, 64) : null;

    const effortPoints = Math.min(3, Math.max(1, Number(input.effortPoints ?? existing?.effort_points ?? 1) || 1));
    const cadenceDays = Math.min(730, Math.max(1, Number(input.cadenceDays ?? existing?.cadence_days ?? 7) || 7));
    const nextDueEpochDay = Number.isFinite(Number(input.nextDueEpochDay))
      ? Number(input.nextDueEpochDay)
      : (existing?.next_due_epoch_day ?? this._todayEpochDay());

    return {
      title,
      description: String(input.description ?? existing?.description ?? '').trim().slice(0, 600),
      category,
      season,
      systemSyncId,
      assignee,
      effortPoints,
      cadenceDays,
      nextDueEpochDay,
      auroraTip: String(input.auroraTip ?? existing?.aurora_tip ?? '').trim().slice(0, 600),
      isSeasonalDoneThisCycle: input.isSeasonalDoneThisCycle !== undefined
        ? (input.isSeasonalDoneThisCycle ? 1 : 0)
        : (existing?.is_seasonal_done_this_cycle ?? 0),
      isQuietAfterBedtime: input.isQuietAfterBedtime !== undefined
        ? (input.isQuietAfterBedtime ? 1 : 0)
        : (existing?.is_quiet_after_bedtime ?? 0),
      alternatesPartners: input.alternatesPartners !== undefined
        ? (input.alternatesPartners ? 1 : 0)
        : (existing?.alternates_partners ?? 0),
      isTemporary: input.isTemporary !== undefined
        ? (input.isTemporary ? 1 : 0)
        : (existing?.is_temporary ?? 0),
      houseFloor: normalizeFloor(input.houseFloor ?? existing?.house_floor, 'WHOLE_HOME'),
      isSurvivalEssential: input.isSurvivalEssential !== undefined
        ? (input.isSurvivalEssential ? 1 : 0)
        : (existing?.is_survival_essential ?? 0),
      microSteps: input.microSteps !== undefined
        ? normalizeMicroSteps(input.microSteps)
        : (existing?.micro_steps ?? '')
    };
  }

  adminCreateTask(input, actor = 'admin') {
    const clean = this._validateTaskInput(input);
    const syncId = crypto.randomUUID();
    const now = Date.now();
    const rev = this.nextRevision();

    this.db
      .prepare(
        `INSERT INTO household_tasks
          (sync_id, title, description, category, season, system_sync_id, assignee, effort_points,
           cadence_days, next_due_epoch_day, last_completed_epoch_day, aurora_tip,
           is_seasonal_done_this_cycle, is_quiet_after_bedtime, alternates_partners,
           is_temporary, house_floor, is_survival_essential, micro_steps, updated_at_ms, deleted_at_ms, server_revision)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NULL, ?, ?, ?, ?, ?, ?, ?, ?, ?, NULL, ?)`
      )
      .run(
        syncId,
        clean.title,
        clean.description,
        clean.category,
        clean.season,
        clean.systemSyncId,
        clean.assignee,
        clean.effortPoints,
        clean.cadenceDays,
        clean.nextDueEpochDay,
        clean.auroraTip,
        clean.isSeasonalDoneThisCycle,
        clean.isQuietAfterBedtime,
        clean.alternatesPartners,
        clean.isTemporary,
        clean.houseFloor,
        clean.isSurvivalEssential,
        clean.microSteps,
        now,
        rev
      );

    this.logAudit('task_created', actor, null, `Created task "${clean.title}" (every ${clean.cadenceDays}d)`);
    const row = this.db.prepare('SELECT * FROM household_tasks WHERE sync_id = ?').get(syncId);
    return this._mapTaskRow(row);
  }

  _describeTaskChanges(prev, next) {
    const changes = [];
    if (prev.title !== next.title) changes.push('title');
    if ((prev.description || '') !== (next.description || '')) changes.push('description');
    if (prev.category !== next.category) changes.push(`category (${prev.category} → ${next.category})`);
    if ((prev.season || null) !== (next.season || null)) changes.push(`season (${prev.season || 'none'} → ${next.season || 'none'})`);
    if ((prev.systemSyncId || null) !== (next.systemSyncId || null)) changes.push('linked system');
    if (prev.assignee !== next.assignee) changes.push(`assignee (${prev.assignee} → ${next.assignee})`);
    if (prev.effortPoints !== next.effortPoints) changes.push(`effort (${prev.effortPoints} → ${next.effortPoints} pt)`);
    if (prev.cadenceDays !== next.cadenceDays) changes.push(`cadence (${prev.cadenceDays}d → ${next.cadenceDays}d)`);
    if (prev.nextDueEpochDay !== next.nextDueEpochDay) changes.push('due date');
    if ((prev.lastCompletedEpochDay ?? null) !== (next.lastCompletedEpochDay ?? null)) changes.push('completion state');
    if ((prev.auroraTip || '') !== (next.auroraTip || '')) changes.push('homeowner tip');
    if (Boolean(prev.isSeasonalDoneThisCycle) !== Boolean(next.isSeasonalDoneThisCycle)) changes.push('seasonal status');
    if (Boolean(prev.isQuietAfterBedtime) !== Boolean(next.isQuietAfterBedtime)) changes.push('quiet-hours flag');
    if (Boolean(prev.alternatesPartners) !== Boolean(next.alternatesPartners)) changes.push('alternating flag');
    if (Boolean(prev.isTemporary) !== Boolean(next.isTemporary)) changes.push(next.isTemporary ? 'marked temporary' : 'made permanent');
    if ((prev.houseFloor || 'WHOLE_HOME') !== (next.houseFloor || 'WHOLE_HOME')) changes.push(`floor (${prev.houseFloor} → ${next.houseFloor})`);
    if (Boolean(prev.isSurvivalEssential) !== Boolean(next.isSurvivalEssential)) changes.push('survival essential flag');
    if ((prev.microSteps || '') !== (next.microSteps || '')) changes.push('micro-steps');
    if ((prev.handoffTo || null) !== (next.handoffTo || null) || (prev.handoffNote || '') !== (next.handoffNote || '')) {
      changes.push('handoff');
    }
    if (Boolean(prev.deletedAtMs) !== Boolean(next.deletedAtMs)) {
      changes.push(next.deletedAtMs ? 'archived/deleted' : 'restored');
    }
    return changes;
  }

  _recordTaskRevision(existingRow, nextMapped, { changedBy = 'admin', changeSource = 'admin_edit', summaryOverride = null } = {}) {
    if (!existingRow) return false;
    const prevMapped = this._mapTaskRow(existingRow);
    const changes = nextMapped ? this._describeTaskChanges(prevMapped, nextMapped) : [];
    if (!summaryOverride && changes.length === 0) return false;

    const summary = String(
      summaryOverride || `Changed ${changes.join(', ')}`
    ).slice(0, 300);

    this.db
      .prepare(
        `INSERT INTO task_revisions
          (task_sync_id, changed_at_ms, changed_by, change_source, change_summary, snapshot_json)
         VALUES (?, ?, ?, ?, ?, ?)`
      )
      .run(
        existingRow.sync_id,
        Date.now(),
        String(changedBy || 'admin').slice(0, 64),
        String(changeSource || 'admin_edit').slice(0, 32),
        summary,
        JSON.stringify(prevMapped)
      );

    // Keep most recent 25 snapshots per task so SQLite stays compact
    this.db
      .prepare(
        `DELETE FROM task_revisions
         WHERE task_sync_id = ?
           AND id NOT IN (
             SELECT id FROM task_revisions
             WHERE task_sync_id = ?
             ORDER BY id DESC
             LIMIT 25
           )`
      )
      .run(existingRow.sync_id, existingRow.sync_id);
    return true;
  }

  getTaskHistory(syncId) {
    const taskRow = this.db
      .prepare('SELECT * FROM household_tasks WHERE sync_id = ?')
      .get(syncId);
    if (!taskRow) return null;

    const rows = this.db
      .prepare(
        `SELECT id, task_sync_id, changed_at_ms, changed_by, change_source, change_summary, snapshot_json
         FROM task_revisions
         WHERE task_sync_id = ?
         ORDER BY id DESC
         LIMIT 25`
      )
      .all(syncId);

    const revisions = rows.map((row) => {
      let snapshot = null;
      try {
        snapshot = JSON.parse(row.snapshot_json);
      } catch {
        snapshot = null;
      }
      return {
        id: row.id,
        taskSyncId: row.task_sync_id,
        changedAtMs: row.changed_at_ms,
        changedBy: row.changed_by,
        changeSource: row.change_source,
        changeSummary: row.change_summary,
        snapshot
      };
    });

    return {
      task: this._mapTaskRow(taskRow),
      revisions
    };
  }

  adminRevertTask(syncId, revisionId, actor = 'admin') {
    const revNum = Number(revisionId);
    if (!Number.isInteger(revNum) || revNum <= 0) {
      throw new Error('Invalid revision ID');
    }

    this.db.exec('BEGIN IMMEDIATE;');
    try {
      const existing = this.db
        .prepare('SELECT * FROM household_tasks WHERE sync_id = ?')
        .get(syncId);
      if (!existing) {
        this.db.exec('ROLLBACK;');
        return null;
      }

      const revRow = this.db
        .prepare('SELECT * FROM task_revisions WHERE id = ? AND task_sync_id = ?')
        .get(revNum, syncId);
      if (!revRow) {
        this.db.exec('ROLLBACK;');
        throw new Error('Revision snapshot not found for this task');
      }

      let snap;
      try {
        snap = JSON.parse(revRow.snapshot_json);
      } catch {
        this.db.exec('ROLLBACK;');
        throw new Error('Stored revision snapshot is corrupted');
      }

      // Snapshot the current state first so even an accidental revert can be undone
      this._recordTaskRevision(existing, snap, {
        changedBy: actor,
        changeSource: 'admin_revert',
        summaryOverride: `Reverted to snapshot #${revRow.id}`
      });

      const now = Math.max(Date.now(), (existing.updated_at_ms || 0) + 1);
      const rev = this.nextRevision();

      this.db
        .prepare(
          `UPDATE household_tasks
           SET title = ?, description = ?, category = ?, season = ?, system_sync_id = ?,
               assignee = ?, effort_points = ?, cadence_days = ?, next_due_epoch_day = ?,
               last_completed_epoch_day = ?, aurora_tip = ?, is_seasonal_done_this_cycle = ?,
               is_quiet_after_bedtime = ?, alternates_partners = ?, is_temporary = ?,
               house_floor = ?, is_survival_essential = ?, micro_steps = ?,
               handoff_from = ?, handoff_to = ?, handoff_note = ?, handoff_at_ms = ?,
               updated_at_ms = ?, deleted_at_ms = NULL, server_revision = ?
           WHERE sync_id = ?`
        )
        .run(
          String(snap.title || existing.title).slice(0, 160),
          String(snap.description ?? '').slice(0, 600),
          String(snap.category || 'WEEKLY_CHORE').slice(0, 40),
          snap.season ? String(snap.season).slice(0, 20) : null,
          snap.systemSyncId ? String(snap.systemSyncId).slice(0, 64) : null,
          String(snap.assignee || 'UNASSIGNED').slice(0, 24),
          Math.min(3, Math.max(1, Number(snap.effortPoints || 1))),
          Math.max(1, Number(snap.cadenceDays || 7)),
          Number(snap.nextDueEpochDay ?? existing.next_due_epoch_day),
          snap.lastCompletedEpochDay != null ? Number(snap.lastCompletedEpochDay) : null,
          String(snap.auroraTip ?? '').slice(0, 600),
          snap.isSeasonalDoneThisCycle ? 1 : 0,
          snap.isQuietAfterBedtime ? 1 : 0,
          snap.alternatesPartners ? 1 : 0,
          snap.isTemporary ? 1 : 0,
          normalizeFloor(snap.houseFloor, 'WHOLE_HOME'),
          snap.isSurvivalEssential ? 1 : 0,
          normalizeMicroSteps(snap.microSteps),
          normalizeOptionalRole(snap.handoffFrom),
          normalizeOptionalRole(snap.handoffTo),
          String(snap.handoffNote || '').trim().slice(0, 240),
          snap.handoffAtMs != null ? Number(snap.handoffAtMs) : null,
          now,
          rev,
          syncId
        );

      this.logAudit(
        'task_reverted',
        actor,
        null,
        `Reverted task "${String(snap.title || existing.title)}" to revision #${revRow.id}`
      );

      this.db.exec('COMMIT;');
      const updated = this.db.prepare('SELECT * FROM household_tasks WHERE sync_id = ?').get(syncId);
      return {
        task: this._mapTaskRow(updated),
        serverRevision: this.getServerRevision()
      };
    } catch (err) {
      this.db.exec('ROLLBACK;');
      throw err;
    }
  }

  adminUpdateTask(syncId, input, actor = 'admin', options = {}) {
    const existing = this.db
      .prepare('SELECT * FROM household_tasks WHERE sync_id = ? AND deleted_at_ms IS NULL')
      .get(syncId);
    if (!existing) return null;

    const clean = this._validateTaskInput(input, existing);
    const now = Math.max(Date.now(), existing.updated_at_ms + 1);
    const rev = this.nextRevision();

    const nextMapped = {
      ...this._mapTaskRow(existing),
      title: clean.title,
      description: clean.description,
      category: clean.category,
      season: clean.season,
      systemSyncId: clean.systemSyncId,
      assignee: clean.assignee,
      effortPoints: clean.effortPoints,
      cadenceDays: clean.cadenceDays,
      nextDueEpochDay: clean.nextDueEpochDay,
      auroraTip: clean.auroraTip,
      isSeasonalDoneThisCycle: Boolean(clean.isSeasonalDoneThisCycle),
      isQuietAfterBedtime: Boolean(clean.isQuietAfterBedtime),
      alternatesPartners: Boolean(clean.alternatesPartners),
      isTemporary: Boolean(clean.isTemporary),
      houseFloor: clean.houseFloor,
      isSurvivalEssential: Boolean(clean.isSurvivalEssential),
      microSteps: clean.microSteps
    };

    this._recordTaskRevision(existing, nextMapped, {
      changedBy: actor,
      changeSource: options.changeSource || 'admin_edit',
      summaryOverride: options.summaryOverride || null
    });

    this.db
      .prepare(
        `UPDATE household_tasks
         SET title = ?, description = ?, category = ?, season = ?, system_sync_id = ?,
             assignee = ?, effort_points = ?, cadence_days = ?, next_due_epoch_day = ?,
             aurora_tip = ?, is_seasonal_done_this_cycle = ?, is_quiet_after_bedtime = ?,
             alternates_partners = ?, is_temporary = ?, house_floor = ?,
             is_survival_essential = ?, micro_steps = ?, updated_at_ms = ?, server_revision = ?
         WHERE sync_id = ?`
      )
      .run(
        clean.title,
        clean.description,
        clean.category,
        clean.season,
        clean.systemSyncId,
        clean.assignee,
        clean.effortPoints,
        clean.cadenceDays,
        clean.nextDueEpochDay,
        clean.auroraTip,
        clean.isSeasonalDoneThisCycle,
        clean.isQuietAfterBedtime,
        clean.alternatesPartners,
        clean.isTemporary,
        clean.houseFloor,
        clean.isSurvivalEssential,
        clean.microSteps,
        now,
        rev,
        syncId
      );

    this.logAudit('task_updated', actor, null, `Updated task "${clean.title}"`);
    const row = this.db.prepare('SELECT * FROM household_tasks WHERE sync_id = ?').get(syncId);
    return this._mapTaskRow(row);
  }

  adminPromoteTask(syncId, input = {}, actor = 'admin') {
    const promoted = this.adminUpdateTask(
      syncId,
      { ...input, isTemporary: false },
      actor,
      { changeSource: 'admin_promote' }
    );
    if (promoted) {
      this.logAudit(
        'task_promoted',
        actor,
        null,
        `Promoted temporary task "${promoted.title}" to permanent (every ${promoted.cadenceDays}d)`
      );
    }
    return promoted;
  }

  adminDeleteTask(syncId, actor = 'admin') {
    const existing = this.db
      .prepare('SELECT * FROM household_tasks WHERE sync_id = ? AND deleted_at_ms IS NULL')
      .get(syncId);
    if (!existing) return false;
    const now = Math.max(Date.now(), existing.updated_at_ms + 1);
    const rev = this.nextRevision();
    this._recordTaskRevision(existing, null, {
      changedBy: actor,
      changeSource: 'admin_delete',
      summaryOverride: 'Deleted task'
    });
    this.db
      .prepare('UPDATE household_tasks SET deleted_at_ms = ?, updated_at_ms = ?, server_revision = ? WHERE sync_id = ?')
      .run(now, now, rev, syncId);
    this.logAudit('task_deleted', actor, null, `Removed task "${existing.title}"`);
    return true;
  }

  _validateSystemInput(input, existing = null) {
    const validConditions = new Set(['NEW', 'REFRESHED', 'AGING_WATCH']);
    const name = String(input.name ?? existing?.name ?? '').trim().slice(0, 120);
    if (!name) throw new Error('System name is required');
    const condition = String(input.condition ?? existing?.condition ?? 'REFRESHED');
    if (!validConditions.has(condition)) throw new Error('Invalid condition');
    return {
      name,
      category: String(input.category ?? existing?.category ?? 'Home System').trim().slice(0, 80) || 'Home System',
      condition,
      installEra: String(input.installEra ?? existing?.install_era ?? 'Updated').trim().slice(0, 80),
      modelOrSpec: String(input.modelOrSpec ?? existing?.model_or_spec ?? '').trim().slice(0, 200),
      filterOrSupplyNote: String(input.filterOrSupplyNote ?? existing?.filter_or_supply_note ?? '').trim().slice(0, 400),
      safetyOrWatchNote: String(input.safetyOrWatchNote ?? existing?.safety_or_watch_note ?? '').trim().slice(0, 800),
      iconKey: String(input.iconKey ?? existing?.icon_key ?? 'appliance').trim().slice(0, 32) || 'appliance',
      houseFloor: normalizeFloor(input.houseFloor ?? existing?.house_floor, 'WHOLE_HOME')
    };
  }

  adminCreateSystem(input, actor = 'admin') {
    const clean = this._validateSystemInput(input);
    const syncId = crypto.randomUUID();
    const now = Date.now();
    const rev = this.nextRevision();

    this.db
      .prepare(
        `INSERT INTO home_systems
          (sync_id, name, category, condition, install_era, model_or_spec,
           filter_or_supply_note, safety_or_watch_note, icon_key, house_floor, updated_at_ms, deleted_at_ms, server_revision)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NULL, ?)`
      )
      .run(
        syncId,
        clean.name,
        clean.category,
        clean.condition,
        clean.installEra,
        clean.modelOrSpec,
        clean.filterOrSupplyNote,
        clean.safetyOrWatchNote,
        clean.iconKey,
        clean.houseFloor,
        now,
        rev
      );

    this.logAudit('system_created', actor, null, `Added home system "${clean.name}"`);
    return this._mapSystemRow(this.db.prepare('SELECT * FROM home_systems WHERE sync_id = ?').get(syncId));
  }

  adminUpdateSystem(syncId, input, actor = 'admin') {
    const existing = this.db
      .prepare('SELECT * FROM home_systems WHERE sync_id = ? AND deleted_at_ms IS NULL')
      .get(syncId);
    if (!existing) return null;
    const clean = this._validateSystemInput(input, existing);
    const now = Math.max(Date.now(), existing.updated_at_ms + 1);
    const rev = this.nextRevision();

    this.db
      .prepare(
        `UPDATE home_systems
         SET name = ?, category = ?, condition = ?, install_era = ?, model_or_spec = ?,
             filter_or_supply_note = ?, safety_or_watch_note = ?, icon_key = ?, house_floor = ?,
             updated_at_ms = ?, server_revision = ?
         WHERE sync_id = ?`
      )
      .run(
        clean.name,
        clean.category,
        clean.condition,
        clean.installEra,
        clean.modelOrSpec,
        clean.filterOrSupplyNote,
        clean.safetyOrWatchNote,
        clean.iconKey,
        clean.houseFloor,
        now,
        rev,
        syncId
      );

    this.logAudit('system_updated', actor, null, `Updated home system "${clean.name}"`);
    return this._mapSystemRow(this.db.prepare('SELECT * FROM home_systems WHERE sync_id = ?').get(syncId));
  }

  adminDeleteSystem(syncId, actor = 'admin') {
    const existing = this.db
      .prepare('SELECT * FROM home_systems WHERE sync_id = ? AND deleted_at_ms IS NULL')
      .get(syncId);
    if (!existing) return false;
    const now = Math.max(Date.now(), existing.updated_at_ms + 1);
    const rev = this.nextRevision();
    this.db
      .prepare('UPDATE home_systems SET deleted_at_ms = ?, updated_at_ms = ?, server_revision = ? WHERE sync_id = ?')
      .run(now, now, rev, syncId);
    this.logAudit('system_deleted', actor, null, `Removed home system "${existing.name}"`);
    return true;
  }

  adminCreateToddlerChore(input, actor = 'admin') {
    const title = String(input.title || '').trim().slice(0, 120);
    if (!title) throw new Error('Helper chore title is required');
    const encouragement = String(input.encouragement || 'Great job, little helper!').trim().slice(0, 120);
    const iconKey = String(input.iconKey || 'toys').trim().slice(0, 32) || 'toys';
    const syncId = crypto.randomUUID();
    const now = Date.now();
    const rev = this.nextRevision();

    this.db
      .prepare(
        `INSERT INTO toddler_chores
          (sync_id, title, encouragement, icon_key, stars_earned_this_week, completed_today,
           updated_at_ms, deleted_at_ms, server_revision)
         VALUES (?, ?, ?, ?, 0, 0, ?, NULL, ?)`
      )
      .run(syncId, title, encouragement, iconKey, now, rev);

    this.logAudit('helper_chore_created', actor, null, `Added young child helper chore "${title}"`);
    return this._mapToddlerRow(this.db.prepare('SELECT * FROM toddler_chores WHERE sync_id = ?').get(syncId));
  }

  adminUpdateToddlerChore(syncId, input, actor = 'admin') {
    const existing = this.db
      .prepare('SELECT * FROM toddler_chores WHERE sync_id = ? AND deleted_at_ms IS NULL')
      .get(syncId);
    if (!existing) return null;
    const title = String(input.title ?? existing.title).trim().slice(0, 120);
    if (!title) throw new Error('Helper chore title is required');
    const encouragement = String(input.encouragement ?? existing.encouragement).trim().slice(0, 120);
    const iconKey = String(input.iconKey ?? existing.icon_key).trim().slice(0, 32) || 'toys';
    const now = Math.max(Date.now(), existing.updated_at_ms + 1);
    const rev = this.nextRevision();

    this.db
      .prepare(
        `UPDATE toddler_chores
         SET title = ?, encouragement = ?, icon_key = ?, updated_at_ms = ?, server_revision = ?
         WHERE sync_id = ?`
      )
      .run(title, encouragement, iconKey, now, rev, syncId);

    this.logAudit('helper_chore_updated', actor, null, `Updated helper chore "${title}"`);
    return this._mapToddlerRow(this.db.prepare('SELECT * FROM toddler_chores WHERE sync_id = ?').get(syncId));
  }

  adminDeleteToddlerChore(syncId, actor = 'admin') {
    const existing = this.db
      .prepare('SELECT * FROM toddler_chores WHERE sync_id = ? AND deleted_at_ms IS NULL')
      .get(syncId);
    if (!existing) return false;
    const now = Math.max(Date.now(), existing.updated_at_ms + 1);
    const rev = this.nextRevision();
    this.db
      .prepare('UPDATE toddler_chores SET deleted_at_ms = ?, updated_at_ms = ?, server_revision = ? WHERE sync_id = ?')
      .run(now, now, rev, syncId);
    this.logAudit('helper_chore_deleted', actor, null, `Removed helper chore "${existing.title}"`);
    return true;
  }

  _validateSupplyInput(input, existing = null) {
    const name = String(input.name ?? existing?.name ?? '').trim().slice(0, 140);
    if (!name) throw new Error('Supply name is required');
    const systemSyncIdRaw = input.systemSyncId !== undefined ? input.systemSyncId : existing?.system_sync_id ?? null;
    const systemSyncId = systemSyncIdRaw ? String(systemSyncIdRaw).trim().slice(0, 64) : null;
    const needsRestock = input.needsRestock !== undefined
      ? (input.needsRestock ? 1 : 0)
      : (existing?.needs_restock ?? 0);
    const markedLowBy = needsRestock
      ? (normalizeOptionalRole(input.markedLowBy !== undefined ? input.markedLowBy : existing?.marked_low_by))
      : null;

    return {
      name,
      category: normalizeSupplyCategory(input.category ?? existing?.category, 'HOME_SYSTEM'),
      specOrSize: String(input.specOrSize ?? existing?.spec_or_size ?? '').trim().slice(0, 180),
      quantityNote: String(input.quantityNote ?? existing?.quantity_note ?? '').trim().slice(0, 120),
      systemSyncId,
      needsRestock,
      markedLowBy
    };
  }

  adminCreateSupplyItem(input, actor = 'admin') {
    const clean = this._validateSupplyInput(input);
    const syncId = crypto.randomUUID();
    const now = Date.now();
    const rev = this.nextRevision();

    this.db
      .prepare(
        `INSERT INTO supply_items
          (sync_id, name, category, spec_or_size, quantity_note, system_sync_id,
           needs_restock, marked_low_by, updated_at_ms, deleted_at_ms, server_revision)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NULL, ?)`
      )
      .run(
        syncId,
        clean.name,
        clean.category,
        clean.specOrSize,
        clean.quantityNote,
        clean.systemSyncId,
        clean.needsRestock,
        clean.markedLowBy,
        now,
        rev
      );

    this.logAudit('supply_created', actor, null, `Added supply "${clean.name}"${clean.needsRestock ? ' (Low)' : ''}`);
    return this._mapSupplyRow(this.db.prepare('SELECT * FROM supply_items WHERE sync_id = ?').get(syncId));
  }

  adminUpdateSupplyItem(syncId, input, actor = 'admin') {
    const existing = this.db
      .prepare('SELECT * FROM supply_items WHERE sync_id = ? AND deleted_at_ms IS NULL')
      .get(syncId);
    if (!existing) return null;
    const clean = this._validateSupplyInput(input, existing);
    const now = Math.max(Date.now(), existing.updated_at_ms + 1);
    const rev = this.nextRevision();

    this.db
      .prepare(
        `UPDATE supply_items
         SET name = ?, category = ?, spec_or_size = ?, quantity_note = ?, system_sync_id = ?,
             needs_restock = ?, marked_low_by = ?, updated_at_ms = ?, server_revision = ?
         WHERE sync_id = ?`
      )
      .run(
        clean.name,
        clean.category,
        clean.specOrSize,
        clean.quantityNote,
        clean.systemSyncId,
        clean.needsRestock,
        clean.markedLowBy,
        now,
        rev,
        syncId
      );

    this.logAudit('supply_updated', actor, null, `Updated supply "${clean.name}"${clean.needsRestock ? ' (Low)' : ' (Stocked)'}`);
    return this._mapSupplyRow(this.db.prepare('SELECT * FROM supply_items WHERE sync_id = ?').get(syncId));
  }

  adminDeleteSupplyItem(syncId, actor = 'admin') {
    const existing = this.db
      .prepare('SELECT * FROM supply_items WHERE sync_id = ? AND deleted_at_ms IS NULL')
      .get(syncId);
    if (!existing) return false;
    const now = Math.max(Date.now(), existing.updated_at_ms + 1);
    const rev = this.nextRevision();
    this.db
      .prepare('UPDATE supply_items SET deleted_at_ms = ?, updated_at_ms = ?, server_revision = ? WHERE sync_id = ?')
      .run(now, now, rev, syncId);
    this.logAudit('supply_deleted', actor, null, `Removed supply "${existing.name}"`);
    return true;
  }

  // ==================== MASTER CATALOG SEEDING, DEDUPLICATION & RESET ====================

  _insertMasterCatalogRows(catalog, now, rev) {
    const insertSys = this.db.prepare(`
      INSERT INTO home_systems
        (sync_id, name, category, condition, install_era, model_or_spec,
         filter_or_supply_note, safety_or_watch_note, icon_key, house_floor,
         updated_at_ms, deleted_at_ms, server_revision)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NULL, ?)
    `);
    for (const s of catalog.systems) {
      insertSys.run(
        s.syncId,
        s.name,
        s.category,
        s.condition,
        s.installEra,
        s.modelOrSpec,
        s.filterOrSupplyNote,
        s.safetyOrWatchNote,
        s.iconKey,
        normalizeFloor(s.houseFloor),
        now,
        rev
      );
    }

    const insertLog = this.db.prepare(`
      INSERT INTO service_logs
        (sync_id, system_sync_id, performed_epoch_day, performed_by, summary, cost_cents,
         notes, vendor_name, receipt_photo_base64, updated_at_ms, deleted_at_ms, server_revision)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NULL, ?)
    `);
    for (const l of catalog.serviceLogs) {
      insertLog.run(
        l.syncId,
        l.systemSyncId,
        l.performedEpochDay,
        l.performedBy,
        l.summary,
        l.costCents || 0,
        l.notes || '',
        l.vendorName || 'DIY',
        l.receiptPhotoBase64 || '',
        now,
        rev
      );
    }

    const insertTask = this.db.prepare(`
      INSERT INTO household_tasks
        (sync_id, title, description, category, season, system_sync_id, assignee,
         effort_points, cadence_days, next_due_epoch_day, last_completed_epoch_day,
         aurora_tip, is_seasonal_done_this_cycle, is_quiet_after_bedtime, alternates_partners,
         is_temporary, house_floor, is_survival_essential, micro_steps,
         handoff_from, handoff_to, handoff_note, handoff_at_ms,
         updated_at_ms, deleted_at_ms, server_revision)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NULL, ?, 0, ?, ?, 0, ?, ?, ?, NULL, NULL, '', NULL, ?, NULL, ?)
    `);
    for (const t of catalog.tasks) {
      insertTask.run(
        t.syncId,
        t.title,
        t.description || '',
        t.category,
        t.season || null,
        t.systemSyncId || null,
        t.assignee || 'UNASSIGNED',
        t.effortPoints || 1,
        t.cadenceDays || 7,
        t.nextDueEpochDay,
        t.auroraTip || '',
        t.isQuietAfterBedtime ? 1 : 0,
        t.alternatesPartners ? 1 : 0,
        normalizeFloor(t.houseFloor),
        t.isSurvivalEssential ? 1 : 0,
        normalizeMicroSteps(t.microSteps || ''),
        now,
        rev
      );
    }

    const insertToddler = this.db.prepare(`
      INSERT INTO toddler_chores
        (sync_id, title, encouragement, icon_key, stars_earned_this_week, completed_today,
         updated_at_ms, deleted_at_ms, server_revision)
      VALUES (?, ?, ?, ?, ?, ?, ?, NULL, ?)
    `);
    for (const c of catalog.toddlerChores) {
      insertToddler.run(
        c.syncId,
        c.title,
        c.encouragement,
        c.iconKey || 'toys',
        c.starsEarnedThisWeek || 0,
        c.completedToday ? 1 : 0,
        now,
        rev
      );
    }

    const insertSupply = this.db.prepare(`
      INSERT INTO supply_items
        (sync_id, name, category, spec_or_size, quantity_note, system_sync_id,
         needs_restock, marked_low_by, updated_at_ms, deleted_at_ms, server_revision)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NULL, ?)
    `);
    for (const item of catalog.supplyItems) {
      insertSupply.run(
        item.syncId,
        item.name,
        normalizeSupplyCategory(item.category),
        item.specOrSize || '',
        item.quantityNote || '',
        item.systemSyncId || null,
        item.needsRestock ? 1 : 0,
        normalizeOptionalRole(item.markedLowBy),
        now,
        rev
      );
    }
  }

  /**
   * Automatically seeds the deterministic master catalog on a fresh server boot
   * when no home systems or tasks exist yet. Never overwrites existing live data.
   */
  seedMasterCatalogIfEmpty(actor = 'server-bootstrap') {
    if (this.getMeta('catalog_seeded_v1') === 'true') {
      return { seeded: false, reason: 'already_seeded' };
    }
    const existingSystems = this.db.prepare('SELECT COUNT(*) AS cnt FROM home_systems').get().cnt;
    const existingTasks = this.db.prepare('SELECT COUNT(*) AS cnt FROM household_tasks').get().cnt;
    if (existingSystems > 0 || existingTasks > 0) {
      this.setMeta('catalog_seeded_v1', 'true');
      return { seeded: false, reason: 'existing_data' };
    }

    const catalog = buildMasterCatalog();
    const now = Date.now();
    this.db.exec('BEGIN IMMEDIATE;');
    try {
      const rev = this.nextRevision();
      this._insertMasterCatalogRows(catalog, now, rev);
      this.setMeta('catalog_seeded_v1', 'true');
      this.logAudit(
        'catalog_seeded',
        actor,
        null,
        `Seeded master household catalog (${catalog.systems.length} systems, ${catalog.tasks.length} tasks, ${catalog.supplyItems.length} supplies, ${catalog.toddlerChores.length} helper chores)`
      );
      this.db.exec('COMMIT;');
      return {
        seeded: true,
        counts: {
          systems: catalog.systems.length,
          tasks: catalog.tasks.length,
          supplyItems: catalog.supplyItems.length,
          toddlerChores: catalog.toddlerChores.length,
          serviceLogs: catalog.serviceLogs.length
        },
        serverRevision: this.getServerRevision(),
        catalogEpoch: this.getCatalogEpoch()
      };
    } catch (err) {
      this.db.exec('ROLLBACK;');
      throw err;
    }
  }

  /**
   * Non-destructively deduplicates active Home Systems, Tasks, Supplies, Helper Chores,
   * and identical Service Logs while remapping foreign references onto surviving canonical rows.
   * Soft-deletes duplicates at a bumped server_revision so connected phones drop them automatically.
   */
  deduplicateCatalog(actor = 'admin') {
    const norm = (s) => String(s || '').trim().toLowerCase().replace(/\s+/g, ' ');
    const now = Date.now();
    const removed = {
      systems: 0,
      tasks: 0,
      supplyItems: 0,
      toddlerChores: 0,
      serviceLogs: 0,
      total: 0
    };

    this.db.exec('BEGIN IMMEDIATE;');
    try {
      let currentRev = this.getServerRevision();
      let revBumped = false;
      const bumpRev = () => {
        if (!revBumped) {
          currentRev += 1;
          this.setMeta('server_revision', String(currentRev));
          revBumped = true;
        }
        return currentRev;
      };

      // 1. Deduplicate Home Systems by normalized name
      const activeSystems = this.db.prepare('SELECT * FROM home_systems WHERE deleted_at_ms IS NULL').all();
      const systemGroups = new Map();
      for (const sys of activeSystems) {
        const key = norm(sys.name);
        if (!key) continue;
        if (!systemGroups.has(key)) systemGroups.set(key, []);
        systemGroups.get(key).push(sys);
      }

      const logCountsBySys = new Map();
      for (const r of this.db
        .prepare('SELECT system_sync_id, COUNT(*) AS cnt FROM service_logs WHERE deleted_at_ms IS NULL GROUP BY system_sync_id')
        .all()) {
        logCountsBySys.set(r.system_sync_id, r.cnt);
      }

      const systemRemap = new Map();
      const softDeleteSysStmt = this.db.prepare(
        'UPDATE home_systems SET deleted_at_ms = ?, updated_at_ms = ?, server_revision = ? WHERE sync_id = ?'
      );

      for (const group of systemGroups.values()) {
        if (group.length < 2) continue;
        group.sort((a, b) => {
          const aSeed = a.sync_id.startsWith('seed-') ? 1 : 0;
          const bSeed = b.sync_id.startsWith('seed-') ? 1 : 0;
          if (bSeed !== aSeed) return bSeed - aSeed;
          const aLogs = logCountsBySys.get(a.sync_id) || 0;
          const bLogs = logCountsBySys.get(b.sync_id) || 0;
          if (bLogs !== aLogs) return bLogs - aLogs;
          return (b.updated_at_ms || 0) - (a.updated_at_ms || 0);
        });
        const survivor = group[0];
        for (let i = 1; i < group.length; i += 1) {
          const dup = group[i];
          systemRemap.set(dup.sync_id, survivor.sync_id);
          const delTs = Math.max(now, (dup.updated_at_ms || 0) + 1);
          softDeleteSysStmt.run(delTs, delTs, bumpRev(), dup.sync_id);
          removed.systems += 1;
        }
      }

      // 2. Remap system_sync_id references on tasks, service_logs, and supply_items
      if (systemRemap.size > 0) {
        const remapTaskSys = this.db.prepare(
          'UPDATE household_tasks SET system_sync_id = ?, updated_at_ms = MAX(updated_at_ms + 1, ?), server_revision = ? WHERE system_sync_id = ? AND deleted_at_ms IS NULL'
        );
        const remapLogSys = this.db.prepare(
          'UPDATE service_logs SET system_sync_id = ?, updated_at_ms = MAX(updated_at_ms + 1, ?), server_revision = ? WHERE system_sync_id = ? AND deleted_at_ms IS NULL'
        );
        const remapSupplySys = this.db.prepare(
          'UPDATE supply_items SET system_sync_id = ?, updated_at_ms = MAX(updated_at_ms + 1, ?), server_revision = ? WHERE system_sync_id = ? AND deleted_at_ms IS NULL'
        );
        for (const [oldSysId, newSysId] of systemRemap.entries()) {
          const rev = bumpRev();
          remapTaskSys.run(newSysId, now, rev, oldSysId);
          remapLogSys.run(newSysId, now, rev, oldSysId);
          remapSupplySys.run(newSysId, now, rev, oldSysId);
        }
      }

      // 3. Deduplicate Household Tasks by normalized title
      const activeTasks = this.db.prepare('SELECT * FROM household_tasks WHERE deleted_at_ms IS NULL').all();
      const taskGroups = new Map();
      for (const task of activeTasks) {
        const key = norm(task.title);
        if (!key) continue;
        if (!taskGroups.has(key)) taskGroups.set(key, []);
        taskGroups.get(key).push(task);
      }

      const taskRemap = new Map();
      const softDeleteTaskStmt = this.db.prepare(
        'UPDATE household_tasks SET deleted_at_ms = ?, updated_at_ms = ?, server_revision = ? WHERE sync_id = ?'
      );

      for (const group of taskGroups.values()) {
        if (group.length < 2) continue;
        group.sort((a, b) => {
          const aDone = a.last_completed_epoch_day != null ? 1 : 0;
          const bDone = b.last_completed_epoch_day != null ? 1 : 0;
          if (bDone !== aDone) return bDone - aDone;
          const aHandoff = a.handoff_to ? 1 : 0;
          const bHandoff = b.handoff_to ? 1 : 0;
          if (bHandoff !== aHandoff) return bHandoff - aHandoff;
          const aSeed = a.sync_id.startsWith('seed-') ? 1 : 0;
          const bSeed = b.sync_id.startsWith('seed-') ? 1 : 0;
          if (bSeed !== aSeed) return bSeed - aSeed;
          return (b.updated_at_ms || 0) - (a.updated_at_ms || 0);
        });
        const survivor = group[0];
        for (let i = 1; i < group.length; i += 1) {
          const dup = group[i];
          taskRemap.set(dup.sync_id, survivor.sync_id);
          const delTs = Math.max(now, (dup.updated_at_ms || 0) + 1);
          softDeleteTaskStmt.run(delTs, delTs, bumpRev(), dup.sync_id);
          removed.tasks += 1;
        }
      }

      // Remap completion events referencing deduplicated tasks so history stays linked
      if (taskRemap.size > 0) {
        const remapEventTask = this.db.prepare(
          'UPDATE task_completion_events SET task_sync_id = ?, updated_at_ms = MAX(updated_at_ms + 1, ?), server_revision = ? WHERE task_sync_id = ? AND deleted_at_ms IS NULL'
        );
        for (const [oldTaskId, newTaskId] of taskRemap.entries()) {
          remapEventTask.run(newTaskId, now, bumpRev(), oldTaskId);
        }
      }

      // 4. Deduplicate Supply Items by normalized name (preserving any active needs_restock flag)
      const activeSupplies = this.db.prepare('SELECT * FROM supply_items WHERE deleted_at_ms IS NULL').all();
      const supplyGroups = new Map();
      for (const item of activeSupplies) {
        const key = norm(item.name);
        if (!key) continue;
        if (!supplyGroups.has(key)) supplyGroups.set(key, []);
        supplyGroups.get(key).push(item);
      }

      const updateSupplySurvivorStmt = this.db.prepare(
        'UPDATE supply_items SET needs_restock = ?, marked_low_by = ?, updated_at_ms = ?, server_revision = ? WHERE sync_id = ?'
      );
      const softDeleteSupplyStmt = this.db.prepare(
        'UPDATE supply_items SET deleted_at_ms = ?, updated_at_ms = ?, server_revision = ? WHERE sync_id = ?'
      );

      for (const group of supplyGroups.values()) {
        if (group.length < 2) continue;
        group.sort((a, b) => {
          const aSeed = a.sync_id.startsWith('seed-') ? 1 : 0;
          const bSeed = b.sync_id.startsWith('seed-') ? 1 : 0;
          if (bSeed !== aSeed) return bSeed - aSeed;
          return (b.updated_at_ms || 0) - (a.updated_at_ms || 0);
        });
        const survivor = group[0];
        const lowSource = group.find((g) => Boolean(g.needs_restock));
        if (lowSource && !survivor.needs_restock) {
          const updTs = Math.max(now, (survivor.updated_at_ms || 0) + 1);
          updateSupplySurvivorStmt.run(1, lowSource.marked_low_by || null, updTs, bumpRev(), survivor.sync_id);
        }
        for (let i = 1; i < group.length; i += 1) {
          const dup = group[i];
          const delTs = Math.max(now, (dup.updated_at_ms || 0) + 1);
          softDeleteSupplyStmt.run(delTs, delTs, bumpRev(), dup.sync_id);
          removed.supplyItems += 1;
        }
      }

      // 5. Deduplicate Toddler Helper Chores by normalized title (preserving max stars & completedToday)
      const activeToddler = this.db.prepare('SELECT * FROM toddler_chores WHERE deleted_at_ms IS NULL').all();
      const toddlerGroups = new Map();
      for (const c of activeToddler) {
        const key = norm(c.title);
        if (!key) continue;
        if (!toddlerGroups.has(key)) toddlerGroups.set(key, []);
        toddlerGroups.get(key).push(c);
      }

      const updateToddlerSurvivorStmt = this.db.prepare(
        'UPDATE toddler_chores SET stars_earned_this_week = ?, completed_today = ?, updated_at_ms = ?, server_revision = ? WHERE sync_id = ?'
      );
      const softDeleteToddlerStmt = this.db.prepare(
        'UPDATE toddler_chores SET deleted_at_ms = ?, updated_at_ms = ?, server_revision = ? WHERE sync_id = ?'
      );

      for (const group of toddlerGroups.values()) {
        if (group.length < 2) continue;
        group.sort((a, b) => {
          const aSeed = a.sync_id.startsWith('seed-') ? 1 : 0;
          const bSeed = b.sync_id.startsWith('seed-') ? 1 : 0;
          if (bSeed !== aSeed) return bSeed - aSeed;
          return (b.updated_at_ms || 0) - (a.updated_at_ms || 0);
        });
        const survivor = group[0];
        const maxStars = Math.max(...group.map((g) => g.stars_earned_this_week || 0));
        const anyToday = group.some((g) => Boolean(g.completed_today)) ? 1 : 0;
        if (maxStars !== survivor.stars_earned_this_week || anyToday !== survivor.completed_today) {
          const updTs = Math.max(now, (survivor.updated_at_ms || 0) + 1);
          updateToddlerSurvivorStmt.run(maxStars, anyToday, updTs, bumpRev(), survivor.sync_id);
        }
        for (let i = 1; i < group.length; i += 1) {
          const dup = group[i];
          const delTs = Math.max(now, (dup.updated_at_ms || 0) + 1);
          softDeleteToddlerStmt.run(delTs, delTs, bumpRev(), dup.sync_id);
          removed.toddlerChores += 1;
        }
      }

      // 6. Deduplicate identical Service Logs (same system + summary + cost; keeps receipt-bearing/newest row)
      const activeLogs = this.db.prepare('SELECT * FROM service_logs WHERE deleted_at_ms IS NULL').all();
      const logGroups = new Map();
      for (const l of activeLogs) {
        const key = `${l.system_sync_id}|${norm(l.summary)}|${l.cost_cents}|${norm(l.notes)}`;
        if (!logGroups.has(key)) logGroups.set(key, []);
        logGroups.get(key).push(l);
      }

      const softDeleteLogStmt = this.db.prepare(
        'UPDATE service_logs SET deleted_at_ms = ?, updated_at_ms = ?, server_revision = ? WHERE sync_id = ?'
      );

      for (const group of logGroups.values()) {
        if (group.length < 2) continue;
        group.sort((a, b) => {
          const aPhoto = a.receipt_photo_base64 ? 1 : 0;
          const bPhoto = b.receipt_photo_base64 ? 1 : 0;
          if (bPhoto !== aPhoto) return bPhoto - aPhoto;
          const aSeed = a.sync_id.startsWith('seed-') ? 1 : 0;
          const bSeed = b.sync_id.startsWith('seed-') ? 1 : 0;
          if (bSeed !== aSeed) return bSeed - aSeed;
          return (b.updated_at_ms || 0) - (a.updated_at_ms || 0);
        });
        for (let i = 1; i < group.length; i += 1) {
          const dup = group[i];
          const delTs = Math.max(now, (dup.updated_at_ms || 0) + 1);
          softDeleteLogStmt.run(delTs, delTs, bumpRev(), dup.sync_id);
          removed.serviceLogs += 1;
        }
      }

      removed.total =
        removed.systems +
        removed.tasks +
        removed.supplyItems +
        removed.toddlerChores +
        removed.serviceLogs;

      this.logAudit(
        'catalog_deduplicated',
        actor,
        null,
        removed.total > 0
          ? `Deduplicated catalog: removed ${removed.tasks} task(s), ${removed.systems} system(s), ${removed.supplyItems} supply(s), ${removed.toddlerChores} helper chore(s), ${removed.serviceLogs} log(s)`
          : 'Ran deduplication check: zero duplicates found'
      );

      this.db.exec('COMMIT;');
      return {
        removed,
        serverRevision: this.getServerRevision(),
        catalogEpoch: this.getCatalogEpoch()
      };
    } catch (err) {
      this.db.exec('ROLLBACK;');
      throw err;
    }
  }

  /**
   * Resets all catalog tables back to the clean deterministic master catalog while
   * strictly preserving Family Users, Secret Keys, Admin Password, and Household Settings.
   * Increments catalog_epoch so all connected phones automatically replace local data cleanly.
   */
  resetCatalogToMaster(actor = 'admin') {
    const catalog = buildMasterCatalog();
    const now = Date.now();

    this.db.exec('BEGIN IMMEDIATE;');
    try {
      this.db.exec(`
        DELETE FROM task_completion_events;
        DELETE FROM task_revisions;
        DELETE FROM service_logs;
        DELETE FROM supply_items;
        DELETE FROM toddler_chores;
        DELETE FROM household_tasks;
        DELETE FROM home_systems;
      `);

      const rev = this.nextRevision();
      const epoch = this.bumpCatalogEpoch();
      this._insertMasterCatalogRows(catalog, now, rev);
      this.setMeta('catalog_seeded_v1', 'true');

      this.logAudit(
        'catalog_reset',
        actor,
        null,
        `Full catalog reset to clean master list (epoch ${epoch}: ${catalog.systems.length} systems, ${catalog.tasks.length} tasks, ${catalog.supplyItems.length} supplies). Users & keys preserved.`
      );

      this.db.exec('COMMIT;');
      return {
        seeded: {
          systems: catalog.systems.length,
          tasks: catalog.tasks.length,
          supplyItems: catalog.supplyItems.length,
          toddlerChores: catalog.toddlerChores.length,
          serviceLogs: catalog.serviceLogs.length
        },
        serverRevision: this.getServerRevision(),
        catalogEpoch: epoch
      };
    } catch (err) {
      this.db.exec('ROLLBACK;');
      throw err;
    }
  }
}
