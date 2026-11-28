# Fresh local start — Windows MySQL 8

This guide deliberately uses a **new database named `cinebook_fresh`**. It does not modify or repair an older `cinebook` database.

## Why a separate database is required

The previously used Windows MySQL database `cinebook` contains a Flyway history that does not match this repository's V3/V4 migrations. Flyway reported checksum mismatches for versions 3 and 4. Do not run `flyway repair`, `flyway clean`, delete `flyway_schema_history`, or drop the old database to get around that mismatch. Keep the old database intact unless you have separately backed it up and intentionally decided to retire it.

A fresh empty database gives the repository's migration chain (V1 through V7) a clean starting point. This ZIP does not claim to migrate the legacy `cinebook` database automatically.

## 1. Prerequisites

- Windows MySQL 8 service running on `localhost:3306`.
- Eclipse Temurin JDK 21 installed (the launcher looks under `C:\Program Files\Eclipse Adoptium\jdk-21*`).
- Maven 3.9+ on `PATH`.
- Node.js 22.x and npm 10+ for the frontend.

Check MySQL:

```powershell
Get-Service MySQL80
Test-NetConnection localhost -Port 3306
```

## 2. Create a separate empty database and app user

Connect as your MySQL administrator. Do not put your administrator password in this repository.

```powershell
& 'D:\MYSQL\bin\mysql.exe' -u root -p
```

At the `mysql>` prompt, create a new database and a dedicated application user. Replace the password placeholder with a new long random password of your own; do not reuse the root password.

```sql
CREATE DATABASE IF NOT EXISTS cinebook_fresh
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

CREATE USER IF NOT EXISTS 'cinebook_fresh_app'@'localhost'
  IDENTIFIED BY 'REPLACE_WITH_A_UNIQUE_LOCAL_PASSWORD';

ALTER USER 'cinebook_fresh_app'@'localhost'
  IDENTIFIED BY 'REPLACE_WITH_THE_SAME_UNIQUE_LOCAL_PASSWORD';

GRANT ALL PRIVILEGES ON cinebook_fresh.*
  TO 'cinebook_fresh_app'@'localhost';

SHOW GRANTS FOR 'cinebook_fresh_app'@'localhost';
```

Exit MySQL with `exit;`. The app user should have privileges only on `cinebook_fresh.*`.

## 3. Start the backend

From the extracted repository root:

```powershell
.\scripts\Start-Backend-WindowsMySQL.ps1
```

The script:

- Selects JDK 21 for this PowerShell process and confirms Maven is using it.
- Uses `localhost:3306/cinebook_fresh` and the dedicated `cinebook_fresh_app` user.
- Prompts for the database password and a local demo-account password without echoing either value.
- Enables local demo seeding and the development payment simulator.
- Disables optional Redis/RabbitMQ integrations for this direct Windows-MySQL run.
- Removes the temporary password/JWT environment variables when the script exits.

On first startup, Flyway should apply V1–V7 to the empty database. Hibernate then validates the mapped schema. With demo seeding enabled, the development seed adds sample accounts, movies, theatres, showtimes and coupons. This is local development data only.

## 4. Verify migration history

Open a second PowerShell window and inspect the new database:

```powershell
& 'D:\MYSQL\bin\mysql.exe' -u root -p -D cinebook_fresh -e "SELECT installed_rank, version, description, script, success FROM flyway_schema_history ORDER BY installed_rank;"
```

Expected: successful rows for versions 1 through 7. Also check the tables:

```powershell
& 'D:\MYSQL\bin\mysql.exe' -u root -p -D cinebook_fresh -e "SHOW TABLES;"
```

Do not copy or manually edit rows from the old database's `flyway_schema_history` table.

## 5. Start the frontend

In a separate PowerShell window:

```powershell
cd .\frontend
npm install
npm run dev
```

Open `http://localhost:5173`. The frontend proxies API requests to the backend at `http://localhost:8080`.

## 6. Verification commands

Run the backend tests with JDK 21:

```powershell
mvn -B -f backend/pom.xml clean verify
```

Run frontend checks:

```powershell
cd frontend
npm run check
npm test
npm run typecheck
npm run build
npm audit
```

The CI workflow supplies a test-only `DEMO_ACCOUNT_PASSWORD` to the backend job, and the seat-concurrency integration test declares its own test property. No real credentials are required for CI.

## 7. Important safety notes

- The old `cinebook` database is intentionally left untouched.
- Do not run `scripts/reset-local-cinebook-db.sql` against any database containing data you want to keep.
- Do not commit `.env`, database passwords, JWT secrets, SMTP credentials, Google OAuth secrets, AI keys or Razorpay credentials.
- The development payment simulator does not move real money.
- Live Google OAuth, SMTP, AI-provider and Razorpay integrations still require their own credentials and must be tested separately.
