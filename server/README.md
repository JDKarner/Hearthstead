# Hearthstead Self-Hosted Sync Server (Unraid & Docker)

Lightweight, zero-dependency Node.js 26 Active LTS + built-in SQLite (`node:sqlite`) backend for syncing Hearthstead across family phones while maintaining full offline access during internet outages or server maintenance.

> See the root [`README.md`](../README.md) for Android app build instructions, full environment variable reference, and phone pairing steps.

## Dual-Port Security Architecture

| Port | Purpose | Network Exposure |
| --- | --- | --- |
| **`3480`** | **Sync API** (`/api/v1/health`, `/api/v1/auth/whoami`, `/api/v1/sync/version`, `/api/v1/sync`) | External HTTPS subdomain only |
| **`3481`** | **Admin WebUI, Catalog Editor & CVE Monitor** | **LAN ONLY** — never expose externally |

Admin endpoints do not exist on port `3480` (all `/admin*` requests on `3480` return `404`).

## Quick Start

### Docker Compose / Unraid Compose Manager
1. Copy `server/` to your host (e.g., `/mnt/user/appdata/hearthstead-src`).
2. Copy `.env.example` to `.env` and set `APP_DATA_PATH=/mnt/user/appdata/hearthstead`.
3. Build and start:
   ```bash
   docker compose up -d --build
   ```
4. Open `http://<SERVER_LAN_IP>:3481` from your LAN to complete initial Admin password setup, configure family users/secret keys, and manage the synced catalog.

### Unraid Docker XML Template
1. Build the local image: `docker build -t hearthstead-sync:latest /mnt/user/appdata/hearthstead-src`
2. Copy `unraid/my-hearthstead.xml` to `/boot/config/plugins/dockerMan/templates-user/my-hearthstead.xml`.
3. Add the container via Unraid **Docker → Add Container → Select a template → Hearthstead-Sync**.

## Exposure Requirements
- Point your HTTPS subdomain strictly at port **`3480`** and keep port **`3481`** LAN-only.
- Keep `TRUST_PROXY=true` when behind a proxy so per-IP rate limiting and brute-force lockout (`429`) inspect the real client IP.
- External URLs must use **HTTPS** (enforced by the Android client).

## CVE Monitoring & Maintenance Mode
- Automatically checks the running Node.js version against `nodejs.org/dist/index.json` security releases and any npm dependencies against `api.osv.dev` every 12 hours (or via **Scan CVEs Now**).
- When an update is advised, enable **Maintenance Mode** (`503` on port `3480`, allowing phones to queue changes offline), rebuild with `docker compose build --pull --no-cache && docker compose up -d`, and resume sync.

### Prebuilt Image via GitHub Actions (GHCR)
This repository includes `.github/workflows/docker-server.yml`, which automatically runs the server tests and builds multi-architecture (`linux/amd64`, `linux/arm64`) Docker images published to GitHub Container Registry on pushes to `main`/`master`, version tags (`v*.*.*`), weekly security rebuilds, or manual runs:
```bash
docker pull ghcr.io/<your-github-username>/hearthstead-sync:latest
```
In Unraid's `my-hearthstead.xml` template or `docker-compose.yml`, you can point the container repository directly at `ghcr.io/<your-github-username>/hearthstead-sync:latest` instead of building locally.

## Tests
```bash
node --test server/test/server.test.js
```
