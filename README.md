# Hearthstead

Hearthstead is an offline-first Android app and self-hosted Unraid/Docker sync server for managing household chores, home systems maintenance, seasonal checklists, and optional Young Child Helper chores across family phones.

## Architecture

- **Android App (`/app`)**: Kotlin, Jetpack Compose (Material 3), Room (local SQLite offline cache), DataStore, and Retrofit/OkHttp/Moshi sync client. Works completely offline during internet outages or server maintenance and syncs automatically on open, pull-to-refresh, and changes.
- **Self-Hosted Sync Server (`/server`)**: Zero-dependency Node.js 26 Active LTS + built-in `node:sqlite` Docker container with strict dual-port isolation:

| Port | Purpose | Network Scope |
| --- | --- | --- |
| **`3480`** | **Sync API** (`/api/v1/health`, `/api/v1/auth/whoami`, `/api/v1/sync/version`, `/api/v1/sync`) | Expose externally over HTTPS via your existing reverse proxy / tunnel |
| **`3481`** | **Admin WebUI & CVE Monitor** (users, secret keys, full catalog editor, temp task promotion, maintenance mode) | **LAN only** — do not expose externally |

Admin endpoints are not mounted on port `3480` (any `/admin*` request on `3480` returns `404`).

---

## Building the Android App

### Prerequisites
- **Android Studio** (or Android command-line tools) with **Android SDK 36** (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 24`)
- **JDK 17+** (Gradle toolchain targets Java 11 bytecode)

### Debug APK (Sideloading on Family Phones)
1. Clone or export this repository.
2. Build the debug APK from the repository root:
   ```bash
   ./gradlew :app:assembleDebug
   ```
   *(Or open the project in Android Studio and select **Build → Build Bundle(s) / APK(s) → Build APK(s)**.)*
3. Install `app/build/outputs/apk/debug/app-debug.apk` on each phone (or run directly via Android Studio).

### Signed Release APK / AAB
`app/build.gradle.kts` reads release signing details from environment variables:

```bash
export KEYSTORE_PATH="/path/to/my-upload-key.jks"
export STORE_PASSWORD="your-store-password"
export KEY_PASSWORD="your-key-password"

# Release APK (key alias: "upload")
./gradlew :app:assembleRelease

# Or Play Store App Bundle
./gradlew :app:bundleRelease
```

### Android Unit & Robolectric Tests
```bash
./gradlew :app:testDebugUnitTest
```

---

## Setting Up the Self-Hosted Server

### Option 1: Docker Compose (Linux / Unraid Compose Manager)
1. Copy the `server/` directory to your host (e.g., `/mnt/user/appdata/hearthstead-src` on Unraid).
2. Create your environment file:
   ```bash
   cd server
   cp .env.example .env
   ```
3. Edit `.env` (at minimum, set `APP_DATA_PATH=/mnt/user/appdata/hearthstead` on Unraid and confirm `TZ`).
4. Build and start the container:
   ```bash
   docker compose up -d --build
   ```

### Option 2: Unraid Docker XML Template
1. Build the local Docker image on Unraid:
   ```bash
   docker build -t hearthstead-sync:latest /mnt/user/appdata/hearthstead-src
   ```
2. Copy the included template to Unraid's user templates directory:
   ```bash
   cp /mnt/user/appdata/hearthstead-src/unraid/my-hearthstead.xml \
     /boot/config/plugins/dockerMan/templates-user/my-hearthstead.xml
   ```
3. In Unraid **Docker → Add Container → Select a template**, choose **Hearthstead-Sync**, verify `/data` maps to `/mnt/user/appdata/hearthstead`, and apply.

### Environment Variables

| Variable | Default | Description |
| --- | --- | --- |
| `PUID` / `PGID` | `99` / `100` | Container user/group IDs (defaults match Unraid `nobody:users`) |
| `TZ` | `America/Denver` | Timezone for logs and timestamps |
| `APP_DATA_PATH` | `./data` | Host path mounted to `/data` for SQLite DB persistence (Docker Compose only) |
| `DATA_DIR` | `/data` | In-container path for `hearthstead.db` |
| `SYNC_PORT` | `3480` | Public sync API port |
| `ADMIN_PORT` | `3481` | Private LAN Admin WebUI port |
| `TRUST_PROXY` | `true` | Read real client IP from forwarded headers for per-IP rate limiting and lockout (`429`) |
| `CVE_SCAN_INTERVAL_HOURS` | `12` | Interval for background Node.js & OSV security advisory checks |
| `ADMIN_PASSWORD` | *(empty)* | Optional static Admin WebUI password (10+ chars). Leave empty to set and store a salted hash interactively on first visit |
| `PARTNER_1_NAME` | `Partner 1` | Initial display name for Partner 1 (editable in Admin WebUI) |
| `PARTNER_2_NAME` | `Partner 2` | Initial display name for Partner 2 (editable in Admin WebUI) |
| `PARTNER_1_API_KEY` | *(empty)* | Optional pre-seeded secret key for Partner 1; otherwise auto-generated and rotatable in Admin WebUI |
| `PARTNER_2_API_KEY` | *(empty)* | Optional pre-seeded secret key for Partner 2; otherwise auto-generated and rotatable in Admin WebUI |

### External Exposure Notes
- Route your HTTPS subdomain strictly to container port **`3480`**; leave **`3481`** accessible only on your LAN.
- The Android client enforces **HTTPS** for all external hostnames (`http://` is permitted only for local development addresses like `10.0.2.2` / `localhost`).
- Keep `TRUST_PROXY=true` when behind a proxy so brute-force lockouts target the caller's IP rather than your proxy IP.

---

## Initial Server Configuration & Pairing Phones

1. **Open the LAN Admin WebUI**: Navigate to `http://<SERVER_LAN_IP>:3481`.
2. **Set Admin Password**: On first boot (if `ADMIN_PASSWORD` was left blank), create a password (10+ characters).
3. **Configure Family Users & Keys** (*Users & Settings* tab):
   - Rename `Partner 1` and `Partner 2` to your household names, and optionally add a `Child` account whenever they are ready for their own phone.
   - Click **Rotate Key** (or create a user) to mint a one-time secret key (`hs_...`). Only a salted HMAC-SHA256 hash is stored on the server—copy the key immediately.
   - Toggle **Young Child Helper Mode** on while using the shared Toddler Star Jar, or turn it off later when transitioning to a personal Child login.
4. **Connect Each Phone**:
   - In the Android app, tap the **Cloud Sync** icon (or **Settings → Connect Self-Hosted Server**).
   - Enter your HTTPS sync URL (e.g., `https://hearthstead.yourdomain.com`) and that person's secret key.
   - Tap **Verify & Connect**. The phone locks its active role to that key's user, replaces its offline starter data with the server's master catalog, and syncs on resume, pull-to-refresh, and every change.
5. **Curate Chores, Systems & Temp Tasks** (*Chores & Maintenance*, *Home Systems*, *Helper Chores* tabs):
   - Add, edit, reschedule, or remove any recurring chore, Home System, or Helper chore in the Admin WebUI—changes sync to all phones on the next sync.
   - Tasks created on connected phones start as one-off **Temporary Tasks** (`Temp` badge) that archive when completed. They appear in the **Phone-Added Temporary Queue** in the Admin WebUI, where clicking **Make Permanent & Schedule** converts them into recurring items.

---

## Operations: CVE Alerts, Maintenance Mode & Backups

### Built-In CVE Monitoring & Safe Updates
- The server periodically compares the running Node.js version against official Node.js security releases (`nodejs.org/dist/index.json`) and checks any installed npm dependencies against `api.osv.dev` (zero third-party packages are used by default).
- You can also trigger an on-demand check with **Scan CVEs Now** on the *Overview & Security* tab.
- When an update is recommended:
  1. Click **Enable Maintenance Mode** in the Admin WebUI. Port `3480` immediately returns `503`, and connected phones display a maintenance banner while queuing edits safely offline.
  2. Rebuild with the latest base image:
     ```bash
     docker compose build --pull --no-cache
     docker compose up -d
     ```
  3. Click **Resume Public Sync**; queued phone changes reconcile automatically.

### Backups
All persistent server state lives in `/data/hearthstead.db` (plus SQLite `-wal`/`-shm` files when running). Back up your mapped `APP_DATA_PATH` folder (e.g., `/mnt/user/appdata/hearthstead`) using your usual Unraid/host backup schedule.

### Running Server Locally & Testing
Requires **Node.js 26+** (Active LTS):
```bash
# Run server unit & integration tests
node --test server/test/server.test.js

# Run directly without Docker
DATA_DIR=./server/data node server/src/index.js
```
