# Scalability & Reliability

This document defines how to scale and operate this service reliably for high throughput workloads, including practical observability and alerting guidance.

## Target Scale

- 100K patients
- 10M refill orders per month
- Low-latency reads for patient and treatment-plan workflows
- Stable write throughput during traffic spikes

## Assumptions

- PostgreSQL remains the source of truth.
- Redis is used for cache acceleration, not durable storage.
- API service is stateless and horizontally scalable.
- Async/event pipeline is used for non-blocking downstream workflows.
- Secrets are stored in Vault/secret manager, not source code.

## Scalability Strategy

### Data Layer

- Keep normalized OLTP schema for transactional writes.
- Add targeted indexes for dominant query paths (patient lookup, refill status/time, org/user filters).
- Use pagination for large list endpoints; avoid deep offset scans.
- Partition high-volume refill orders by month (optionally by tenant/org + month).
- Add archival lifecycle for cold partitions and historical analytics.
- Add read replicas when read-heavy traffic exceeds primary capacity.

### Application Layer

- Maintain strict layering: `controller -> service -> dao`.
- Keep write operations transactional and minimal.
- Shift expensive/non-critical work off request path (events, notifications, reconciliation).
- Use idempotency keys for refill write endpoints to prevent duplicate writes on retries.
- Apply request limits and backpressure on high-volume endpoints.
- Use bounded thread pools per concern (web, async, background jobs).

### Caching

- Cache read-mostly data with explicit TTL and invalidation strategy.
- Track cache hit ratio and eviction behavior continuously.
- Never store credentials or security tokens in cache payloads.

### Async/Event Throughput

- Use Kafka for refill-scale asynchronous workflows.
- Use idempotent consumers and message keys to avoid duplicate processing.
- Configure retries with exponential backoff and dead-letter queues.
- Monitor consumer lag and DLQ growth with alerting.
- Kafka flow details (where to use async, which APIs emit events, rollout, retry, and config):
  - [`AUTH_ASYNC_EVENTS.md`](AUTH_ASYNC_EVENTS.md)
  - Async API flow mapping: [`AUTH_ASYNC_EVENTS.md#10-async-flow-options-by-api-where-and-how`](AUTH_ASYNC_EVENTS.md#10-async-flow-options-by-api-where-and-how)
  - Kafka config baseline: [`AUTH_ASYNC_EVENTS.md#8-example-applicationyml-kafka-config`](AUTH_ASYNC_EVENTS.md#8-example-applicationyml-kafka-config)

## Reliability Controls

- Timeouts and circuit breakers for external dependencies.
- Graceful degradation for partial dependency failures.
- Health/readiness probes for rollout safety.
- Rolling deployments with quick rollback strategy.
- Regular load tests with production-like data cardinality.
- Backup + restore drills (not only backups).

## Metrics to Track

### API

- Request rate by endpoint
- p50/p95/p99 latency by endpoint
- 4xx and 5xx rates
- Saturation of request handling threads

### JVM and Runtime

- CPU, memory, GC pause time/frequency
- Thread pool queue depth
- Restart count and uptime

### Database (PostgreSQL)

- Connection pool usage/wait time
- Slow query count and top slow queries
- Lock waits/deadlocks
- Replica lag (if replicas enabled)
- Disk IOPS, storage growth

### Cache (Redis)

- Cache hit/miss ratio
- Evictions
- Memory utilization
- Command latency

### Async Pipeline

- Published/failed events
- Retry count
- Consumer lag
- DLQ size and growth rate

### Business KPIs

- Patients created/day
- Refill orders created/processed/failed per hour

## Logging Requirements

Use structured logs (JSON) with consistent fields:

- `timestamp`, `level`, `service`, `environment`
- `requestId` / `correlationId`
- `endpoint`, `method`, `status`, `latencyMs`
- `userId` and `orgId` when applicable (masked/hashed if sensitive)

Log key events:

- Authentication and authorization failures
- Validation failures (field + reason)
- Exception class and safe message
- DB timeouts/deadlocks
- Event publish/consume failures and retries

Never log:

- Passwords
- Tokens
- Secrets
- Full sensitive payloads

## Alerts to Configure

### Critical (page immediately)

- 5xx rate above threshold (for example: >2% for 10m)
- p95 latency breach (for example: >1s for 10m)
- Service health probe failures
- DB unavailable or connection pool exhaustion

### High

- Consumer lag above threshold
- DLQ growth spike
- Cache hit ratio collapse
- Auth failure spikes (possible attack)

### Medium

- Slow query regression
- Storage growth anomalies
- Validation error spikes (possible client/integration break)

## PromQL: Detect 5xx Spikes

5xx error rate:

```promql
sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
/
sum(rate(http_server_requests_seconds_count[5m]))
```

Top 5xx endpoints:

```promql
topk(10,
  sum by (uri, method) (
    rate(http_server_requests_seconds_count{status=~"5.."}[5m])
  )
)
```

## PromQL: Detect Slow Endpoints

p95 by endpoint:

```promql
histogram_quantile(
  0.95,
  sum by (le, uri, method) (
    rate(http_server_requests_seconds_bucket[5m])
  )
)
```

Top slow endpoints:

```promql
topk(10,
  histogram_quantile(
    0.95,
    sum by (le, uri, method) (
      rate(http_server_requests_seconds_bucket[5m])
    )
  )
)
```

Recommended filter to reduce noise:

```promql
{uri!~"/health|/actuator.*|/swagger-ui.*|/v3/api-docs.*"}
```

## Sample Alert Rules

```yaml
groups:
  - name: api-reliability
    rules:
      - alert: High5xxRate
        expr: (
          sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m]))
          /
          sum(rate(http_server_requests_seconds_count[5m]))
        ) > 0.02
        for: 10m
        labels:
          severity: critical
        annotations:
          summary: "5xx rate > 2% for 10m"

      - alert: EndpointP95LatencyHigh
        expr: histogram_quantile(
                0.95,
                sum by (le, uri, method) (
                  rate(http_server_requests_seconds_bucket[5m])
                )
              ) > 1
        for: 10m
        labels:
          severity: warning
        annotations:
          summary: "Endpoint p95 latency > 1s for 10m"
```

## First Three Production Readiness Priorities

1. Identity and secret hardening (Vault/secret manager, hashed passwords, disable insecure fallbacks in production).
2. Authorization enforcement upgrades (role + scope + org/user context checks).
3. Reliability guardrails (rate limits, idempotency keys, SLO alerts, backup/restore validation).

## Security Considerations for Health Data

Treat all patient-linked data as sensitive health data and apply defense-in-depth controls.

### Data Classification and Minimization

- Classify PHI/PII fields explicitly and document where they are stored/transmitted.
- Collect only fields required for care workflows and legal obligations.
- Avoid copying PHI into logs, caches, analytics, and message payloads unless strictly required.

### Encryption and Key Management

- Enforce TLS 1.2+ for all inbound/outbound traffic, including service-to-service calls.
- Encrypt data at rest for PostgreSQL volumes, backups, and object storage.
- Keep secrets and encryption keys in Vault/KMS/HSM; rotate keys per policy.
- Never hardcode secrets, private keys, or tokens in source code.

### Access Control and Identity

- Enforce least-privilege RBAC with scope-based checks for each endpoint/action.
- Add org/user-level authorization to prevent cross-tenant data exposure.
- Use strong authentication (MFA for admin/ops users).
- Implement short session/token lifetimes with revocation support.

### Auditability and Monitoring

- Log all access to sensitive records (who, what, when, outcome) with immutable storage.
- Use correlation IDs for traceability across API, DB, and event pipeline.
- Alert on suspicious patterns: repeated access denials, unusual data export volume, impossible travel/admin anomalies.

### Privacy-Safe Logging and Observability

- Redact or hash direct identifiers in logs (patient identifiers, tokens, credentials).
- For debugging, log metadata and error codes rather than raw clinical payloads.
- Apply strict retention and access controls for logs/metrics dashboards.

### Data Lifecycle and Retention

- Define retention policies for operational data, backups, and logs.
- Support legal hold and secure deletion workflows.
- Test backup restore regularly and verify encryption + access controls during restore.

### API and Integration Hardening

- Validate all inputs with allow-lists and strict schema validation.
- Use idempotency keys and replay protection for mutation endpoints.
- Apply rate limiting and payload size limits to reduce abuse/DoS risk.
- Sign and verify critical event messages where applicable.

### Incident Response Readiness

- Maintain runbooks for breach triage, credential/key rotation, and containment.
- Capture forensic evidence with tamper-evident audit trails.
- Conduct periodic tabletop exercises focused on PHI exposure scenarios.
