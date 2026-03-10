# Cloud & DevOps Practices

This guide describes how to containerize the service, run a simple CI/CD pipeline from GitHub to Google Cloud, and choose relevant Google Cloud services for production.

## 1) Containerize the Service

The project already includes a root `Dockerfile`. Keep it production-safe:

- Use a small runtime image (non-root user where possible).
- Keep image immutable per version tag (`git SHA` or release tag).
- Never bake secrets into image layers.
- Add health checks at platform level (`/health`).

Build locally:

```bash
./gradlew :server:bootJar
docker build -t allia-care-java:local .
docker run --rm -p 8080:8080 allia-care-java:local
```

Recommended image tagging:

- `allia-care-java:<git-sha>`
- `allia-care-java:<semver>`
- Optional mutable tag for environments (`staging`, `prod`) managed by deployment process.

## 2) Simple CI/CD Pipeline (GitHub -> Google Cloud)

### High-level flow

1. On pull request:
   - Run `./gradlew :server:test` and `./gradlew :server:integrationTest`
2. On merge to `main`:
   - Build jar + container image
   - Push image to Artifact Registry
   - Deploy to Cloud Run (simple path) or GKE (advanced path)

### Authentication from GitHub to GCP

Use Workload Identity Federation (OIDC), not long-lived JSON keys.

- Configure a GCP Workload Identity Pool + Provider for GitHub.
- Grant least-privilege IAM roles to deployment service account.
- In GitHub Actions, use `google-github-actions/auth`.

### Example GitHub Actions workflow (Cloud Run path)

```yaml
name: ci-cd

on:
  pull_request:
  push:
    branches: [ "main" ]

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: "21"
      - name: Run unit tests
        run: ./gradlew :server:test
      - name: Run integration tests
        run: ./gradlew :server:integrationTest

  deploy-cloud-run:
    if: github.ref == 'refs/heads/main'
    needs: test
    runs-on: ubuntu-latest
    permissions:
      contents: read
      id-token: write
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: "21"
      - uses: google-github-actions/auth@v2
        with:
          workload_identity_provider: ${{ secrets.GCP_WIF_PROVIDER }}
          service_account: ${{ secrets.GCP_DEPLOY_SA }}
      - uses: google-github-actions/setup-gcloud@v2
      - name: Build jar
        run: ./gradlew :server:bootJar
      - name: Build and push image
        run: |
          IMAGE="${{ secrets.GCP_REGION }}-docker.pkg.dev/${{ secrets.GCP_PROJECT_ID }}/${{ secrets.GCP_REPO }}/allia-care-java:${{ github.sha }}"
          gcloud auth configure-docker "${{ secrets.GCP_REGION }}-docker.pkg.dev" --quiet
          docker build -t "$IMAGE" .
          docker push "$IMAGE"
          echo "IMAGE=$IMAGE" >> $GITHUB_ENV
      - name: Deploy to Cloud Run
        run: |
          gcloud run deploy allia-care-java \
            --image "$IMAGE" \
            --region "${{ secrets.GCP_REGION }}" \
            --platform managed \
            --allow-unauthenticated \
            --set-env-vars "SECURITY_AUTH_SOURCE=db,OAUTH2_ENABLED=true" \
            --set-secrets "DB_PASSWORD=DB_PASSWORD:latest,OAUTH2_JWT_SECRET=OAUTH2_JWT_SECRET:latest"
```

## 3) Relevant Google Cloud Services

### Core runtime choices

- **Cloud Run** (recommended for MVP and fast operations)
  - Fully managed, autoscaling, simple deployments.
  - Great when you want minimum ops overhead.
- **GKE** (recommended when you need advanced orchestration)
  - More control: custom networking, sidecars, advanced scheduling.
  - Higher operational complexity.

### Data and state

- **Cloud SQL (PostgreSQL)** for transactional primary database.
  - Enable HA, automated backups, PITR, private IP.
  - Use connection pooling strategy and monitor connection saturation.
- **Memorystore (Redis)** for caching.
  - Use for hot reads and transient computed data.

### Build and artifact management

- **Artifact Registry** for container images.
- **Cloud Build** (optional alternative to GitHub build steps).

### Security and secrets

- **Secret Manager** for DB credentials, JWT secrets, API keys.
- **IAM + Workload Identity Federation** for keyless GitHub deployment auth.
- **Cloud KMS** for managed encryption keys where required.

### Networking and edge

- **Cloud Load Balancing** + managed TLS certificates.
- **Cloud Armor** for WAF/DDoS protections.
- Private networking patterns (VPC connectors, private service access) for Cloud SQL.

### Observability and ops

- **Cloud Logging** for centralized logs.
- **Cloud Monitoring** for metrics and alerting.
- **Cloud Trace** / **Cloud Profiler** (optional) for deep performance analysis.
- Configure SLO alerts for 5xx rate and p95 latency.

## 4) Deployment Patterns

### Option A: Cloud Run + Cloud SQL (simple, fast)

- GitHub Actions builds and pushes image.
- Cloud Run revision deploy with image SHA.
- Cloud SQL + Secret Manager wired via environment/secrets.
- Good default for this service stage.

### Option B: GKE + Cloud SQL (advanced control)

- Use Kubernetes manifests/Helm.
- Run multiple replicas and HPA.
- Use Workload Identity, ConfigMap + Secret references.
- Suitable if multi-service platform standards require Kubernetes.

## 5) DevOps Best Practices Checklist

- Keep `main` branch protected with required reviews and CI checks.
- Build once, deploy same image across environments.
- Use immutable image tags (`git SHA`) for traceability.
- Run Flyway migrations safely with additive changes.
- Enforce least privilege IAM for CI/CD service accounts.
- Separate environments (dev/staging/prod) with isolated projects or strict boundaries.
- Use feature flags for risky rollouts and canary deployments when possible.
- Test rollback path on every production deployment process.
- Do not store credentials in repo or plain CI variables when secrets manager is available.

## 6) Suggested Environment Variables (Runtime)

- `DATABASE_URL`
- `DB_USERNAME`
- `DB_PASSWORD` (Secret Manager)
- `REDIS_HOST`
- `REDIS_PORT`
- `SECURITY_AUTH_SOURCE=db`
- `OAUTH2_ENABLED=true`
- `OAUTH2_JWT_SECRET` (Secret Manager)

## 7) Production Readiness Notes

- Enable DB backups + restore drill cadence.
- Monitor API 5xx and p95 latency with alert thresholds.
- Add rate limiting and idempotency keys on write endpoints.
- Keep audit logs for sensitive operations and access-denied events.
