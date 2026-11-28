# CineBook AI — verification report

**Snapshot date:** 2026-11-29  
**Source:** Existing CineBook repository plus the finalization changes and fresh-start fixes in this ZIP.  
**Scope:** Frontend security/router update, password-reset source implementation, CI seed configuration, Windows MySQL fresh-start workflow, and previously reported local verification.

## Verification results reported from the user's Windows environment

| Check | Actual result | Notes |
|---|---:|---|
| Frontend proxy syntax (`npm run check`) | **Passed** | Active Vercel proxy handlers parsed successfully. |
| Frontend Node tests (`npm test`) | **Passed: 9/9** | Includes route/API wiring, Google OAuth callback guard, verification/reset wiring and proxy behavior. |
| Frontend TypeScript typecheck | **Passed** | User ran `npm run typecheck` successfully after upgrading React Router. |
| Frontend production build | **Passed** | Vite transformed 2,051 modules and emitted the production bundle. |
| Frontend npm audit | **Passed: 0 vulnerabilities** | User reported a clean audit after upgrading `react-router-dom` to `7.18.7`. |
| Backend Maven clean verify | **Passed: 16/16** | User ran on JDK 21.0.13.1; 82 main Java files and 7 test files compiled; no tests skipped. |
| Seat concurrency integration tests | **Passed: 2/2** | These ran on H2 in MySQL compatibility mode, not on MySQL 8. |
| Docker Compose config | **Passed** | User reported `docker compose config --quiet` returned success. |
| Local Docker infrastructure | **Healthy** | User reported MySQL 8.4.13, Redis 7.4 and RabbitMQ 4.0 containers healthy. |
| Windows MySQL connectivity | **Passed** | Spring Boot successfully opened a connection to Windows MySQL 8.0.46. |

These are results copied from the user's terminal output in the support conversation. They are not represented as fresh executions by the ZIP-building environment.

## Fixes included in this ZIP

- Upgraded `react-router-dom` to `7.18.7`, matching the version the user installed and verified locally. The existing `react-router-dom` imports and Declarative Mode route structure are retained.
- Added the test-only `DEMO_ACCOUNT_PASSWORD` property to `SeatHoldConcurrencyIntegrationTest` so its application context can seed the local H2 test database without a shell-specific environment variable.
- Added `APP_SEED_ENABLED=true` and a non-production test-only `DEMO_ACCOUNT_PASSWORD` at the backend CI job level so other CI application contexts can initialize demo data consistently.
- Changed CI frontend dependency installation to `npm install` because this ZIP-building environment could not access the npm registry to create a verified lockfile. CI then runs syntax checks, tests, typechecking, production build and `npm audit`.
- Added a dedicated Windows MySQL fresh-start guide and launcher. It targets a new `cinebook_fresh` database instead of the user's legacy `cinebook` database whose Flyway V3/V4 history does not match the current repository.
- Added a PowerShell launcher that selects JDK 21, prompts for database/demo passwords without echoing them, and clears temporary secret environment variables on exit.

## Known database issue and safe resolution

The user's existing Windows MySQL 8.0.46 database `cinebook` contains successful Flyway history rows with these entries:

- V3 script: `V3__waitlist_and_ticket_operations.sql`
- V4 script: `V4__ensure_oauth_identities.sql`

The current repository uses different V3/V4 scripts. Flyway therefore rejects startup with checksum mismatches for versions 3 and 4. The historical V3/V4 script contents were not found in the repository's available Git history. No repair, clean, manual history edit or drop operation has been performed or included.

The new local setup uses a separate empty database, `cinebook_fresh`, so this migration chain can start from V1 and proceed forward through V7. The old `cinebook` database is intentionally left untouched. The fresh Windows MySQL migration run is **not yet verified**; follow `docs/FRESH_START_WINDOWS_MYSQL.md` and inspect `flyway_schema_history` before treating it as complete.

## Checks not yet completed

| Check | Status |
|---|---|
| GitHub Actions CI after these fixes | Pending a push/run on GitHub |
| npm lockfile | Not included; npm registry DNS was unavailable in this environment. Run `npm install` in `frontend` to generate one locally, then commit it. |
| Fresh Windows MySQL V1–V7 migration | Pending; the new `cinebook_fresh` database has not been created/applied by this environment. |
| MySQL 8 database integration/concurrency tests | Pending; current concurrency tests used H2. |
| Docker image builds / full Compose application startup | Not run in this environment. The user verified Compose syntax and infrastructure health only. |
| SMTP delivery and password-reset email end-to-end | Requires working SMTP credentials. |
| Google OAuth live callback | Requires Google OAuth credentials and registered callback URL. |
| Razorpay sandbox payment/refund/webhook | Requires Razorpay test credentials and a reachable webhook endpoint. |
| AI provider live calls | Requires provider credentials. |
| Browser end-to-end / accessibility / load testing | Not run; no performance metrics are claimed. |

## Commands

```powershell
# Frontend (Node.js 22.x)
cd frontend
npm install
npm run check
npm test
npm run typecheck
npm run build
npm audit

# Backend (JDK 21 + Maven 3.9+)
cd ..
mvn -B -f backend/pom.xml clean verify

# Windows MySQL fresh start (after creating cinebook_fresh and its app user)
.\scripts\Start-Backend-WindowsMySQL.ps1
```

No claim is made that all master-prompt functionality is complete, that the old `cinebook` database is migration-compatible, or that external integrations have been live-tested.
