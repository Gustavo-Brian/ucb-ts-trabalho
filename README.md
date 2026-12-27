# UCB Employee Manager

A Portuguese-language employee directory. Administrators can register, edit and deactivate employees. The project demonstrates how to verify a change across React, Spring Boot and MySQL using the browser and the API.

**Regression to try.** Create an active employee with badge number `000742`, change the job title and deactivate the record. Reload the page. The title and leading zeros should survive, the status should read **Inativo** and the deactivation button should be disabled. [The browser test](gerenciador-funcionarios/frontend/frontend/robot-tests/employee.robot) reads the API after each reload to check the stored values.

![Employee directory with four active employees and one inactive employee, using synthetic records](docs/employee-directory.png)

## Project Background

This employee directory was a group assignment for **Teste de Software** at Universidade Católica de Brasília (UCB). The [original academic report](documenta%C3%A7%C3%A3o.pdf) credits **Gustavo Brian Maciel Rodrigues Portela**, **John Robert Campos de Lima Monteiro** and **Gustavo Camargo da Silva**. The December 2026 portfolio revision aligned the `ativo` field across React and Spring Boot, protected administrator registration, introduced Flyway migrations and added tests that verify saved changes after a reload.

The report records the original design and experiments. Use the instructions below for the current revision. Never reuse historical lab addresses, accounts or recorded sessions. This is a local demonstration for synthetic data. No new license is granted.

## Run locally

Use Bash on Linux with JDK 21 (Java 17 bytecode), Node.js 24.24.0 with npm, OpenSSL, and a local MySQL 8.4 server with its command-line client. Builds download dependencies from Maven Central and npm. The Maven wrapper pins 3.9.12. Start each command block from the repository root unless stated otherwise.

```bash
git clone https://github.com/Gustavo-Brian/ucb-ts-trabalho.git
cd ucb-ts-trabalho
export BACK=gerenciador-funcionarios/backend
export FRONT=gerenciador-funcionarios/frontend/frontend
(cd "$BACK" && ./mvnw -B -ntp clean package)
(cd "$FRONT" && npm ci --ignore-scripts && npm run build)
```

### 1. Prepare a fresh local database

Keep the historical schema separate. The earlier configuration could recreate tables at startup. This revision starts from an empty schema and never imports old data automatically. The following one-time example assumes a local MySQL administrator accessible via `mysql -u root -p`. Use an isolated server with unused names. Keep generated values in a private password manager for reuse across restarts.

```bash
export DB_PORT=3306 DB_NAME=staff DB_USER=staff
export DB_PASSWORD=$(openssl rand -hex 24)
export JWT_SECRET=$(openssl rand -base64 32)
export BOOTSTRAP_KEY=$(openssl rand -hex 24)
mysql -u root -p <<SQL
CREATE DATABASE staff CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER 'staff'@'127.0.0.1' IDENTIFIED BY '$DB_PASSWORD';
GRANT ALL ON staff.* TO 'staff'@'127.0.0.1';
SQL
```

### 2. Start both processes

In the configured shell, start the API. Flyway applies [V1](gerenciador-funcionarios/backend/src/main/resources/db/migration/V1__staff.sql) and Hibernate validates it. In a second shell at the repository root, start the React preview.

```bash
# Terminal 1
java -jar "$BACK/target/gerenciadorfuncionarios-0.0.1-SNAPSHOT.jar"
```

```bash
# Terminal 2
cd gerenciador-funcionarios/frontend/frontend
npm run preview
```

Open [127.0.0.1:3000](http://127.0.0.1:3000). Vite proxies relative API requests to `127.0.0.1:19132`. Use the same hostname throughout. Only the backend connects to MySQL. The preview server is for local verification.

1. Select **Configurar primeiro acesso**. Enter a new username, password and the private value of `BOOTSTRAP_KEY`. The first account becomes `ROLE_ADMIN_ROOT`. Sign in with the new account.
2. Choose **Novo funcionário**. Enter `Lia Sol`, `Analista` and `000742`. Keep **Ativo** checked. Use **Editar**, then **Inativar** and confirm. Refresh to check the saved state.
3. Use **Novo administrador** to create an ordinary administrator. The current session stays with the root administrator. Use **Sair** to clear the browser session.
4. Stop both processes with Ctrl+C. MySQL retains the records. Unset `BOOTSTRAP_KEY` before restarting the API after enrollment. Restart with the same database credentials to read the existing directory.

### Configuration

The backend reads environment variables at startup. There are no frontend secrets or automatic `.env` imports.

| Variable | Purpose |
| --- | --- |
| `DB_USER`, `DB_PASSWORD` | Required MySQL credentials. The local account owns its schema for migrations. |
| `DB_NAME`, `DB_PORT` | Local schema and TCP port, defaulting to `staff` and `3306` |
| `JWT_SECRET` | Required Base64 encoding of at least 32 random bytes. Changing it invalidates issued sessions. |
| `BOOTSTRAP_KEY` | Private first-account setup key, at least 32 characters. Omit to disable initial enrollment. |
| `TEST_DB_PASSWORD`, `TEST_DB_PORT` | Integration tests only. User and schema `staff_test` on loopback, port 3306 by default. |
| `E2E_PASSWORD`, `CHROME_BIN` | Disposable browser-test password and optional Chrome executable path |

## API contract

Spring generates [OpenAPI 3.1](http://127.0.0.1:19132/v3/api-docs) from the running backend. Keep cookies between requests. Before **each write**, fetch `GET /auth/csrf` and send the returned `token` in `X-XSRF-TOKEN` with the matching cookie. Missing CSRF protection returns 403. Use JSON request bodies.

| Operation | Expected result |
| --- | --- |
| `POST /auth/register` | 201. Send `username` and `password`. First enrollment also needs `X-Setup-Key`. Later registrations require root. |
| `POST /auth/login` | 200 with username and role. Sets an HttpOnly, SameSite=Strict session cookie. Invalid credentials return 401. |
| `GET /auth/me` · `POST /auth/logout` | 200 with the current account · 204 clearing the cookie |
| `GET /api/funcionarios` · `GET /api/funcionarios/{id}` | 200 with a list sorted by name and ID or one record. Either administrator role can read and write employees. |
| `POST /api/funcionarios` | 201 with the stored record, ID and version. Omit `version` when creating. |
| `PUT /api/funcionarios/{id}` | 200. Submit all editable fields, the original `matricula` and latest `version`. Set `ativo` to false to deactivate. |
| `DELETE /api/funcionarios/{id}` | 204. Permanent removal is restricted to root and available only through the API. |

Example creation body:

```json
{"nome":"Lia Sol","cargo":"Analista","matricula":"000742","ativo":true}
```

`matricula` is a unique string of 1–20 digits. Usernames accept 3–40 ASCII letters, digits, dots, hyphens or underscores. Passwords must contain at least 12 characters and fit within 72 UTF-8 bytes. Invalid fields return 400, missing authentication 401, insufficient privileges 403, unknown IDs 404 and duplicate or stale writes 409. Reload before retrying a conflict. Writes to the employee record are transactional. The list is intended for small datasets and has no pagination.

Sessions last 30 minutes. Logout clears the local cookie. An already copied JWT remains valid until expiry or key replacement. This loopback HTTP setup is unsuitable for public deployment or real employee data.

## Verification

The [workflow](.github/workflows/verify.yml) runs on pull requests and pushes to main. Use a disposable MySQL instance for the following checks. Stop the manual servers first. Keep the shell variables from setup. Use Python 3.14, Chrome and a matching ChromeDriver on PATH.

```bash
export TEST_DB_PASSWORD=$(openssl rand -hex 24)
export TEST_DB_PORT="$DB_PORT" DB_NAME=staff_ui
export E2E_PASSWORD=$(openssl rand -hex 24)
export BOOTSTRAP_KEY=$(openssl rand -hex 24)
mysql -u root -p <<SQL
CREATE DATABASE staff_test;
CREATE DATABASE staff_ui;
CREATE USER 'staff_test'@'127.0.0.1' IDENTIFIED BY '$TEST_DB_PASSWORD';
GRANT ALL ON staff_test.* TO 'staff_test'@'127.0.0.1';
GRANT ALL ON staff_ui.* TO 'staff'@'127.0.0.1';
SQL
(cd "$BACK" && ./mvnw -B -ntp -DfailIfNoTests=true clean verify dependency:analyze-duplicate \
  com.github.spotbugs:spotbugs-maven-plugin:4.10.5.0:check -Dspotbugs.threshold=High)
(cd "$FRONT" && npm ci --ignore-scripts && npm audit --audit-level=high && npm run lint && npm test && npm run build)
python3 -m venv .venv
source .venv/bin/activate
python -m pip install --only-binary=:all: -r "$FRONT/robot-tests/requirements.txt"
python -m pip check
bash ci/browser.sh
```

- JUnit and Mockito test authentication and JWT handling. Failsafe starts Spring on a random port and verifies HTTP responses and MySQL rows. See the backend's `target/surefire-reports` and `target/failsafe-reports`.
- Vitest and Testing Library exercise the actual form, table, retry and cancellation behavior.
- Robot Framework and Selenium start from an empty `staff_ui` database. The script runs the built application on ports 3000 and 19132, then stops both processes. It disables Robot reports and automatic failure screenshots to keep session data out of artifacts. The sample rows remain available for inspection. Use a fresh disposable database such as `staff_ui2` with the same grant for another browser run. Restore `DB_NAME=staff` for manual use.
