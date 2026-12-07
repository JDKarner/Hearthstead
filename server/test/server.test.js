import test from 'node:test';
import assert from 'node:assert/strict';
import { spawn } from 'node:child_process';
import fs from 'node:fs';
import net from 'node:net';
import os from 'node:os';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { HearthsteadStore } from '../src/db.js';
import { createSyncServer } from '../src/syncServer.js';
import { createAdminServer } from '../src/adminServer.js';
import { IpRateLimiter } from '../src/rateLimit.js';
import { evaluateNodeSecurityReleases, runCveSecurityScan } from '../src/cveMonitor.js';

async function startServer(server) {
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  const addr = server.address();
  return `http://127.0.0.1:${addr.port}`;
}

async function stopServer(server) {
  await new Promise((resolve) => server.close(resolve));
}

test('dual-port isolation, admin setup, key rotation, lockout, maintenance 503, and two-device delta sync', async () => {
  const store = new HearthsteadStore(':memory:');
  const syncLimiter = new IpRateLimiter({ maxRequests: 100, maxAuthFailures: 3, lockoutMs: 60_000 });
  const syncServer = createSyncServer({ store, trustProxy: false, rateLimiter: syncLimiter });

  const mockCveScan = async () => ({
    checkedAtMs: Date.now(),
    nodeVersion: 'v26.0.0',
    componentsCount: 3,
    npmDependenciesCount: 0,
    recommendedAction: 'SHUTDOWN_AND_UPDATE',
    summary: 'Mock high severity release',
    findings: [{ id: 'NODEJS-SECURITY-v26.2.0', component: 'Node.js Runtime', installedVersion: 'v26.0.0', fixedVersion: 'v26.2.0', severity: 'HIGH', summary: 'Update' }],
    errors: []
  });

  const adminServer = createAdminServer({
    store,
    adminPasswordEnv: '',
    runCveScanFn: mockCveScan
  });

  const syncUrl = await startServer(syncServer);
  const adminUrl = await startServer(adminServer);

  try {
    // 1. Dual-port isolation: admin routes MUST return 404 on sync port
    const adminOnSync = await fetch(`${syncUrl}/admin/api/dashboard`);
    assert.equal(adminOnSync.status, 404);

    const rootOnSync = await fetch(`${syncUrl}/`);
    assert.equal(rootOnSync.status, 404);

    // 2. Health endpoint works without auth on sync port
    const health = await fetch(`${syncUrl}/api/v1/health`).then((r) => r.json());
    assert.equal(health.status, 'ok');

    // 3. First-run admin password setup + login on Admin port
    const statusBefore = await fetch(`${adminUrl}/admin/api/status`).then((r) => r.json());
    assert.equal(statusBefore.configured, false);

    const setupRes = await fetch(`${adminUrl}/admin/api/setup`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ password: 'CraftsmanStrongPass2026!' })
    });
    assert.equal(setupRes.status, 201);
    const { token: adminToken } = await setupRes.json();
    assert.ok(adminToken.length >= 32);

    // Second setup attempt must be rejected with 409
    const duplicateSetup = await fetch(`${adminUrl}/admin/api/setup`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ password: 'AnotherPassword123!' })
    });
    assert.equal(duplicateSetup.status, 409);

    // Wrong password rejected with 401
    const badLogin = await fetch(`${adminUrl}/admin/api/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ password: 'wrong-password' })
    });
    assert.equal(badLogin.status, 401);

    // 4. Create Partner 1, Partner 2, and Child users with one-time secret keys
    const p1Created = await fetch(`${adminUrl}/admin/api/users`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${adminToken}` },
      body: JSON.stringify({ username: 'Joshua', role: 'PARTNER_1' })
    }).then((r) => r.json());

    const p2Created = await fetch(`${adminUrl}/admin/api/users`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${adminToken}` },
      body: JSON.stringify({ username: 'Cady', role: 'PARTNER_2' })
    }).then((r) => r.json());

    const childCreated = await fetch(`${adminUrl}/admin/api/users`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${adminToken}` },
      body: JSON.stringify({ username: 'Kiddo', role: 'CHILD' })
    }).then((r) => r.json());

    assert.ok(p1Created.secretKey.startsWith('hs_'));
    assert.equal(childCreated.user.role, 'CHILD');

    // 5. Partner 1 verifies identity on sync port
    const whoamiRes = await fetch(`${syncUrl}/api/v1/auth/whoami`, {
      headers: { Authorization: `Bearer ${p1Created.secretKey}` }
    });
    assert.equal(whoamiRes.status, 200);
    const whoami = await whoamiRes.json();
    assert.equal(whoami.authenticatedUser.username, 'Joshua');
    assert.equal(whoami.authenticatedUser.role, 'PARTNER_1');
    assert.equal(whoami.household.partner2Name, 'Cady');

    // 6. Two-device delta sync: Partner 1 completes alternating chore -> Partner 2 pulls update
    const now = Date.now();
    const p1Sync = await fetch(`${syncUrl}/api/v1/sync`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${p1Created.secretKey}`
      },
      body: JSON.stringify({
        lastSyncedRevision: 0,
        push: {
          tasks: [
            {
              syncId: 'task-floors-1',
              title: 'Vacuum & Mop Main + Lower Floors',
              description: 'Alternating weekly',
              category: 'WEEKLY_CHORE',
              season: null,
              systemSyncId: null,
              assignee: 'PARTNER_2',
              effortPoints: 3,
              cadenceDays: 7,
              nextDueEpochDay: 20500,
              lastCompletedEpochDay: 20493,
              auroraTip: '',
              isSeasonalDoneThisCycle: false,
              isQuietAfterBedtime: false,
              alternatesPartners: true,
              updatedAtMs: now,
              deletedAtMs: null
            }
          ],
          completionEvents: [
            {
              syncId: 'evt-1',
              taskSyncId: 'task-floors-1',
              taskTitle: 'Vacuum & Mop Main + Lower Floors',
              completedBy: 'PARTNER_1',
              effortPoints: 3,
              completedEpochDay: 20493,
              previousDueEpochDay: 20493,
              previousLastCompletedEpochDay: null,
              previousSeasonalDone: false,
              previousAssignee: 'PARTNER_1',
              linkedServiceLogSyncId: null,
              updatedAtMs: now,
              deletedAtMs: null
            }
          ]
        }
      })
    }).then((r) => r.json());

    assert.ok(p1Sync.serverRevision > 1);

    const p2Sync = await fetch(`${syncUrl}/api/v1/sync`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${p2Created.secretKey}`
      },
      body: JSON.stringify({ lastSyncedRevision: 0, push: {} })
    }).then((r) => r.json());

    assert.equal(p2Sync.pull.tasks.length, 1);
    assert.equal(p2Sync.pull.tasks[0].assignee, 'PARTNER_2');
    assert.equal(p2Sync.pull.completionEvents.length, 1);
    assert.equal(p2Sync.pull.completionEvents[0].completedBy, 'PARTNER_1');

    // 7. Key rotation immediately invalidates old key
    const rotated = await fetch(`${adminUrl}/admin/api/users/${p2Created.user.id}/rotate-key`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${adminToken}` },
      body: JSON.stringify({})
    }).then((r) => r.json());

    const oldKeyCheck = await fetch(`${syncUrl}/api/v1/auth/whoami`, {
      headers: { Authorization: `Bearer ${p2Created.secretKey}` }
    });
    assert.equal(oldKeyCheck.status, 401);

    const newKeyCheck = await fetch(`${syncUrl}/api/v1/auth/whoami`, {
      headers: { Authorization: `Bearer ${rotated.secretKey}` }
    });
    assert.equal(newKeyCheck.status, 200);

    // 8. Maintenance Mode returns 503 on sync port while Admin WebUI remains reachable
    await fetch(`${adminUrl}/admin/api/maintenance`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${adminToken}` },
      body: JSON.stringify({ enabled: true })
    });

    const syncDuringMaint = await fetch(`${syncUrl}/api/v1/sync/version`, {
      headers: { Authorization: `Bearer ${p1Created.secretKey}` }
    });
    assert.equal(syncDuringMaint.status, 503);

    const dashDuringMaint = await fetch(`${adminUrl}/admin/api/dashboard`, {
      headers: { Authorization: `Bearer ${adminToken}` }
    }).then((r) => r.json());
    assert.equal(dashDuringMaint.maintenanceMode, true);

    // 9. CVE scan persists alert in Admin dashboard
    const scanRes = await fetch(`${adminUrl}/admin/api/cve/scan`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${adminToken}` },
      body: JSON.stringify({})
    }).then((r) => r.json());
    assert.equal(scanRes.report.recommendedAction, 'SHUTDOWN_AND_UPDATE');

    // 10. Brute-force lockout on sync port after 3 invalid keys
    await fetch(`${syncUrl}/api/v1/auth/whoami`, { headers: { Authorization: 'Bearer hs_invalid_1_xxxxxxxx' } });
    await fetch(`${syncUrl}/api/v1/auth/whoami`, { headers: { Authorization: 'Bearer hs_invalid_2_xxxxxxxx' } });
    const thirdBad = await fetch(`${syncUrl}/api/v1/auth/whoami`, {
      headers: { Authorization: 'Bearer hs_invalid_3_xxxxxxxx' }
    });
    assert.equal(thirdBad.status, 429);
  } finally {
    await stopServer(syncServer);
    await stopServer(adminServer);
    store.close();
  }
});

test('CVE monitor detects newer Node.js security release and recommends shutdown & update', async () => {
  const index = [
    { version: 'v26.4.0', date: '2026-11-18', security: true },
    { version: 'v26.3.1', date: '2026-10-30', security: true },
    { version: 'v26.2.0', date: '2026-10-01', security: false }
  ];

  const evalBehind = evaluateNodeSecurityReleases('v26.2.0', index);
  assert.equal(evalBehind.behindSecurityRelease, true);
  assert.equal(evalBehind.latestSecurityVersion, 'v26.4.0');
  assert.equal(evalBehind.missedSecurityReleaseCount, 2);

  const evalCurrent = evaluateNodeSecurityReleases('v26.4.0', index);
  assert.equal(evalCurrent.behindSecurityRelease, false);

  const report = await runCveSecurityScan({
    nodeVersion: 'v26.2.0',
    fetchFn: async () => index
  });
  assert.equal(report.recommendedAction, 'SHUTDOWN_AND_UPDATE');
  assert.equal(report.findings.length, 1);
  assert.equal(report.findings[0].fixedVersion, 'v26.4.0');
});

test('admin catalog CRUD, phone temp task promotion, and cross-device delta sync', async () => {
  const store = new HearthsteadStore(':memory:');
  const syncServer = createSyncServer({ store, trustProxy: false });
  const adminServer = createAdminServer({
    store,
    adminPasswordEnv: 'CatalogAdminPass2026!',
    runCveScanFn: async () => ({
      checkedAtMs: Date.now(),
      nodeVersion: process.version,
      componentsCount: 2,
      npmDependenciesCount: 0,
      recommendedAction: 'NONE',
      summary: 'OK',
      findings: [],
      errors: []
    })
  });

  const syncUrl = await startServer(syncServer);
  const adminUrl = await startServer(adminServer);

  try {
    // 1. Catalog endpoints MUST NOT exist on public sync port
    const catalogOnSync = await fetch(`${syncUrl}/admin/api/catalog`);
    assert.equal(catalogOnSync.status, 404);

    // 2. Admin login + create Partner 1 & Partner 2
    const loginRes = await fetch(`${adminUrl}/admin/api/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ password: 'CatalogAdminPass2026!' })
    }).then((r) => r.json());
    const adminToken = loginRes.token;
    const authHeaders = {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${adminToken}`
    };

    const p1 = await fetch(`${adminUrl}/admin/api/users`, {
      method: 'POST',
      headers: authHeaders,
      body: JSON.stringify({ username: 'Joshua', role: 'PARTNER_1' })
    }).then((r) => r.json());

    const p2 = await fetch(`${adminUrl}/admin/api/users`, {
      method: 'POST',
      headers: authHeaders,
      body: JSON.stringify({ username: 'Cady', role: 'PARTNER_2' })
    }).then((r) => r.json());

    // 3. Phone 1 pushes a one-off Temporary Task
    const now = Date.now();
    await fetch(`${syncUrl}/api/v1/sync`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${p1.secretKey}` },
      body: JSON.stringify({
        lastSyncedRevision: 0,
        push: {
          tasks: [
            {
              syncId: 'temp-phone-task-1',
              title: 'Check squeaky garage door hinge',
              description: 'Spray silicone lube on rollers',
              category: 'SYSTEM_MAINTENANCE',
              season: null,
              systemSyncId: null,
              assignee: 'PARTNER_1',
              effortPoints: 2,
              cadenceDays: 7,
              nextDueEpochDay: 20500,
              lastCompletedEpochDay: null,
              auroraTip: '',
              isSeasonalDoneThisCycle: false,
              isQuietAfterBedtime: false,
              alternatesPartners: false,
              isTemporary: true,
              houseFloor: 'EXTERIOR_GARAGE',
              isSurvivalEssential: true,
              microSteps: 'Grab silicone spray\nWipe tracks\nTest door bounce',
              updatedAtMs: now,
              deletedAtMs: null
            }
          ]
        }
      })
    });

    // 4. Admin fetches /admin/api/catalog and sees temp task flagged isTemporary = true
    const catalog1 = await fetch(`${adminUrl}/admin/api/catalog`, {
      headers: { Authorization: `Bearer ${adminToken}` }
    }).then((r) => r.json());
    assert.equal(catalog1.tasks.length, 1);
    assert.equal(catalog1.tasks[0].isTemporary, true);
    assert.equal(catalog1.tasks[0].houseFloor, 'EXTERIOR_GARAGE');
    assert.equal(catalog1.tasks[0].isSurvivalEssential, true);
    assert.equal(catalog1.tasks[0].microSteps, 'Grab silicone spray\nWipe tracks\nTest door bounce');

    // 5. Admin creates Home System (Garage Door & Opener), edits it, and promotes temp task linked to it
    const createdSys = await fetch(`${adminUrl}/admin/api/systems`, {
      method: 'POST',
      headers: authHeaders,
      body: JSON.stringify({
        name: 'Garage Door & Opener',
        category: 'Garage & Safety',
        condition: 'REFRESHED',
        installEra: '1980s Garage Door',
        modelOrSpec: 'Sectional door + photo-eye sensors',
        filterOrSupplyNote: 'Silicone roller spray',
        safetyOrWatchNote: 'Test 2x4 auto-reverse',
        iconKey: 'garage',
        houseFloor: 'EXTERIOR_GARAGE'
      })
    }).then((r) => r.json());
    assert.equal(createdSys.system.iconKey, 'garage');
    assert.equal(createdSys.system.houseFloor, 'EXTERIOR_GARAGE');

    const promotedRes = await fetch(`${adminUrl}/admin/api/tasks/temp-phone-task-1/promote`, {
      method: 'POST',
      headers: authHeaders,
      body: JSON.stringify({
        title: 'Test garage door safety sensors & lube rollers',
        cadenceDays: 180,
        systemSyncId: createdSys.system.syncId,
        alternatesPartners: true,
        houseFloor: 'SUB_MAIN',
        isSurvivalEssential: false,
        microSteps: 'Test 2x4 auto-reverse block\nWipe photo-eye lenses\nSpray silicone on rollers'
      })
    }).then((r) => r.json());
    assert.equal(promotedRes.task.isTemporary, false);
    assert.equal(promotedRes.task.cadenceDays, 180);
    assert.equal(promotedRes.task.systemSyncId, createdSys.system.syncId);
    assert.equal(promotedRes.task.houseFloor, 'SUB_MAIN');
    assert.equal(promotedRes.task.isSurvivalEssential, false);
    assert.equal(
      promotedRes.task.microSteps,
      'Test 2x4 auto-reverse block\nWipe photo-eye lenses\nSpray silicone on rollers'
    );

    // 6. Admin creates, updates, and soft-deletes a Young Child Helper chore
    const createdHelper = await fetch(`${adminUrl}/admin/api/toddler-chores`, {
      method: 'POST',
      headers: authHeaders,
      body: JSON.stringify({
        title: 'Put shoes on mat',
        encouragement: 'Tidy boots!',
        iconKey: 'shoes'
      })
    }).then((r) => r.json());

    const updatedHelper = await fetch(`${adminUrl}/admin/api/toddler-chores/${createdHelper.chore.syncId}`, {
      method: 'PUT',
      headers: authHeaders,
      body: JSON.stringify({ title: 'Put shoes neatly on mat' })
    }).then((r) => r.json());
    assert.equal(updatedHelper.chore.title, 'Put shoes neatly on mat');

    const delHelperRes = await fetch(`${adminUrl}/admin/api/toddler-chores/${createdHelper.chore.syncId}`, {
      method: 'DELETE',
      headers: { Authorization: `Bearer ${adminToken}` }
    });
    assert.equal(delHelperRes.status, 200);

    // 7. Phone 2 syncs and receives promoted permanent task, new Garage system, and deleted helper tombstone
    const p2Pull = await fetch(`${syncUrl}/api/v1/sync`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${p2.secretKey}` },
      body: JSON.stringify({ lastSyncedRevision: 0, push: {} })
    }).then((r) => r.json());

    const pulledTask = p2Pull.pull.tasks.find((t) => t.syncId === 'temp-phone-task-1');
    assert.ok(pulledTask);
    assert.equal(pulledTask.isTemporary, false);
    assert.equal(pulledTask.cadenceDays, 180);
    assert.equal(pulledTask.systemSyncId, createdSys.system.syncId);
    assert.equal(pulledTask.houseFloor, 'SUB_MAIN');
    assert.equal(pulledTask.isSurvivalEssential, false);
    assert.equal(
      pulledTask.microSteps,
      'Test 2x4 auto-reverse block\nWipe photo-eye lenses\nSpray silicone on rollers'
    );

    const pulledSys = p2Pull.pull.systems.find((s) => s.syncId === createdSys.system.syncId);
    assert.ok(pulledSys);
    assert.equal(pulledSys.name, 'Garage Door & Opener');
    assert.equal(pulledSys.houseFloor, 'EXTERIOR_GARAGE');

    const pulledHelper = p2Pull.pull.toddlerChores.find((c) => c.syncId === createdHelper.chore.syncId);
    assert.ok(pulledHelper);
    assert.ok(pulledHelper.deletedAtMs > 0);
  } finally {
    await stopServer(syncServer);
    await stopServer(adminServer);
    store.close();
  }
});

test('syncs supply restock items, service log vendor/receipt photos, and task handoffs', async () => {
  const store = new HearthsteadStore(':memory:');
  const syncServer = createSyncServer({ store, trustProxy: false });
  const adminServer = createAdminServer({
    store,
    adminPasswordEnv: 'SuppliesAdminPass2026!',
    runCveScanFn: async () => ({
      checkedAtMs: Date.now(),
      nodeVersion: process.version,
      componentsCount: 2,
      npmDependenciesCount: 0,
      recommendedAction: 'NONE',
      summary: 'OK',
      findings: [],
      errors: []
    })
  });

  const syncUrl = await startServer(syncServer);
  const adminUrl = await startServer(adminServer);

  try {
    const loginRes = await fetch(`${adminUrl}/admin/api/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ password: 'SuppliesAdminPass2026!' })
    }).then((r) => r.json());
    const authHeaders = {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${loginRes.token}`
    };

    const p1 = await fetch(`${adminUrl}/admin/api/users`, {
      method: 'POST',
      headers: authHeaders,
      body: JSON.stringify({ username: 'Joshua', role: 'PARTNER_1' })
    }).then((r) => r.json());
    const p2 = await fetch(`${adminUrl}/admin/api/users`, {
      method: 'POST',
      headers: authHeaders,
      body: JSON.stringify({ username: 'Cady', role: 'PARTNER_2' })
    }).then((r) => r.json());

    // Admin creates a system and a supply item linked to it
    const sysRes = await fetch(`${adminUrl}/admin/api/systems`, {
      method: 'POST',
      headers: authHeaders,
      body: JSON.stringify({
        name: 'Wood Burning Stove',
        category: 'Heating',
        condition: 'REFRESHED',
        installEra: '1980s',
        houseFloor: 'SUB_MAIN'
      })
    }).then((r) => r.json());
    const sysSyncId = sysRes.system.syncId;

    const supplyRes = await fetch(`${adminUrl}/admin/api/supplies`, {
      method: 'POST',
      headers: authHeaders,
      body: JSON.stringify({
        name: 'Wood stove glass cleaner',
        category: 'HOME_SYSTEM',
        specOrSize: 'Ceramic glass cream 12 oz',
        quantityNote: '1 bottle',
        systemSyncId: sysSyncId,
        needsRestock: true,
        markedLowBy: 'PARTNER_1'
      })
    }).then((r) => r.json());
    assert.equal(supplyRes.supply.name, 'Wood stove glass cleaner');
    assert.equal(supplyRes.supply.needsRestock, true);

    // Admin toggles supply stocked via PUT
    const updatedSupply = await fetch(`${adminUrl}/admin/api/supplies/${supplyRes.supply.syncId}`, {
      method: 'PUT',
      headers: authHeaders,
      body: JSON.stringify({ needsRestock: false })
    }).then((r) => r.json());
    assert.equal(updatedSupply.supply.needsRestock, false);

    // Phone 1 pushes a handed-off task, a supply item, and a service log with vendor + valid receipt photo
    const now = Date.now();
    const validBase64 = Buffer.from('fake-jpeg-receipt-bytes').toString('base64');
    const p1SyncRes = await fetch(`${syncUrl}/api/v1/sync`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${p1.secretKey}` },
      body: JSON.stringify({
        lastSyncedRevision: 0,
        push: {
          tasks: [
            {
              syncId: 'handoff-task-1',
              title: 'Empty automatic litterbox drawer',
              description: '',
              category: 'DAILY_CHORE',
              season: null,
              systemSyncId: null,
              assignee: 'PARTNER_2',
              effortPoints: 1,
              cadenceDays: 4,
              nextDueEpochDay: 20500,
              lastCompletedEpochDay: null,
              auroraTip: '',
              isSeasonalDoneThisCycle: false,
              isQuietAfterBedtime: true,
              alternatesPartners: false,
              isTemporary: false,
              houseFloor: 'SUB_MAIN',
              isSurvivalEssential: true,
              microSteps: '',
              handoffFrom: 'PARTNER_1',
              handoffTo: 'PARTNER_2',
              handoffNote: 'Brain is fried',
              handoffAtMs: now,
              updatedAtMs: now,
              deletedAtMs: null
            }
          ],
          serviceLogs: [
            {
              syncId: 'log-with-receipt-1',
              systemSyncId: sysSyncId,
              performedEpochDay: 20500,
              performedBy: 'PARTNER_1',
              summary: 'Annual chimney sweep',
              costCents: 22500,
              notes: 'Flue clear',
              vendorName: 'Front Range Chimney Co',
              receiptPhotoBase64: validBase64,
              updatedAtMs: now,
              deletedAtMs: null
            }
          ],
          supplyItems: [
            {
              syncId: 'phone-supply-1',
              name: 'Litterbox drawer liners',
              category: 'PET',
              specOrSize: '13-gal clear',
              quantityNote: '2 rolls',
              systemSyncId: null,
              needsRestock: true,
              markedLowBy: 'PARTNER_1',
              updatedAtMs: now,
              deletedAtMs: null
            }
          ]
        }
      })
    });
    assert.equal(p1SyncRes.status, 200);

    // Oversized receipt (>120 KB) is strictly rejected by server
    const oversizedBase64 = 'A'.repeat(200_000);
    const rejectedRes = await fetch(`${syncUrl}/api/v1/sync`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${p1.secretKey}` },
      body: JSON.stringify({
        lastSyncedRevision: 0,
        push: {
          serviceLogs: [
            {
              syncId: 'log-oversized-receipt',
              systemSyncId: sysSyncId,
              performedEpochDay: 20500,
              performedBy: 'PARTNER_1',
              summary: 'Oversized test',
              costCents: 1000,
              notes: '',
              vendorName: 'DIY',
              receiptPhotoBase64: oversizedBase64,
              updatedAtMs: now + 1,
              deletedAtMs: null
            }
          ]
        }
      })
    });
    assert.equal(rejectedRes.status, 400);

    // Phone 2 pulls and verifies handoff, receipt photo, and supplies
    const p2Pull = await fetch(`${syncUrl}/api/v1/sync`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${p2.secretKey}` },
      body: JSON.stringify({ lastSyncedRevision: 0, push: {} })
    }).then((r) => r.json());

    const pulledTask = p2Pull.pull.tasks.find((t) => t.syncId === 'handoff-task-1');
    assert.ok(pulledTask);
    assert.equal(pulledTask.handoffFrom, 'PARTNER_1');
    assert.equal(pulledTask.handoffTo, 'PARTNER_2');
    assert.equal(pulledTask.handoffNote, 'Brain is fried');

    const pulledLog = p2Pull.pull.serviceLogs.find((l) => l.syncId === 'log-with-receipt-1');
    assert.ok(pulledLog);
    assert.equal(pulledLog.vendorName, 'Front Range Chimney Co');
    assert.equal(pulledLog.receiptPhotoBase64, validBase64);

    const rejectedLog = p2Pull.pull.serviceLogs.find((l) => l.syncId === 'log-oversized-receipt');
    assert.equal(rejectedLog, undefined);

    const pulledPhoneSupply = p2Pull.pull.supplyItems.find((s) => s.syncId === 'phone-supply-1');
    assert.ok(pulledPhoneSupply);
    assert.equal(pulledPhoneSupply.needsRestock, true);
    assert.equal(pulledPhoneSupply.markedLowBy, 'PARTNER_1');

    // Admin DELETE soft-deletes supply cleanly
    const delSupply = await fetch(`${adminUrl}/admin/api/supplies/${supplyRes.supply.syncId}`, {
      method: 'DELETE',
      headers: { Authorization: `Bearer ${loginRes.token}` }
    });
    assert.equal(delSupply.status, 200);
  } finally {
    await stopServer(syncServer);
    await stopServer(adminServer);
    store.close();
  }
});

async function getFreePort() {
  return new Promise((resolve, reject) => {
    const srv = net.createServer();
    srv.once('error', reject);
    srv.listen(0, '127.0.0.1', () => {
      const { port } = srv.address();
      srv.close(() => resolve(port));
    });
  });
}

test('src/index.js entrypoint boots cleanly, serves health & admin endpoints, and shuts down on SIGTERM', async () => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'hearthstead-boot-'));
  const syncPort = await getFreePort();
  const adminPort = await getFreePort();
  const indexPath = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../src/index.js');

  const child = spawn(process.execPath, [indexPath], {
    env: {
      ...process.env,
      DATA_DIR: tmpDir,
      SYNC_HOST: '127.0.0.1',
      SYNC_PORT: String(syncPort),
      ADMIN_HOST: '127.0.0.1',
      ADMIN_PORT: String(adminPort),
      TRUST_PROXY: 'true'
    },
    stdio: ['ignore', 'pipe', 'pipe']
  });

  let stderr = '';
  child.stderr.on('data', (chunk) => {
    stderr += chunk.toString();
  });

  try {
    // Wait until /api/v1/health responds 200 (or fail early if process exits)
    let healthOk = false;
    for (let attempt = 0; attempt < 40; attempt += 1) {
      if (child.exitCode !== null) {
        assert.fail(`Server exited prematurely with code ${child.exitCode}: ${stderr}`);
      }
      try {
        const res = await fetch(`http://127.0.0.1:${syncPort}/api/v1/health`);
        if (res.status === 200) {
          const body = await res.json();
          assert.equal(body.status, 'ok');
          healthOk = true;
          break;
        }
      } catch {
        // Still booting
      }
      await new Promise((r) => setTimeout(r, 100));
    }
    assert.ok(healthOk, `Sync health endpoint did not become ready. stderr: ${stderr}`);

    const adminRes = await fetch(`http://127.0.0.1:${adminPort}/`);
    assert.equal(adminRes.status, 200);

    // Verify clean SIGTERM shutdown
    const exitCode = await new Promise((resolve) => {
      child.once('exit', (code) => resolve(code));
      child.kill('SIGTERM');
    });
    assert.equal(exitCode, 0);

    // Verify fresh server boot automatically seeded the deterministic master catalog
    const bootedStore = new HearthsteadStore(path.join(tmpDir, 'hearthstead.db'));
    try {
      const bootedCatalog = bootedStore.getAdminCatalog();
      assert.equal(bootedCatalog.systems.length, 14);
      assert.equal(bootedCatalog.tasks.length, 67);
      assert.equal(bootedCatalog.supplyItems.length, 12);
      assert.equal(bootedCatalog.toddlerChores.length, 6);
      assert.equal(bootedCatalog.serviceLogs.length, 4);
      assert.equal(bootedStore.getCatalogEpoch(), 1);
    } finally {
      bootedStore.close();
    }
  } finally {
    if (child.exitCode === null) {
      child.kill('SIGKILL');
    }
    fs.rmSync(tmpDir, { recursive: true, force: true });
  }
});

test('seedMasterCatalogIfEmpty seeds deterministic catalog once and never duplicates or overwrites live data', () => {
  const store = new HearthsteadStore(':memory:');
  try {
    const first = store.seedMasterCatalogIfEmpty('test-boot');
    assert.equal(first.seeded, true);
    assert.equal(first.counts.systems, 14);
    assert.equal(first.counts.tasks, 67);
    assert.equal(first.counts.supplyItems, 12);
    assert.equal(first.counts.toddlerChores, 6);
    assert.equal(first.counts.serviceLogs, 4);

    const catalog = store.getAdminCatalog();
    assert.ok(catalog.systems.every((s) => s.syncId.startsWith('seed-sys-')));
    assert.ok(catalog.tasks.every((t) => t.syncId.startsWith('seed-task-')));
    assert.ok(catalog.supplyItems.every((s) => s.syncId.startsWith('seed-supply-')));
    assert.ok(catalog.toddlerChores.every((c) => c.syncId.startsWith('seed-toddler-')));
    assert.ok(catalog.serviceLogs.every((l) => l.syncId.startsWith('seed-log-')));

    // Calling again is a no-op
    const second = store.seedMasterCatalogIfEmpty('test-boot');
    assert.equal(second.seeded, false);
    assert.equal(store.getAdminCatalog().tasks.length, 67);
  } finally {
    store.close();
  }

  // Never overwrites a database that already has live user records
  const liveStore = new HearthsteadStore(':memory:');
  try {
    liveStore.adminCreateTask({ title: 'Existing live task' }, 'admin');
    const result = liveStore.seedMasterCatalogIfEmpty('test-boot');
    assert.equal(result.seeded, false);
    assert.equal(liveStore.getAdminCatalog().tasks.length, 1);
  } finally {
    liveStore.close();
  }
});

test('admin deduplicate API removes duplicate records, remaps foreign keys, preserves history, and syncs tombstones', async () => {
  const store = new HearthsteadStore(':memory:');
  const syncServer = createSyncServer({ store, trustProxy: false });
  const adminServer = createAdminServer({
    store,
    adminPasswordEnv: 'DedupAdminPass2026!',
    runCveScanFn: async () => ({
      checkedAtMs: Date.now(),
      nodeVersion: process.version,
      componentsCount: 2,
      npmDependenciesCount: 0,
      recommendedAction: 'NONE',
      summary: 'OK',
      findings: [],
      errors: []
    })
  });

  const syncUrl = await startServer(syncServer);
  const adminUrl = await startServer(adminServer);

  try {
    const loginRes = await fetch(`${adminUrl}/admin/api/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ password: 'DedupAdminPass2026!' })
    }).then((r) => r.json());
    const authHeaders = {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${loginRes.token}`
    };

    const p1 = await fetch(`${adminUrl}/admin/api/users`, {
      method: 'POST',
      headers: authHeaders,
      body: JSON.stringify({ username: 'Joshua', role: 'PARTNER_1' })
    }).then((r) => r.json());
    const p2 = await fetch(`${adminUrl}/admin/api/users`, {
      method: 'POST',
      headers: authHeaders,
      body: JSON.stringify({ username: 'Cady', role: 'PARTNER_2' })
    }).then((r) => r.json());

    const now = Date.now();
    const receiptB64 = Buffer.from('receipt-bytes').toString('base64');

    // Simulate two phones that previously uploaded duplicate starter items with random UUIDs
    const pushRes = await fetch(`${syncUrl}/api/v1/sync`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${p1.secretKey}` },
      body: JSON.stringify({
        lastSyncedRevision: 0,
        push: {
          systems: [
            {
              syncId: 'seed-sys-furnace',
              name: 'Furnace & Central AC',
              category: 'HVAC',
              condition: 'REFRESHED',
              installEra: '2016',
              modelOrSpec: 'High-efficiency',
              filterOrSupplyNote: '16x25x1 MERV-11',
              safetyOrWatchNote: '',
              iconKey: 'hvac',
              houseFloor: 'BASEMENT',
              updatedAtMs: now - 1000,
              deletedAtMs: null
            },
            {
              syncId: 'rand-sys-furnace-dup',
              name: 'Furnace & Central AC',
              category: 'HVAC',
              condition: 'REFRESHED',
              installEra: '2016',
              modelOrSpec: 'High-efficiency',
              filterOrSupplyNote: '16x25x1 MERV-11',
              safetyOrWatchNote: '',
              iconKey: 'hvac',
              houseFloor: 'BASEMENT',
              updatedAtMs: now,
              deletedAtMs: null
            }
          ],
          tasks: [
            {
              syncId: 'seed-task-furnace-filter',
              title: 'Replace MERV-11 furnace filter',
              description: '',
              category: 'SYSTEM_MAINTENANCE',
              season: null,
              systemSyncId: 'seed-sys-furnace',
              assignee: 'PARTNER_1',
              effortPoints: 1,
              cadenceDays: 90,
              nextDueEpochDay: 20550,
              lastCompletedEpochDay: 20460,
              auroraTip: '',
              isSeasonalDoneThisCycle: false,
              isQuietAfterBedtime: true,
              alternatesPartners: false,
              isTemporary: false,
              houseFloor: 'BASEMENT',
              isSurvivalEssential: false,
              microSteps: '',
              updatedAtMs: now - 1000,
              deletedAtMs: null
            },
            {
              syncId: 'rand-task-furnace-filter-dup',
              title: 'Replace MERV-11 furnace filter',
              description: '',
              category: 'SYSTEM_MAINTENANCE',
              season: null,
              systemSyncId: 'rand-sys-furnace-dup',
              assignee: 'PARTNER_1',
              effortPoints: 1,
              cadenceDays: 90,
              nextDueEpochDay: 20500,
              lastCompletedEpochDay: null,
              auroraTip: '',
              isSeasonalDoneThisCycle: false,
              isQuietAfterBedtime: true,
              alternatesPartners: false,
              isTemporary: false,
              houseFloor: 'BASEMENT',
              isSurvivalEssential: false,
              microSteps: '',
              updatedAtMs: now,
              deletedAtMs: null
            }
          ],
          serviceLogs: [
            {
              syncId: 'log-dup-1',
              systemSyncId: 'seed-sys-furnace',
              performedEpochDay: 20460,
              performedBy: 'PARTNER_1',
              summary: 'Swapped MERV-11 filter',
              costCents: 1800,
              notes: '',
              vendorName: 'Ace',
              receiptPhotoBase64: '',
              updatedAtMs: now - 500,
              deletedAtMs: null
            },
            {
              syncId: 'log-dup-2',
              systemSyncId: 'rand-sys-furnace-dup',
              performedEpochDay: 20460,
              performedBy: 'PARTNER_1',
              summary: 'Swapped MERV-11 filter',
              costCents: 1800,
              notes: '',
              vendorName: 'Ace',
              receiptPhotoBase64: receiptB64,
              updatedAtMs: now,
              deletedAtMs: null
            }
          ],
          supplyItems: [
            {
              syncId: 'seed-supply-furnace-filters',
              name: 'Furnace air filters',
              category: 'HOME_SYSTEM',
              specOrSize: '16x25x1 MERV-11',
              quantityNote: 'Keep 2',
              systemSyncId: 'seed-sys-furnace',
              needsRestock: false,
              markedLowBy: null,
              updatedAtMs: now - 500,
              deletedAtMs: null
            },
            {
              syncId: 'rand-supply-furnace-dup',
              name: 'Furnace air filters',
              category: 'HOME_SYSTEM',
              specOrSize: '16x25x1 MERV-11',
              quantityNote: 'Keep 2',
              systemSyncId: 'rand-sys-furnace-dup',
              needsRestock: true,
              markedLowBy: 'PARTNER_2',
              updatedAtMs: now,
              deletedAtMs: null
            }
          ],
          toddlerChores: [
            {
              syncId: 'seed-toddler-toys',
              title: 'Put toys in bin',
              encouragement: 'Great job!',
              iconKey: 'toys',
              starsEarnedThisWeek: 1,
              completedToday: false,
              updatedAtMs: now - 500,
              deletedAtMs: null
            },
            {
              syncId: 'rand-toddler-toys-dup',
              title: 'Put toys in bin',
              encouragement: 'Great job!',
              iconKey: 'toys',
              starsEarnedThisWeek: 4,
              completedToday: true,
              updatedAtMs: now,
              deletedAtMs: null
            }
          ],
          completionEvents: [
            {
              syncId: 'evt-linked-to-dup',
              taskSyncId: 'rand-task-furnace-filter-dup',
              taskTitle: 'Replace MERV-11 furnace filter',
              completedBy: 'PARTNER_1',
              effortPoints: 1,
              completedEpochDay: 20460,
              previousDueEpochDay: 20460,
              previousLastCompletedEpochDay: null,
              previousSeasonalDone: false,
              previousAssignee: 'PARTNER_1',
              linkedServiceLogSyncId: null,
              updatedAtMs: now,
              deletedAtMs: null
            }
          ]
        }
      })
    }).then((r) => r.json());

    const revBeforeDedup = pushRes.serverRevision;

    // Run Admin Deduplicate endpoint
    const dedupRes = await fetch(`${adminUrl}/admin/api/catalog/deduplicate`, {
      method: 'POST',
      headers: authHeaders,
      body: JSON.stringify({})
    });
    assert.equal(dedupRes.status, 200);
    const dedupBody = await dedupRes.json();
    assert.equal(dedupBody.removed.systems, 1);
    assert.equal(dedupBody.removed.tasks, 1);
    assert.equal(dedupBody.removed.supplyItems, 1);
    assert.equal(dedupBody.removed.toddlerChores, 1);
    assert.equal(dedupBody.removed.serviceLogs, 1);
    assert.equal(dedupBody.removed.total, 5);
    assert.ok(dedupBody.serverRevision > revBeforeDedup);

    // Verify canonical survivors preserved all merged history/flags/photos
    const catalog = await fetch(`${adminUrl}/admin/api/catalog`, {
      headers: { Authorization: `Bearer ${loginRes.token}` }
    }).then((r) => r.json());
    assert.equal(catalog.systems.length, 1);
    assert.equal(catalog.systems[0].syncId, 'seed-sys-furnace');
    assert.equal(catalog.tasks.length, 1);
    assert.equal(catalog.tasks[0].syncId, 'seed-task-furnace-filter');
    assert.equal(catalog.tasks[0].systemSyncId, 'seed-sys-furnace');
    assert.equal(catalog.supplyItems.length, 1);
    assert.equal(catalog.supplyItems[0].syncId, 'seed-supply-furnace-filters');
    assert.equal(catalog.supplyItems[0].needsRestock, true);
    assert.equal(catalog.supplyItems[0].markedLowBy, 'PARTNER_2');
    assert.equal(catalog.toddlerChores.length, 1);
    assert.equal(catalog.toddlerChores[0].syncId, 'seed-toddler-toys');
    assert.equal(catalog.toddlerChores[0].starsEarnedThisWeek, 4);
    assert.equal(catalog.toddlerChores[0].completedToday, true);
    assert.equal(catalog.serviceLogs.length, 1);
    assert.equal(catalog.serviceLogs[0].systemSyncId, 'seed-sys-furnace');
    assert.equal(catalog.serviceLogs[0].receiptPhotoBase64, receiptB64);

    // Connected phone pulling delta since revBeforeDedup receives soft-delete tombstones & remapped completion event
    const p2Delta = await fetch(`${syncUrl}/api/v1/sync`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${p2.secretKey}` },
      body: JSON.stringify({ lastSyncedRevision: revBeforeDedup, push: {} })
    }).then((r) => r.json());

    const deletedTaskDup = p2Delta.pull.tasks.find((t) => t.syncId === 'rand-task-furnace-filter-dup');
    assert.ok(deletedTaskDup && deletedTaskDup.deletedAtMs > 0);
    const remappedEvent = p2Delta.pull.completionEvents.find((e) => e.syncId === 'evt-linked-to-dup');
    assert.ok(remappedEvent);
    assert.equal(remappedEvent.taskSyncId, 'seed-task-furnace-filter');
  } finally {
    await stopServer(syncServer);
    await stopServer(adminServer);
    store.close();
  }
});

test('admin full catalog reset re-seeds master catalog, increments catalogEpoch, and preserves users and keys', async () => {
  const store = new HearthsteadStore(':memory:');
  store.seedMasterCatalogIfEmpty('test-init');
  const syncServer = createSyncServer({ store, trustProxy: false });
  const adminServer = createAdminServer({
    store,
    adminPasswordEnv: 'ResetAdminPass2026!',
    runCveScanFn: async () => ({
      checkedAtMs: Date.now(),
      nodeVersion: process.version,
      componentsCount: 2,
      npmDependenciesCount: 0,
      recommendedAction: 'NONE',
      summary: 'OK',
      findings: [],
      errors: []
    })
  });

  const syncUrl = await startServer(syncServer);
  const adminUrl = await startServer(adminServer);

  try {
    const loginRes = await fetch(`${adminUrl}/admin/api/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ password: 'ResetAdminPass2026!' })
    }).then((r) => r.json());
    const authHeaders = {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${loginRes.token}`
    };

    const p1 = await fetch(`${adminUrl}/admin/api/users`, {
      method: 'POST',
      headers: authHeaders,
      body: JSON.stringify({ username: 'Joshua', role: 'PARTNER_1' })
    }).then((r) => r.json());

    await fetch(`${adminUrl}/admin/api/settings`, {
      method: 'PUT',
      headers: authHeaders,
      body: JSON.stringify({ weeklyRewardTitle: 'Denver Zoo Trip', weeklyStarGoal: 12 })
    });

    // Add an extra junk task before reset
    await fetch(`${adminUrl}/admin/api/tasks`, {
      method: 'POST',
      headers: authHeaders,
      body: JSON.stringify({ title: 'Duplicate junk task' })
    });
    assert.equal(store.getAdminCatalog().tasks.length, 68);

    const versionBefore = await fetch(`${syncUrl}/api/v1/sync/version`, {
      headers: { Authorization: `Bearer ${p1.secretKey}` }
    }).then((r) => r.json());
    assert.equal(versionBefore.catalogEpoch, 1);

    // Execute Full Catalog Reset
    const resetRes = await fetch(`${adminUrl}/admin/api/catalog/reset`, {
      method: 'POST',
      headers: authHeaders,
      body: JSON.stringify({})
    });
    assert.equal(resetRes.status, 200);
    const resetBody = await resetRes.json();
    assert.equal(resetBody.catalogEpoch, 2);
    assert.equal(resetBody.seeded.systems, 14);
    assert.equal(resetBody.seeded.tasks, 67);
    assert.equal(resetBody.seeded.supplyItems, 12);
    assert.equal(resetBody.seeded.toddlerChores, 6);
    assert.equal(resetBody.seeded.serviceLogs, 4);

    // Existing user key and household settings MUST remain intact, and catalogEpoch must be 2
    const whoamiAfter = await fetch(`${syncUrl}/api/v1/auth/whoami`, {
      headers: { Authorization: `Bearer ${p1.secretKey}` }
    });
    assert.equal(whoamiAfter.status, 200);
    const whoamiJson = await whoamiAfter.json();
    assert.equal(whoamiJson.authenticatedUser.username, 'Joshua');
    assert.equal(whoamiJson.catalogEpoch, 2);
    assert.equal(whoamiJson.household.weeklyRewardTitle, 'Denver Zoo Trip');
    assert.equal(whoamiJson.household.weeklyStarGoal, 12);

    const versionAfter = await fetch(`${syncUrl}/api/v1/sync/version`, {
      headers: { Authorization: `Bearer ${p1.secretKey}` }
    }).then((r) => r.json());
    assert.equal(versionAfter.catalogEpoch, 2);
  } finally {
    await stopServer(syncServer);
    await stopServer(adminServer);
    store.close();
  }
});

test('records task revision history on phone/admin edits and reverts accidental changes cleanly', async () => {
  const store = new HearthsteadStore(':memory:');
  store.seedMasterCatalogIfEmpty();
  const syncServer = createSyncServer({ store, trustProxy: false });
  const adminServer = createAdminServer({
    store,
    adminPasswordEnv: 'HistoryAdminPass2026!',
    runCveScanFn: async () => ({
      checkedAtMs: Date.now(),
      nodeVersion: process.version,
      componentsCount: 2,
      npmDependenciesCount: 0,
      recommendedAction: 'NONE',
      summary: 'OK',
      findings: [],
      errors: []
    })
  });

  const syncUrl = await startServer(syncServer);
  const adminUrl = await startServer(adminServer);

  try {
    const loginRes = await fetch(`${adminUrl}/admin/api/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ password: 'HistoryAdminPass2026!' })
    }).then((r) => r.json());
    const authHeaders = {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${loginRes.token}`
    };

    const p1 = await fetch(`${adminUrl}/admin/api/users`, {
      method: 'POST',
      headers: authHeaders,
      body: JSON.stringify({ username: 'Joshua', role: 'PARTNER_1' })
    }).then((r) => r.json());

    // Grab an existing master catalog task
    const catalogBefore = await fetch(`${adminUrl}/admin/api/catalog`, { headers: authHeaders }).then((r) => r.json());
    const target = catalogBefore.tasks[0];
    assert.ok(target);
    assert.equal(target.revisionCount, 0);
    const originalTitle = target.title;
    const originalCadence = target.cadenceDays;
    const originalAssignee = target.assignee;

    // Phone accidentally edits title, cadence, and assignee via press-and-hold edit + sync
    const accidentalTs = Math.max(Date.now(), target.updatedAtMs + 5000);
    const phoneEditRes = await fetch(`${syncUrl}/api/v1/sync`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${p1.secretKey}` },
      body: JSON.stringify({
        lastSyncedRevision: 0,
        push: {
          tasks: [
            {
              ...target,
              title: 'Accidental Garbled Edit',
              cadenceDays: 99,
              assignee: originalAssignee === 'PARTNER_1' ? 'PARTNER_2' : 'PARTNER_1',
              updatedAtMs: accidentalTs
            }
          ]
        }
      })
    }).then((r) => r.json());
    const revAfterPhoneEdit = phoneEditRes.serverRevision;

    // Admin catalog now shows revisionCount === 1 on the edited task
    const catalogAfterPhone = await fetch(`${adminUrl}/admin/api/catalog`, { headers: authHeaders }).then((r) => r.json());
    const editedInCatalog = catalogAfterPhone.tasks.find((t) => t.syncId === target.syncId);
    assert.equal(editedInCatalog.title, 'Accidental Garbled Edit');
    assert.equal(editedInCatalog.cadenceDays, 99);
    assert.equal(editedInCatalog.revisionCount, 1);

    // Admin fetches history for the task
    const historyRes = await fetch(`${adminUrl}/admin/api/tasks/${encodeURIComponent(target.syncId)}/history`, {
      headers: authHeaders
    });
    assert.equal(historyRes.status, 200);
    const historyBody = await historyRes.json();
    assert.equal(historyBody.task.title, 'Accidental Garbled Edit');
    assert.equal(historyBody.revisions.length, 1);
    const revEntry = historyBody.revisions[0];
    assert.equal(revEntry.changedBy, 'Joshua');
    assert.equal(revEntry.changeSource, 'phone_sync');
    assert.match(revEntry.changeSummary, /title/);
    assert.match(revEntry.changeSummary, /cadence/);
    assert.equal(revEntry.snapshot.title, originalTitle);
    assert.equal(revEntry.snapshot.cadenceDays, originalCadence);
    assert.equal(revEntry.snapshot.assignee, originalAssignee);

    // Admin reverts back to the pre-accident snapshot
    const revertRes = await fetch(
      `${adminUrl}/admin/api/tasks/${encodeURIComponent(target.syncId)}/revert/${revEntry.id}`,
      {
        method: 'POST',
        headers: authHeaders,
        body: JSON.stringify({})
      }
    );
    assert.equal(revertRes.status, 200);
    const revertBody = await revertRes.json();
    assert.equal(revertBody.task.title, originalTitle);
    assert.equal(revertBody.task.cadenceDays, originalCadence);
    assert.equal(revertBody.task.assignee, originalAssignee);
    assert.ok(revertBody.task.updatedAtMs > accidentalTs, 'Reverted task updatedAtMs must beat phone timestamp for LWW');
    assert.ok(revertBody.serverRevision > revAfterPhoneEdit);

    // History now has 2 snapshots (pre-revert state was also preserved)
    const historyAfterRevert = await fetch(`${adminUrl}/admin/api/tasks/${encodeURIComponent(target.syncId)}/history`, {
      headers: authHeaders
    }).then((r) => r.json());
    assert.equal(historyAfterRevert.revisions.length, 2);
    assert.equal(historyAfterRevert.revisions[0].changeSource, 'admin_revert');
    assert.equal(historyAfterRevert.revisions[0].snapshot.title, 'Accidental Garbled Edit');

    // Phone pulls delta since revAfterPhoneEdit and receives the reverted original task
    const phonePullAfterRevert = await fetch(`${syncUrl}/api/v1/sync`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${p1.secretKey}` },
      body: JSON.stringify({ lastSyncedRevision: revAfterPhoneEdit, push: {} })
    }).then((r) => r.json());
    const pulledReverted = phonePullAfterRevert.pull.tasks.find((t) => t.syncId === target.syncId);
    assert.ok(pulledReverted);
    assert.equal(pulledReverted.title, originalTitle);
    assert.equal(pulledReverted.cadenceDays, originalCadence);
    assert.equal(pulledReverted.assignee, originalAssignee);
  } finally {
    await stopServer(syncServer);
    await stopServer(adminServer);
    store.close();
  }
});



