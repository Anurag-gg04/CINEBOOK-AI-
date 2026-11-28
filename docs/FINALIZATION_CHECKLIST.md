# CineBook AI — feature implementation and verification checklist

**Snapshot:** 2026-11-29. Status describes the uploaded repository plus changes in this delivery. `[x]` means implemented in source and checked at the stated level; `[~]` means partial or awaiting runtime verification; `[ ]` means not implemented.

## Customer application

- [x] Email/password registration and login; password hashing and role defaults exist in source.
- [x] Short-lived access JWT and rotating HttpOnly refresh-cookie flow exist in source.
- [~] Google OIDC flow exists; requires a live callback test with Google credentials.
- [~] Production email verification exists; requires SMTP configuration and an end-to-end delivery test.
- [x] Password-reset request and confirm endpoints, hashed one-time token model, 30-minute expiry, generic response, prior-token invalidation and refresh-session revocation added in this delivery.
- [~] Password-reset React page and login link added; frontend source wiring test passes, but full TypeScript build and live SMTP/MySQL flow are not verified.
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
- [x] Password-reset token hashing, one-time consumption and refresh-session revocation added.
- [~] Authentication/reset rate limiting is process-local, not distributed across instances.
- [x] Booking/seat inventory is MySQL-authoritative in the existing design; Redis is not treated as the booking source of truth.
- [x] Flyway history V1–V6 preserved; V7 password-reset migration added.
- [ ] Apply V7 to a disposable MySQL 8 database and verify both clean install and upgrade from V6.
- [~] Redis/RabbitMQ and Docker configuration exist; real Compose config, container builds and service health still need testing.
- [~] Environment examples exclude production credentials; generate and commit the frontend npm lockfile after a successful npm install.
- [ ] Verify backups/restore, monitoring/alerting, TLS/HSTS, request limits and payment reconciliation before public deployment.

## Verification executed for this snapshot

- [x] Frontend Node tests: 9/9 passed.
- [x] Vercel proxy JavaScript syntax check passed.
- [x] Repository static verifier: 342 assertions, 0 failures.
- [x] Local/production Compose and Spring YAML parsed: 4/4.
- [ ] Frontend full typecheck and production build (blocked: npm dependencies unavailable in this environment).
- [ ] Backend Maven compilation and JUnit execution (blocked: Maven unavailable; includes four new password-reset tests).
- [ ] Docker image builds and actual Compose validation (blocked: Docker unavailable).
- [ ] MySQL migration/integration/concurrency suite (no MySQL service available).
- [ ] Live Google OAuth, SMTP reset delivery, Razorpay sandbox, AI provider, browser E2E and JMeter load run.

Do not move a `[~]` or `[ ]` item to `[x]` without running the verification appropriate to that feature. The definitive check commands and detailed limitations are in `VERIFICATION_REPORT.md`.
