# CineBook AI — feature implementation and verification checklist

**Snapshot:** 2026-11-29. `[x]` means implemented in source and checked at the stated level; `[~]` means partial or awaiting runtime verification; `[ ]` means not implemented.

## Customer application

- [x] Email/password registration and login; password hashing and role defaults exist in source.
- [x] Short-lived access JWT and rotating HttpOnly refresh-cookie flow exist in source.
- [~] Google OIDC flow exists; requires a live callback test with Google credentials.
- [~] Production email verification exists; requires SMTP configuration and end-to-end delivery testing.
- [x] Password-reset request and confirm endpoints, hashed one-time token model, 30-minute expiry, generic response, prior-token invalidation and refresh-session revocation are implemented.
- [~] Password-reset React page and login link are implemented; source tests passed, and user reported a successful frontend typecheck/build, but SMTP/MySQL end-to-end reset is unverified.
- [x] Public movie catalogue, search/filter/pagination, movie detail, theatre and showtime discovery are connected to backend APIs.
- [x] Showtime seat inventory and interactive customer seat selection exist.
- [x] MySQL-backed temporary seat holds, expiration and booking confirmation logic exist in source.
- [~] Razorpay order/signature/webhook/refund code exists; live sandbox flow and out-of-order/duplicate scenarios still need execution.
- [x] Booking history and ticket-detail APIs exist.
- [~] Cancellation/refund handling exists in source; full UI and gateway reconciliation are not completely verified.
- [ ] Downloadable ticket with unique QR code and authenticated QR validation.
- [~] Notification persistence and basic list/read endpoints exist; complete customer notification-centre journey is not verified.

## Theatre partner workspace

- [~] Partner role and ownership-scoped showtime read endpoint exist.
- [ ] Partner onboarding, registration and approval workflow.
- [ ] Theatre create/edit and ownership-scoped management APIs/UI.
- [ ] Screen management and configurable seat-layout creation/editing.
- [ ] Seat category/pricing management.
- [ ] Showtime scheduling, editing, cancellation and movie mapping.
- [ ] Inventory management and partner booking/revenue reports.
- [ ] Partner profile and notification workflows.

## Administrator workspace

- [x] Role changes and movie visibility controls exist; role changes are audited.
- [x] Recent audit-event listing exists.
- [ ] Full customer and partner lifecycle management/approval.
- [ ] Full movie, theatre, screen and showtime CRUD.
- [ ] Coupon administration UI/workflows.
- [ ] Payment/refund operations and reconciliation console.
- [ ] Review moderation and role/permission administration.
- [ ] Comprehensive security monitoring and administrative reports.

## AI functionality

- [x] Optional live-catalogue discovery assistant exists; it does not claim to book seats.
- [x] Spring AI default host/path composition corrected in app and deployment examples.
- [ ] Historical preference-based recommendation engine with explainability.
- [ ] Review sentiment analysis.
- [ ] Historical occupancy analysis and demand forecasting.
- [ ] Revenue forecasting/analytics.
- [~] Missing-key/provider-failure behavior is coded; provider timeout, malformed response and rate-limit cases need automated/provider tests.

## Security, database and infrastructure

- [x] BCrypt password hashing, JWT validation, refresh-token rotation/revocation, role enforcement and browser-origin checks exist.
- [x] Password-reset token hashing, one-time consumption and refresh-session revocation are implemented.
- [~] Authentication/reset rate limiting is process-local, not distributed across instances.
- [x] Booking/seat inventory is MySQL-authoritative in the existing design; Redis is not treated as the booking source of truth.
- [x] Repository Flyway migrations V1–V6 were preserved; additive V7 password-reset migration is present.
- [~] The old Windows MySQL `cinebook` database has an incompatible V3/V4 history. A separate `cinebook_fresh` setup is documented; apply V1–V7 there and verify before declaring migration completion.
- [~] Redis/RabbitMQ and Docker configuration exist; Compose syntax and infrastructure health were checked by the user, but application image builds/full Compose startup are pending.
- [~] `.env.example` files contain placeholders; no real local `.env` is included. Generate `frontend/package-lock.json` locally with `npm install` and commit it when registry access is available.
- [x] CI config now supplies a test-only seed password to backend tests and includes frontend typecheck/build/audit steps; the updated workflow still needs a new GitHub Actions run.

## Verification summary

- [x] Frontend Node tests: 9/9 passed (user-reported).
- [x] Frontend proxy JavaScript syntax checks passed (user-reported).
- [x] Frontend TypeScript typecheck and Vite production build passed after React Router 7.18.7 upgrade (user-reported).
- [x] `npm audit`: 0 vulnerabilities after React Router 7.18.7 upgrade (user-reported).
- [x] Backend Maven `clean verify`: 16/16 tests passed on JDK 21 (user-reported).
- [x] Docker Compose config validation and MySQL/Redis/RabbitMQ health passed (user-reported).
- [~] GitHub Actions after the test-seed fix (pending a new run).
- [ ] Fresh Windows MySQL V1–V7 migrations and MySQL integration/concurrency suite.
- [ ] SMTP, Google OAuth, Razorpay sandbox, live AI provider, browser E2E and JMeter load test.

Do not move `[~]` or `[ ]` items to `[x]` without running the verification appropriate to that feature. See `VERIFICATION_REPORT.md` and `FRESH_START_WINDOWS_MYSQL.md` for details.
