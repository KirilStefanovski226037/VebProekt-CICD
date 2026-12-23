# VebProekt: Containerization & Orchestration Documentation

**Course:** Continuous Integration and Continuous Delivery (CI/CD)
**Original project:** [TheeOliver/VebProekt](https://github.com/TheeOliver/VebProekt)
**This repository:** a private fork. It adds security fixes, Dockerfiles for every component and a Docker Compose setup.

---

## 1. What the project is

VebProekt is a web app for **configuring evaluations of Large Language Model (LLM) answers**.
An evaluator uses it to build a *workspace*: an ordered set of evaluation **metrics** (accuracy, clarity, empathy, bias, harm, reasoning, ...), each with a rating scale (`0_1` = binary, `1_5` = 1–5 scale).

The main features:

* Load one of the predefined **configurations** (`default1`, `default2`, `default3`) or an existing workspace as a starting point.
* Drag & drop metrics to choose which ones are used and in what order, and pick each metric's scale.
* Create **custom metrics** and delete them.
* Save the result as a named **workspace**.

The app has three parts:

| Component | Technology | Responsibility |
|-----------|-----------|----------------|
| Database  | PostgreSQL 17 | Stores metrics, configurations, workspaces and their metric assignments |
| Backend   | Java 21, Spring Boot 3.5 (Web, Data JPA, Validation, Actuator) | REST API, business logic, seeds the default metrics and configurations at startup |
| Frontend  | React 18, Bootstrap 5, react-beautiful-dnd, built with Vite and served by nginx | Single-page UI for building workspaces |

### REST API (served under `/api` through the proxy)

| Method | Path | Description |
|--------|------|-------------|
| GET  | `/metric` | List all metrics |
| POST | `/metric` | Create a custom metric `{ "name": "..." }` |
| POST | `/metric/delete/{id}` | Delete a **custom** metric |
| GET  | `/configuration` | List predefined configurations |
| POST | `/configuration?name=...` | Create a configuration |
| GET  | `/configuration/metric/{id}` | Metrics and scales of a configuration |
| GET  | `/workspace` | List workspaces |
| POST | `/workspace` | Create a workspace `{ workspaceName, ids[], types[], positions[] }` |
| GET  | `/workspace/metric/{id}` | Metrics and scales of a workspace |
| POST | `/workspace/delete/{id}` | Delete a workspace |

---

## 2. Technologies used and why

| Technology | Used for | Why |
|-----------|----------|-----|
| **Docker** | Packaging each component as an image | Every component runs the same way on any machine, without installing Java, Node or PostgreSQL locally. An image is the artifact a CI/CD pipeline builds, tests and deploys. |
| **Multi-stage Dockerfiles** | Backend and frontend images | Build tools (Maven, JDK, Node, npm) stay in the build stage. The final image contains only the runtime, which makes it much smaller and leaves less to attack. |
| **Docker Compose** | Orchestrating the three containers | One declarative file describes the services, networks, volumes, start-up order, health checks and configuration. `docker compose up` starts everything. |
| **PostgreSQL 17 (alpine)** | Database | The database the original project already used. The alpine variant is small and up to date. |
| **Eclipse Temurin 21 JRE (alpine)** | Backend runtime | Java 21 is an LTS release that still gets security updates. The original project targeted Java 24, a non-LTS release that is already end-of-life. A JRE is enough to run the app, so no JDK ships in the final image. |
| **Maven** | Building the backend | The project's existing build tool. Dependencies are downloaded in their own cached Docker layer. |
| **Vite** | Building the frontend | Replaces Create React App (`react-scripts`). CRA is deprecated and no longer maintained, and it pulled in 42 known-vulnerable packages that can't be fixed. |
| **nginx (unprivileged image)** | Serving the frontend and reverse-proxying the API | Serves static files fast, adds security headers, and proxies `/api/*` to the backend. The browser only talks to one origin, so the backend and database are never exposed. The `nginx-unprivileged` image runs as a non-root user. |
| **Spring Boot Actuator** | `/actuator/health` endpoint | Used by Docker health checks so dependent services only start once the backend is actually ready. |
| **Bean Validation (Jakarta)** | Input validation on API payloads | Rejects malformed or oversized input before it reaches the database. |

---

## 3. Architecture

```
                 Host machine
                 ─────────────
   Browser ──► http://localhost:3000
                     │
┌────────────────────┼──────────────── docker compose project "vebproekt" ───────────────┐
│                    ▼                                                                    │
│   ┌───────────────────────────┐   frontend-net   ┌──────────────────────────┐          │
│   │ frontend (nginx :8080)    │ ───────────────► │ backend (Spring :8080)   │          │
│   │ • serves React build      │   /api/* proxy   │ • REST API               │          │
│   │ • security headers        │                  │ • JPA / Hibernate        │          │
│   │ • blocks /api/actuator    │                  │ • runs as user "spring"  │          │
│   └───────────────────────────┘                  └────────────┬─────────────┘          │
│        published: 3000→8080                                    │ backend-net (internal) │
│                                                                ▼                        │
│                                                  ┌──────────────────────────┐          │
│                                                  │ db (PostgreSQL :5432)    │          │
│                                                  │ • volume: pgdata         │          │
│                                                  │ • app user = no superuser│          │
│                                                  └──────────────────────────┘          │
└─────────────────────────────────────────────────────────────────────────────────────────┘
```

* Only the **frontend** publishes a port to the host.
* The **backend** sits on both networks. It is reachable from nginx but not from the host.
* The **database** sits only on `backend-net`, which is marked `internal: true`. Only the backend can reach it, and it has no outbound internet access.

### Repository layout

```
.
├── backend/                 Spring Boot service
│   ├── Dockerfile
│   ├── .dockerignore
│   ├── pom.xml, mvnw, .mvn/
│   └── src/
├── frontend/                React single-page app
│   ├── Dockerfile
│   ├── .dockerignore
│   ├── nginx.conf           nginx site config (static files + /api proxy + headers)
│   ├── vite.config.js
│   ├── index.html
│   └── src/
├── db/                      PostgreSQL image
│   ├── Dockerfile
│   └── initdb/01-create-app-user.sh
├── docker-compose.yml       orchestration of all three services
├── .env.example             template for secrets/configuration (copy to .env)
└── DOCUMENTATION.md         this file
```

The original repo had the backend at the root and the frontend in a subfolder. The backend now has its own `backend/` folder, so each of the three components is a self-contained build context with its own Dockerfile. This layout also suits a CI pipeline that builds and tests each component separately.

---

## 4. Security vulnerabilities found and fixed

| # | Vulnerability in the original project | Risk | Fix |
|---|---------------------------------------|------|-----|
| 1 | **Hard-coded database credentials** (`core` / `core`) committed in `application-prod.properties` and `docker-compose.yml` | Anyone with repo access knows the DB password. Weak, guessable credentials. | All credentials come from environment variables. They live in a git-ignored `.env` file, and `.env.example` is committed as a template. |
| 2 | **Database port published to the host** (`15432:5432`) | The DB can be reached from outside the Docker network, which allows brute-forcing the weak password. | The `ports:` mapping is removed. The DB is only on an internal Docker network that the backend can reach. |
| 3 | **Application connected as the PostgreSQL superuser** | An SQL-injection or app compromise would mean full control of the database server. | A new init script (`db/initdb/01-create-app-user.sh`) creates a separate **non-superuser** role (`APP_DB_USER`). It can only connect to and create objects in its own database. The superuser is used only for administration. |
| 4 | **Vulnerable frontend dependencies**: `npm audit` reported **1 critical, 20+ high** severity issues (cross-spawn, form-data, nth-check, postcss, webpack-dev-server, ...), all through the abandoned `react-scripts` | Known CVEs in the toolchain and dev server (ReDoS, source-code exposure through the dev server, prototype pollution). | Migrated from Create React App to **Vite**. Removed unused packages (`axios`, `web-vitals`, testing libraries for a placeholder test). **`npm audit` now reports 0 vulnerabilities.** |
| 5 | **Outdated backend runtime/framework**: Spring Boot 3.4.5 and Java 24 (non-LTS, end-of-life) | Missing security patches in Spring/Tomcat/Jackson, and a JVM with no updates. | Upgraded to **Spring Boot 3.5.16** (latest patch) and **Java 21 LTS**. |
| 6 | **No input validation**: any string, of any length, accepted as a metric/workspace name. `ids`, `types` and `positions` lists of different lengths caused `IndexOutOfBoundsException` (HTTP 500). | Stored garbage or HTML in the DB, crashes, and partially created workspaces. | Added Bean Validation (`@NotBlank`, `@Size`, `@Pattern`, element constraints, and a same-length check) with `@Valid`. Workspace creation is now `@Transactional` (all-or-nothing). |
| 7 | **Information leakage in errors**: unhandled exceptions returned Spring's default error page or JSON. JPA entities were returned directly from the API. | Stack traces and internal class or SQL details reveal implementation details to attackers. Returning entities can expose internal fields. | Added a global `@RestControllerAdvice` that maps errors to clean `400/403/404/500` JSON responses and logs details only on the server. Set `server.error.include-stacktrace=never` and related options. The API now returns DTOs instead of entities. |
| 8 | **Anyone could delete the built-in metrics** that the predefined configurations depend on | Data integrity and availability: deleting a default metric breaks configurations or causes FK errors. | `POST /metric/delete/{id}` now returns **403** for `Default` metrics. Only `Custom` metrics can be deleted. |
| 9 | **SQL logging enabled in production** (`spring.jpa.show-sql=true`) | Queries and data end up in logs. | Disabled. `open-in-view` is also disabled. |
| 10 | **Overly permissive / hard-coded CORS** (`allowedHeaders("*")`, PUT/DELETE allowed, origin hard-coded) | A wider attack surface than needed. | Allowed origins are configurable through `CORS_ALLOWED_ORIGINS`. Only the methods (GET/POST) and headers (Content-Type) the app actually uses are allowed. In Docker the frontend and API share one origin through nginx, so CORS isn't needed at all. |
| 11 | **Hard-coded `http://localhost:8080` in the frontend** | The frontend only worked on a developer machine and needed the backend exposed to the browser. | All API calls use a relative `/api` base (`src/config.js`), which nginx proxies to the backend. |
| 12 | **Dead / dangerous code**: an unused `DatabaseCleaner` component that TRUNCATEs tables, an unused Thymeleaf template and dependency, and an unrelated `init.sql` schema from another project | Unused code that can destroy data. Unnecessary dependencies and attack surface. | Removed. Hibernate (`ddl-auto=update`) creates the schema the app actually uses. |
| 13 | **Containers running as root, no hardening** | A container escape or RCE gets root privileges. | Backend runs as user `spring`, and frontend uses `nginx-unprivileged` (uid 101). Compose adds `read_only` root filesystems, `cap_drop: ALL` and `no-new-privileges`. |
| 14 | **Missing HTTP security headers, version disclosure** | Clickjacking, MIME sniffing and XSS impact. The nginx version is visible. | nginx sends `Content-Security-Policy`, `X-Frame-Options: DENY`, `X-Content-Type-Options`, `Referrer-Policy` and `Permissions-Policy`. `server_tokens off`. Request bodies are limited to 1 MB. |
| 15 | **Actuator could leak operational info** | Internal endpoints reachable from outside. | Only `health` is exposed, without details, and nginx returns 404 for `/api/actuator/**`, so it is only reachable inside the container for the health check. Source maps are not shipped in the production build. |

**Known limitation (out of scope):** the application has **no authentication or authorization**. Any user who can reach the site can create and delete workspaces and custom metrics. Adding Spring Security with a login (or an identity provider such as Keycloak) would be the next step. It would need UI and design changes that go beyond containerizing the project.

---

## 5. Dockerization of each component

### 5.1 Database: `db/Dockerfile`

```dockerfile
FROM postgres:17-alpine
COPY initdb/ /docker-entrypoint-initdb.d/
HEALTHCHECK ... CMD pg_isready -U "$POSTGRES_USER" -d "$POSTGRES_DB"
```

* **Base image:** the official PostgreSQL 17 image on Alpine (small, patched regularly).
* **Init script:** the official image runs every script in `/docker-entrypoint-initdb.d/` **once**, when the data volume is empty. `01-create-app-user.sh` creates the least-privileged application role from the `APP_DB_USER` / `APP_DB_PASSWORD` environment variables. Passwords are passed as psql variables (`:'app_password'`) so they are quoted correctly.
* **Health check:** `pg_isready` reports when the DB accepts connections. Compose uses it to delay the backend until the DB is ready.
* **Persistence:** the data directory is a named volume (`pgdata`), so data survives container re-creation.

### 5.2 Backend: `backend/Dockerfile` (multi-stage)

**Stage 1 (`build`, `maven:3.9-eclipse-temurin-21-alpine`):**
1. Copy only `pom.xml` and run `mvn dependency:go-offline`. Docker caches this layer, so dependencies are re-downloaded only when `pom.xml` changes. Code-only changes rebuild in seconds.
2. Copy `src/` and run `mvn package -DskipTests` to produce the executable Spring Boot jar.
   Tests are skipped here because the `contextLoads` test needs a running PostgreSQL. In a CI pipeline they run as a separate step against a database service container.

**Stage 2 (runtime, `eclipse-temurin:21-jre-alpine`):**
1. Create the unprivileged `spring` user and switch to it (`USER spring`).
2. Copy **only the jar** from the build stage. Maven, the JDK and the source code are not in the final image.
3. `JAVA_OPTS=-XX:MaxRAMPercentage=75` makes the JVM respect the container's memory limit.
4. `HEALTHCHECK` calls `/actuator/health` and expects `"UP"`. That only happens when Spring has started and the DB connection works.
5. `ENTRYPOINT` uses `exec`, so Java runs as PID 1 and receives `SIGTERM` for graceful shutdown on `docker compose down`.

Configuration is injected at runtime with environment variables (`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `CORS_ALLOWED_ORIGINS`). The same image therefore works in every environment, following the 12-factor principle of building once and deploying anywhere.

### 5.3 Frontend: `frontend/Dockerfile` (multi-stage)

**Stage 1 (`build`, `node:22-alpine`):**
1. Copy `package.json` + `package-lock.json` and run `npm ci`. This installs the exact locked versions for reproducible builds, and the layer is cached until dependencies change.
2. Copy the sources and run `npm run build` (Vite) to produce the static `build/` folder.

**Stage 2 (runtime, `nginxinc/nginx-unprivileged:1.29-alpine`):**
1. Copy the custom `nginx.conf` and the static build. Node.js and `node_modules` are not in the final image.
2. nginx runs as a non-root user and listens on port 8080.

`frontend/nginx.conf` does four jobs:
* serves the React app and falls back to `index.html` for client-side routes,
* **reverse-proxies `/api/*` to `http://backend:8080/`**, using Docker's internal DNS name for the backend service,
* adds the security headers and blocks `/api/actuator`,
* exposes `/healthz` for the container health check and sets long cache headers for fingerprinted assets.

### 5.4 `.dockerignore` files

Each component has a `.dockerignore` that excludes `node_modules/`, `build/`, `target/`, IDE files and `.env`. This keeps the build context small, speeds up builds, and stops local secrets or artifacts from being copied into an image.

---

## 6. Orchestration with Docker Compose

`docker-compose.yml` defines the whole system:

| Feature | How it's used | Why |
|---------|---------------|-----|
| **3 services** (`db`, `backend`, `frontend`) | Each built from its own folder (`build: ./db` etc.) and tagged `vebproekt-*:latest` | One command builds and runs everything. |
| **`depends_on` + `condition: service_healthy`** | backend waits for a healthy db, and frontend waits for a healthy backend | Prevents connection errors at startup. Plain `depends_on` only waits for the container to *start*, not for it to be *ready*. |
| **Health checks** | `pg_isready`, `/actuator/health`, `/healthz` | `docker compose ps` shows real status, and the start-up order is correct. |
| **Two networks** | `frontend-net` (frontend ↔ backend), `backend-net` (backend ↔ db, `internal: true`) | Network segmentation: the frontend can't reach the DB directly, and the DB tier has no internet access. |
| **Single published port** | `${FRONTEND_PORT:-3000}:8080` on the frontend only | Smallest possible exposure. Everything else is internal. |
| **Named volume** `pgdata` | Mounted at `/var/lib/postgresql/data` | Database data persists across restarts and rebuilds. |
| **Environment from `.env`** | `${POSTGRES_PASSWORD}`, `${APP_DB_USER}`, ... | Secrets stay out of the repo. Each environment (dev, test, prod) gets its own `.env`. |
| **`restart: unless-stopped`** | All services | Automatic recovery if a container crashes or the Docker host reboots. |
| **Hardening** | `read_only: true` + `tmpfs: /tmp`, `cap_drop: [ALL]`, `no-new-privileges` | Limits what an attacker can do inside a compromised container. |

### Configuration variables (`.env`)

| Variable | Purpose |
|----------|---------|
| `POSTGRES_DB` | Database name |
| `POSTGRES_USER` / `POSTGRES_PASSWORD` | PostgreSQL superuser (administration only) |
| `APP_DB_USER` / `APP_DB_PASSWORD` | Least-privileged user the backend connects with |
| `FRONTEND_PORT` | Host port for the web app (default 3000) |
| `CORS_ALLOWED_ORIGINS` | Origins allowed to call the API directly (only for local dev without the proxy) |

---

## 7. How to run

**Prerequisites:** Docker Engine with the Compose plugin (Docker Desktop on Windows/macOS).

```bash
git clone https://github.com/KirilStefanovski226037/VebProekt-CICD.git
cd VebProekt-CICD

# 1. Create your environment file and set strong passwords
cp .env.example .env
#    (edit .env, or generate random passwords, e.g. `openssl rand -hex 16`)

# 2. Build the images and start all services in the background
docker compose up -d --build

# 3. Check that all three containers are healthy
docker compose ps

# 4. Open the app
#    http://localhost:3000
```

Useful commands:

```bash
docker compose logs -f backend     # follow backend logs
docker compose down                # stop and remove containers (data is kept)
docker compose down -v             # also delete the database volume (fresh start)
docker compose build frontend      # rebuild a single service
```

> The DB init script runs only when the `pgdata` volume is created. If you change `APP_DB_USER`/`APP_DB_PASSWORD` after the first start, run `docker compose down -v` to re-initialise the database.

### Local development without Docker (optional)

* Backend: start a PostgreSQL instance, export `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER` and `DB_PASSWORD`, then run `./mvnw spring-boot:run` in `backend/`.
* Frontend: run `npm install` and then `npm run dev` in `frontend/`. The Vite dev server (port 3000) proxies `/api` to `http://localhost:8080`, the same way nginx does in Docker.

---

## 8. Verification

After `docker compose up -d --build`, all three containers report **healthy**:

```
NAME                   SERVICE    STATUS                    PORTS
vebproekt-backend-1    backend    Up (healthy)              8080/tcp
vebproekt-db-1         db         Up (healthy)              5432/tcp
vebproekt-frontend-1   frontend   Up (healthy)              0.0.0.0:3000->8080/tcp
```

Checks performed against `http://localhost:3000`:

| Check | Result |
|-------|--------|
| `GET /` (React app) | 200, with CSP / X-Frame-Options headers present |
| `GET /api/configuration`, `GET /api/metric` | Seeded default data returned through the nginx proxy |
| `POST /api/metric {"name":"helpfulness"}` | 200, custom metric created |
| `POST /api/metric {"name":"<script>alert(1)</script>"}` | **400** `{"error":"Invalid request"}` |
| `POST /api/metric/delete/1` (a default metric) | **403** `{"error":"Default metrics cannot be deleted"}` |
| `POST /api/workspace` with mismatched list lengths | **400** (previously a 500 with a stack trace) |
| `POST /api/workspace` with a non-existent metric id | **404**, nothing persisted (transaction rolled back) |
| `GET /api/workspace/metric/abc` | **400** |
| `GET /api/actuator/health` from outside | **404** (blocked by nginx) |
| Backend on host port 8080 / DB on host port 15432 | Not reachable (not published) |
| DB table owner / role used by the app | `evaluation_app`, `rolsuper = false` |
| User inside the backend container | `uid=100(spring)`, not root |
| `npm audit` (frontend) | **0 vulnerabilities** (was 42, incl. 1 critical) |

---

## 9. How this fits into CI/CD / next steps

With every component containerized, a CI/CD pipeline (for example GitHub Actions) only has to automate these same commands:

1. **CI, on every push or pull request:** build the backend with Maven and run the tests against a PostgreSQL service container. Build the frontend with `npm ci && npm run build` and run `npm audit`. Build all three Docker images and scan them (e.g. Trivy).
2. **CD, on merge to `main`:** tag the images with the commit SHA and push them to a registry (GitHub Container Registry / Docker Hub). Deploy them with `docker compose pull && docker compose up -d` on a server, or with Kubernetes manifests that mirror the compose file.
3. **Further hardening:** add authentication (Spring Security), move secrets from `.env` to Docker/Kubernetes secrets, add TLS termination in nginx, and replace `ddl-auto=update` with versioned migrations (Flyway).
