# 🏥 Allia Care Java

Java/Spring Boot implementation of the Allia Care MVP with RBAC, based on a multi-module Gradle structure similar to `newcode/partner`.

> ✨ Practical backend starter with RBAC, PostgreSQL, Redis caching, async events, and deploy-ready docs.

## 🧭 Quick Navigation

- [🎯 Scope](#scope)
- [🗂️ Repository Design](#repository-design)
- [🛠️ Tech Stack](#tech-stack)
- [🏗️ Architecture Docs](#architecture-docs)
- [📈 Scalability and Readability](#scalability-and-readability)
- [🔐 RBAC Model](#rbac-model)
- [🚀 Local Run Steps](#local-run-steps)
- [🧩 Assumptions](#assumptions)
- [🧪 API Quick Test](#api-quick-test)
- [📘 API Notes and Javadoc](#api-notes-and-javadoc)
- [🔑 OAuth2 Bearer Tokens](#oauth2-bearer-tokens)
- [📊 Observability](#observability)
- [☁️ Deployment Strategy](#deployment-strategy)
- [☸️ Kubernetes Deployment Guide](#kubernetes-deployment-guide)
- [✅ Testing](#testing)
- [🧱 Follow-Up Tasks](#follow-up-tasks)
- [🛡️ Security Notes](#security-notes)

<a id="scope"></a>
## 🎯 Scope

This project delivers the time-boxed backend slice:

- Health endpoint with DB check
- Patients: create, list, get by ID
- Treatment plans: create, update status
- RBAC enforced by role on each endpoint
- Flyway migrations and PostgreSQL
- OpenAPI/Swagger

<a id="repository-design"></a>
## 🗂️ Repository Design

```
allia-care-java/
├── build.gradle                # root aggregator config
├── settings.gradle             # module registry
├── server/                     # Spring Boot app (API, RBAC, domain)
├── common/                     # shared exceptions + error model
├── migration/                  # reserved for advanced DB tooling
├── integration/                # reserved for cross-module tests
├── docker-compose.yml
└── Dockerfile
```

This mirrors the partner-style separation where `server` is the runnable service and shared concerns are isolated in sibling modules.

<a id="tech-stack"></a>
## 🛠️ Tech Stack

- Java 21
- Gradle (multi-module)
- Spring Boot 3 (Web, Validation, Security, JPA, Actuator)
- PostgreSQL 16
- Redis 7 (caching)
- Prometheus (metrics scraping)
- Grafana (metrics dashboards)
- Flyway
- springdoc-openapi
- Docker / Docker Compose

<a id="architecture-docs"></a>
## 🏗️ Architecture Docs

- Architecture design: [`ARCHITECTURE.md`](ARCHITECTURE.md)
- RBAC details: [`RBAC.md`](RBAC.md)
- Auth + async + event strategy: [`AUTH_ASYNC_EVENTS.md`](AUTH_ASYNC_EVENTS.md)
- Scalability and reliability guide: [`SCALABILITY_RELIABILITY.md`](SCALABILITY_RELIABILITY.md)

<a id="scalability-and-readability"></a>
## 📈 Scalability and Readability

### 1) How to scale to 100K patients and 10M refill orders/month

Data and storage:

- Keep PostgreSQL as system of record; add read replicas for heavy read traffic.
- Add targeted indexes for dominant queries (patient lookup, refill status/date, org/user filters).
- Use cursor-based pagination for large lists (avoid deep `OFFSET` scans).
- Partition high-volume refill orders table by month (or month + org) for predictable query and maintenance performance.
- Keep retention policy for historical refill data (archive cold partitions to cheaper storage).

Application and API:

- Split writes and reads in service layer (CQRS-lite): optimize read paths separately from transactional writes.
- Move refill processing to async event flow (Kafka) with idempotent consumers and retry + DLQ.
- Add idempotency keys on refill create/update APIs to prevent duplicates under retries.
- Keep Redis for hot reads (patient summaries, refill counters, permission snapshots) with explicit TTLs.
- Scale stateless API horizontally behind load balancer/autoscaler.

Throughput and reliability:

- Add rate limiting and backpressure on refill endpoints.
- Use bounded thread pools for async tasks; isolate critical flows from non-critical jobs.
- Batch expensive operations (notifications, reconciliation, exports) off request path.
- Add circuit breakers/timeouts for downstream integrations (pharmacy, notification providers).

Observability and operations:

- Track SLOs: p95 latency, error rate, queue lag, consumer lag, DB saturation, cache hit ratio.
- Alert on refill pipeline delay, dead letter growth, and DB connection pool pressure.
- Run regular load tests with production-like cardinality before each major change.

Readability and maintainability guardrails:

- Keep `controller -> service -> dao` boundaries strict; avoid business logic in controllers.
- Keep DTO/entity mapping centralized in mappers; avoid copy-paste conversions.
- Use explicit method names (`createPatient`, `updateTreatmentPlanStatus`) and small service methods.
- Document endpoint contract and assumptions in README + OpenAPI; keep examples runnable.
- Prefer additive migrations and feature flags for large behavior changes.

<a id="rbac-model"></a>
## 🔐 RBAC Model

Authentication: HTTP Basic  
Authorization: method-level `@PreAuthorize` checks.

Roles:

- `DOCTOR`
- `NURSE`
- `PHARMACIST`
- `ADMIN`

Route policy:

- `POST /patients` -> `DOCTOR | NURSE | ADMIN`
- `GET /patients` and `GET /patients/{id}` -> `DOCTOR | NURSE | PHARMACIST | ADMIN`
- `POST /treatment-plans` -> `DOCTOR | ADMIN`
- `PATCH /treatment-plans/{id}/status` -> `DOCTOR | NURSE | ADMIN`
- `GET /health` -> public

<a id="local-run-steps"></a>
## 🚀 Local Run Steps

### 1) Prepare environment

```bash
cp .env.example .env
```

Then update `.env` with real local values.

### 2) Verify prerequisites

- Java 21 available in shell: `java -version`
- Docker Desktop (for local containers and Testcontainers)
- Ports available: `5432` (PostgreSQL), `6379` (Redis), `8080` (API)

### 3) Run with Docker Compose (recommended)

```bash
docker compose up --build
```

Service URLs:

- API: `http://localhost:8080`
- Swagger: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

Useful Docker commands:

```bash
# Follow logs
docker compose logs -f server

# Recreate only API container after code/config changes
docker compose up -d --build server

# Stop and remove containers
docker compose down
```

### 4) Run without Docker

Prereqs:

- Java 21
- PostgreSQL running locally (default values are provided for demo only; in real environments store all secrets in Vault/secret manager)
- Redis running locally

```bash
export DATABASE_URL="jdbc:postgresql://localhost:5432/allia_care_java"
export DB_USERNAME="postgres"
export DB_PASSWORD="..."
export REDIS_HOST="localhost"
export REDIS_PORT="6379"
export RBAC_DOCTOR_PASSWORD="..."
export RBAC_NURSE_PASSWORD="..."
export RBAC_PHARMACIST_PASSWORD="..."
export RBAC_ADMIN_PASSWORD="..."

./gradlew :server:bootRun
```

### 5) Build and test locally

```bash
# Full build
./gradlew build

# Server tests only
./gradlew :server:test

# Integration tests only
./gradlew :server:integrationTest

# Build runnable jar
./gradlew :server:bootJar
```

<a id="assumptions"></a>
## 🧩 Assumptions

- This repo targets Java 21 and Gradle 9-compatible workflows.
- PostgreSQL is the source of truth for persistence; Flyway owns schema evolution.
- Redis is used for cache acceleration and can be disabled in test profile (`spring.cache.type: simple`).
- RBAC role checks are enforced at method level via auth templates.
- OAuth2 JWT validation is optional at runtime (`OAUTH2_ENABLED`) and does not provide token issuance.
- Default local/demo values are for onboarding only; production secrets must come from Vault/secret manager.

<a id="api-quick-test"></a>
## 🧪 API Quick Test

Doctor login example:

```bash
curl -u doctor:${RBAC_DOCTOR_PASSWORD} \
  -H "Content-Type: application/json" \
  -d '{"first_name":"John","last_name":"Doe","date_of_birth":"1990-01-01"}' \
  http://localhost:8080/patients
```

<a id="api-notes-and-javadoc"></a>
## 📘 API Notes and Javadoc

API endpoints:

- `GET /health` - public service + DB health signal.
- `POST /patients` - create patient (RBAC-protected).
- `GET /patients` - list patients with pagination (`page`, `limit`).
- `GET /patients/{id}` - fetch patient by UUID.
- `POST /treatment-plans` - create treatment plan.
- `GET /treatment-plans?patient_id=<uuid>` - list treatment plans for a patient.
- `PATCH /treatment-plans/{id}/status` - update treatment plan status.
- `POST /medication-refill-orders` - create medication refill order.
- `GET /medication-refill-orders/{id}` - fetch refill order by UUID.
- `GET /medication-refill-orders` - list refill orders with filters (`treatment_plan_id`, `status`, `requested_from`, `requested_to`, pagination).
- `PATCH /medication-refill-orders/{id}/status` - update refill order status.

Documentation surfaces:

- OpenAPI UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- OpenAPI groups visible in UI:
  - `patients-controller`
  - `treatment-plans-controller`
  - `medication-refill-orders-controller`

Swagger screenshots:

![Swagger overview](docs/images/swagger-overview.png)
![Swagger authorize dialog](docs/images/swagger-authorize-dialog.png)
![Swagger endpoint execution example](docs/images/swagger-endpoint-execute.png)

Javadoc generation:

```bash
# Generate Java API docs for the server module
./gradlew :server:javadoc
```

Generated location:

- `server/build/docs/javadoc/index.html`

<a id="oauth2-bearer-tokens"></a>
## 🔑 OAuth2 Bearer Tokens

The service supports OAuth2-style Bearer JWTs when enabled.

Enable via environment:

```bash
export OAUTH2_ENABLED=true
export OAUTH2_JWT_SECRET="your-shared-hs256-secret"
```

JWT expectations:

- Signature: HS256 using `OAUTH2_JWT_SECRET`
- Roles claim: `roles` array (mapped to `ROLE_*`)
- Scope claim: `scope` (mapped to `SCOPE_*`)

Example Authorization header:

```bash
Authorization: Bearer <jwt-token>
```

Note: HTTP Basic remains enabled for local/dev compatibility.

<a id="observability"></a>
## 📊 Observability

- Prometheus scrape endpoint: `http://localhost:8080/actuator/prometheus`
- Health endpoint: `http://localhost:8080/health`
- Ready-to-import Grafana dashboard:
  - `observability/grafana/allia-care-metrics-dashboard.json`

<a id="deployment-strategy"></a>
## ☁️ Deployment Strategy

### 📦 Container Strategy

- Build immutable image from root `Dockerfile`
- Run `server` as stateless container
- Externalize all secrets via environment variables or secret manager
- Run Flyway migration on service startup

### 🌐 Recommended Cloud Target

For MVP: Cloud Run / ECS Fargate / Azure Container Apps.

Minimal production setup:

1. Container registry for signed images
2. Managed PostgreSQL with TLS and backups
3. Secret manager for DB + RBAC credentials
4. WAF / API gateway in front of service
5. Monitoring and centralized logs

### 🔁 CI/CD Outline

1. `./gradlew test`
2. `./gradlew :server:bootJar`
3. Build + push image
4. Deploy to staging
5. Smoke test `/health` and critical endpoints
6. Promote to production

<a id="kubernetes-deployment-guide"></a>
## ☸️ Kubernetes Deployment Guide

This section shows a minimal production-ready flow for deploying the service on Kubernetes.

### 1) Build and push image

```bash
./gradlew :server:bootJar
docker build -t <registry>/allia-care-java:<tag> .
docker push <registry>/allia-care-java:<tag>
```

### 2) Create namespace, secret, and config

```bash
kubectl create namespace allia-care
```

```bash
# Use your shell env vars; do not hardcode secrets in manifests
kubectl -n allia-care create secret generic allia-care-secrets \
  --from-literal=DB_USERNAME="$DB_USERNAME" \
  --from-literal=DB_PASSWORD="$DB_PASSWORD" \
  --from-literal=RBAC_DOCTOR_PASSWORD="$RBAC_DOCTOR_PASSWORD" \
  --from-literal=RBAC_NURSE_PASSWORD="$RBAC_NURSE_PASSWORD" \
  --from-literal=RBAC_PHARMACIST_PASSWORD="$RBAC_PHARMACIST_PASSWORD" \
  --from-literal=RBAC_ADMIN_PASSWORD="$RBAC_ADMIN_PASSWORD"
```

```bash
kubectl -n allia-care create configmap allia-care-config \
  --from-literal=DATABASE_URL="jdbc:postgresql://<postgres-host>:5432/allia_care_java" \
  --from-literal=REDIS_HOST="<redis-host>" \
  --from-literal=REDIS_PORT="6379" \
  --from-literal=PORT="8080"
```

### 3) Apply deployment and service

Create `k8s/allia-care-deployment.yaml`:

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: allia-care-java
  namespace: allia-care
spec:
  replicas: 2
  selector:
    matchLabels:
      app: allia-care-java
  template:
    metadata:
      labels:
        app: allia-care-java
    spec:
      containers:
        - name: server
          image: <registry>/allia-care-java:<tag>
          ports:
            - containerPort: 8080
          envFrom:
            - configMapRef:
                name: allia-care-config
            - secretRef:
                name: allia-care-secrets
          readinessProbe:
            httpGet:
              path: /health
              port: 8080
            initialDelaySeconds: 10
            periodSeconds: 10
          livenessProbe:
            httpGet:
              path: /health
              port: 8080
            initialDelaySeconds: 30
            periodSeconds: 15
---
apiVersion: v1
kind: Service
metadata:
  name: allia-care-java
  namespace: allia-care
spec:
  selector:
    app: allia-care-java
  ports:
    - port: 80
      targetPort: 8080
  type: ClusterIP
```

Apply it:

```bash
kubectl apply -f k8s/allia-care-deployment.yaml
```

### 4) Expose and verify

```bash
kubectl -n allia-care rollout status deploy/allia-care-java
kubectl -n allia-care get pods,svc
kubectl -n allia-care port-forward svc/allia-care-java 8080:80
curl http://localhost:8080/health
```

### 5) Rollout a new version

```bash
kubectl -n allia-care set image deploy/allia-care-java \
  server=<registry>/allia-care-java:<new-tag>
kubectl -n allia-care rollout status deploy/allia-care-java
```

<a id="testing"></a>
## ✅ Testing

- Unit tests: `./gradlew :server:test`
- Integration tests use PostgreSQL Testcontainers (`postgres:16-alpine`) to mirror production behavior.

<a id="follow-up-tasks"></a>
## 🧱 Follow-Up Tasks

1. Replace HTTP Basic with JWT/OAuth2 + refresh flow
2. Move RBAC users from in-memory to persistent user store
3. Add refill orders module for full parity
4. Add integration tests with Testcontainers
5. Add audit logging for all status changes
6. Add structured logs + tracing + metrics dashboards
7. Add idempotency keys and optimistic locking for write endpoints
8. Add cursor pagination for large datasets
9. Add rate limiting and brute-force protections on auth endpoints
10. Add IaC and environment-specific deployment manifests

### 📨 Kafka Migration Quick Steps

For implementation details and rollout strategy, see [`AUTH_ASYNC_EVENTS.md`](AUTH_ASYNC_EVENTS.md).

1. Add Kafka producer wiring behind `events.publisher.type` feature flag.
2. Keep async publisher as fallback during initial rollout.
3. Add retries, DLQ, idempotency keys, and producer/consumer metrics.
4. Run staged cutover (dev -> staging -> prod canary -> full).
5. Keep rollback path: switch publisher back to `async`.

<a id="security-notes"></a>
## 🛡️ Security Notes

- No credentials are hardcoded in source code.
- All passwords are injected through environment variables.
- Rotate credentials before each environment deployment.

## 👩‍💻 Author

- Halyna Hriaznova
