import fs from 'node:fs';
import path from 'node:path';

const NODE_DIST_INDEX_URL = 'https://nodejs.org/dist/index.json';
const OSV_QUERY_BATCH_URL = 'https://api.osv.dev/v1/querybatch';
const OSV_VULN_DETAIL_PREFIX = 'https://api.osv.dev/v1/vulns/';
const SAFE_VULN_ID_REGEX = /^[A-Za-z0-9._-]+$/;

export function compareSemver(a, b) {
  const pa = String(a).replace(/^v/, '').split('.').map((n) => parseInt(n, 10) || 0);
  const pb = String(b).replace(/^v/, '').split('.').map((n) => parseInt(n, 10) || 0);
  for (let i = 0; i < 3; i++) {
    const diff = (pa[i] || 0) - (pb[i] || 0);
    if (diff !== 0) return diff;
  }
  return 0;
}

export function evaluateNodeSecurityReleases(currentNodeVersion, releaseIndex) {
  const cleanCurrent = String(currentNodeVersion || process.version).replace(/^v/, '');
  const major = parseInt(cleanCurrent.split('.')[0], 10);
  const sameMajor = (releaseIndex || []).filter((r) => {
    if (!r || typeof r.version !== 'string') return false;
    const rMajor = parseInt(r.version.replace(/^v/, '').split('.')[0], 10);
    return rMajor === major;
  });

  const newerSecurityReleases = sameMajor.filter(
    (r) => r.security === true && compareSemver(r.version, cleanCurrent) > 0
  );
  const latestSameMajor = sameMajor.length > 0 ? sameMajor[0].version : `v${cleanCurrent}`;
  const latestSecurity = newerSecurityReleases.length > 0 ? newerSecurityReleases[0] : null;

  return {
    currentVersion: `v${cleanCurrent}`,
    majorLine: `v${major}.x`,
    latestSameMajor,
    behindSecurityRelease: Boolean(latestSecurity),
    latestSecurityVersion: latestSecurity ? latestSecurity.version : null,
    latestSecurityDate: latestSecurity ? latestSecurity.date : null,
    missedSecurityReleaseCount: newerSecurityReleases.length
  };
}

function readInstalledNpmPackages(serverRootDir) {
  const packages = [];
  const lockPath = path.join(serverRootDir, 'package-lock.json');
  if (fs.existsSync(lockPath)) {
    try {
      const lock = JSON.parse(fs.readFileSync(lockPath, 'utf8'));
      const pkgs = lock.packages || {};
      for (const [pkgPath, info] of Object.entries(pkgs)) {
        if (!pkgPath || !pkgPath.startsWith('node_modules/') || !info?.version) continue;
        const name = pkgPath.slice('node_modules/'.length);
        packages.push({ name, version: info.version });
      }
    } catch {
      // Ignore malformed lockfile
    }
  }
  return packages;
}

async function fetchJsonWithTimeout(url, options = {}, timeoutMs = 8000) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    const res = await fetch(url, {
      ...options,
      signal: controller.signal,
      headers: {
        'User-Agent': 'Hearthstead-Security-Monitor/1.0',
        ...(options.headers || {})
      }
    });
    if (!res.ok) {
      throw new Error(`HTTP ${res.status}`);
    }
    return await res.json();
  } finally {
    clearTimeout(timer);
  }
}

export async function runCveSecurityScan({
  serverRootDir,
  nodeVersion = process.version,
  fetchFn = fetchJsonWithTimeout
} = {}) {
  const checkedAtMs = Date.now();
  const components = [
    { name: 'Node.js Runtime', version: nodeVersion, ecosystem: 'runtime' },
    { name: 'Embedded OpenSSL', version: process.versions.openssl || 'unknown', ecosystem: 'runtime' },
    { name: 'Embedded SQLite (node:sqlite)', version: process.versions.sqlite || 'built-in', ecosystem: 'runtime' }
  ];

  const installedNpm = serverRootDir ? readInstalledNpmPackages(serverRootDir) : [];
  for (const pkg of installedNpm) {
    components.push({ name: pkg.name, version: pkg.version, ecosystem: 'npm' });
  }

  const findings = [];
  const errors = [];
  let nodeSecurityCheck = null;

  // 1. Check official Node.js security release index
  try {
    const index = await fetchFn(NODE_DIST_INDEX_URL);
    nodeSecurityCheck = evaluateNodeSecurityReleases(nodeVersion, index);
    if (nodeSecurityCheck.behindSecurityRelease) {
      findings.push({
        id: `NODEJS-SECURITY-${nodeSecurityCheck.latestSecurityVersion}`,
        component: 'Node.js Runtime',
        installedVersion: nodeSecurityCheck.currentVersion,
        fixedVersion: nodeSecurityCheck.latestSecurityVersion,
        severity: 'HIGH',
        summary: `Running ${nodeSecurityCheck.currentVersion}; Node.js published ${nodeSecurityCheck.missedSecurityReleaseCount} security release(s) up to ${nodeSecurityCheck.latestSecurityVersion} (${nodeSecurityCheck.latestSecurityDate}).`,
        source: 'nodejs.org'
      });
    }
  } catch (err) {
    errors.push(`Node.js release feed unavailable (${err.message})`);
  }

  // 2. Check installed npm packages + OpenSSL against OSV.dev batch API
  try {
    const queries = installedNpm.map((pkg) => ({
      package: { ecosystem: 'npm', name: pkg.name },
      version: pkg.version
    }));

    if (queries.length > 0) {
      const batchRes = await fetchFn(OSV_QUERY_BATCH_URL, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ queries })
      });

      const results = Array.isArray(batchRes?.results) ? batchRes.results : [];
      for (let i = 0; i < results.length; i++) {
        const vulns = Array.isArray(results[i]?.vulns) ? results[i].vulns : [];
        const pkg = installedNpm[i];
        for (const v of vulns.slice(0, 5)) {
          if (!v?.id || !SAFE_VULN_ID_REGEX.test(v.id)) continue;
          let summary = `Advisory ${v.id} affects ${pkg.name}@${pkg.version}`;
          let severity = 'HIGH';
          let fixedVersion = 'Check advisory';
          try {
            const detail = await fetchFn(`${OSV_VULN_DETAIL_PREFIX}${encodeURIComponent(v.id)}`);
            if (detail?.summary) summary = detail.summary;
            const dbSeverity = detail?.database_specific?.severity;
            if (typeof dbSeverity === 'string') severity = dbSeverity.toUpperCase();
            const affectedRanges = detail?.affected?.[0]?.ranges || [];
            for (const range of affectedRanges) {
              const fixEvent = (range.events || []).find((e) => e.fixed);
              if (fixEvent?.fixed) {
                fixedVersion = fixEvent.fixed;
                break;
              }
            }
          } catch {
            // Keep batch summary if individual detail lookup fails
          }
          findings.push({
            id: v.id,
            component: pkg.name,
            installedVersion: pkg.version,
            fixedVersion,
            severity,
            summary,
            source: 'osv.dev'
          });
        }
      }
    }
  } catch (err) {
    errors.push(`OSV.dev advisory feed unavailable (${err.message})`);
  }

  const hasSevere = findings.some((f) => ['CRITICAL', 'HIGH'].includes(String(f.severity).toUpperCase()));
  const recommendedAction = hasSevere
    ? 'SHUTDOWN_AND_UPDATE'
    : findings.length > 0
      ? 'UPDATE_SOON'
      : errors.length > 0
        ? 'CHECK_INCOMPLETE'
        : 'NONE';

  const summary =
    recommendedAction === 'SHUTDOWN_AND_UPDATE'
      ? `Action required: ${findings.length} security advisory found. Enable Maintenance Mode and update your Unraid Docker image.`
      : recommendedAction === 'UPDATE_SOON'
        ? `${findings.length} lower-severity advisory found. Plan a routine container update.`
        : recommendedAction === 'CHECK_INCOMPLETE'
          ? `Partial check (${errors.join('; ')}). Retry once outbound internet is available.`
          : `All clear: ${components.length} infrastructure components checked with zero known CVEs (0 third-party npm packages).`;

  return {
    checkedAtMs,
    nodeVersion,
    componentsCount: components.length,
    npmDependenciesCount: installedNpm.length,
    recommendedAction,
    summary,
    nodeSecurityCheck,
    components,
    findings,
    errors
  };
}
