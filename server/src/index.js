import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { HearthsteadStore } from './db.js';
import { createSyncServer } from './syncServer.js';
import { createAdminServer } from './adminServer.js';
import { runCveSecurityScan } from './cveMonitor.js';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const SERVER_ROOT = path.resolve(__dirname, '..');

const DATA_DIR = process.env.DATA_DIR || path.join(SERVER_ROOT, 'data');
const DB_PATH = path.join(DATA_DIR, 'hearthstead.db');
const SYNC_HOST = process.env.SYNC_HOST || '0.0.0.0';
const SYNC_PORT = Number(process.env.SYNC_PORT || 3480);
const ADMIN_HOST = process.env.ADMIN_HOST || '0.0.0.0';
const ADMIN_PORT = Number(process.env.ADMIN_PORT || 3481);
const TRUST_PROXY = String(process.env.TRUST_PROXY || 'true').toLowerCase() === 'true';
const CVE_SCAN_INTERVAL_HOURS = Math.max(1, Number(process.env.CVE_SCAN_INTERVAL_HOURS || 12));

const store = new HearthsteadStore(DB_PATH);
const minted = store.bootstrapInitialUsersFromEnv(process.env);
if (minted.length > 0) {
  console.log(
    `[Hearthstead] Bootstrapped ${minted.length} initial household user(s). Open LAN Admin WebUI on port ${ADMIN_PORT} to rename users and view/rotate secret keys.`
  );
}
const seedResult = store.seedMasterCatalogIfEmpty('server-bootstrap');
if (seedResult.seeded) {
  console.log(
    `[Hearthstead] Seeded master household catalog (${seedResult.counts.systems} systems, ${seedResult.counts.tasks} tasks, ${seedResult.counts.supplyItems} supplies).`
  );
}

const runCveScanFn = () => runCveSecurityScan({ serverRootDir: SERVER_ROOT });

const syncServer = createSyncServer({ store, trustProxy: TRUST_PROXY });
const adminServer = createAdminServer({
  store,
  adminPasswordEnv: process.env.ADMIN_PASSWORD || '',
  runCveScanFn,
  trustProxy: false
});

async function scheduledCveCheck() {
  try {
    const report = await runCveScanFn();
    store.saveCveReport(report);
    if (report.recommendedAction === 'SHUTDOWN_AND_UPDATE') {
      console.warn(`[Hearthstead][SECURITY] ${report.summary}`);
    } else {
      console.log(`[Hearthstead][SECURITY] ${report.summary}`);
    }
  } catch (err) {
    console.error(`[Hearthstead][SECURITY] CVE check failed: ${err.message}`);
  }
}

syncServer.listen(SYNC_PORT, SYNC_HOST, () => {
  console.log(`[Hearthstead] Public Sync API listening on http://${SYNC_HOST}:${SYNC_PORT}`);
});

adminServer.listen(ADMIN_PORT, ADMIN_HOST, () => {
  console.log(`[Hearthstead] LAN-Only Admin WebUI listening on http://${ADMIN_HOST}:${ADMIN_PORT}`);
  console.log('[Hearthstead] Security reminder: Proxy ONLY port 3480 externally; keep port 3481 LAN-only.');
});

// Run initial CVE security check on boot + periodic check
scheduledCveCheck();
const cveTimer = setInterval(scheduledCveCheck, CVE_SCAN_INTERVAL_HOURS * 60 * 60 * 1000);
cveTimer.unref();

function shutdown(signal) {
  console.log(`[Hearthstead] Received ${signal}, shutting down cleanly...`);
  clearInterval(cveTimer);
  syncServer.close(() => {
    adminServer.close(() => {
      store.close();
      process.exit(0);
    });
  });
}

process.on('SIGTERM', () => shutdown('SIGTERM'));
process.on('SIGINT', () => shutdown('SIGINT'));
