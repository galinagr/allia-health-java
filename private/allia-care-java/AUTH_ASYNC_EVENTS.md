# Auth, Async, and Events Strategy

This document explains the current implementation and the recommended path to Kafka.

## 1) Authentication and Authorization

## Current Auth Modes

- HTTP Basic (enabled by default for local/dev compatibility)
- OAuth2 Bearer JWT (optional, enabled by `OAUTH2_ENABLED=true`)

Both are configured in `server/src/main/java/com/allia/care/config/SecurityConfig.java`.

## JWT Claim Mapping

When OAuth2 is enabled:

- `roles` claim -> `ROLE_*` authorities
- `scope` claim -> `SCOPE_*` authorities

JWT signature is validated with HS256 using `OAUTH2_JWT_SECRET`.

## RBAC Policy Attachment

Endpoint policies are implemented via auth-template annotations:

- `CreatePatientAuthTemplate`
- `ReadPatientAuthTemplate`
- `CreateTreatmentPlanAuthTemplate`
- `UpdateTreatmentPlanStatusAuthTemplate`

See `RBAC.md` for endpoint matrix.

## Operational Recommendation

- Keep Basic auth only for local and internal non-production environments.
- For production, prefer OAuth2 only with short-lived access tokens and externalized secrets.

## 2) Async Event Publishing

## Current Design

The service uses an event publisher abstraction:

- `DomainEventPublisher` (interface)
- `AsyncDomainEventPublisher` (default `@Primary`)
- `KafkaDomainEventPublisher` (stub, enabled when `events.publisher.type=kafka`)

Services publish domain events after successful writes:

- `patient.created`
- `treatment-plan.created`
- `treatment-plan.status-updated`

## Why This Design

- Business logic is decoupled from transport.
- You can switch implementation without changing service code.
- Async keeps request latency low for side effects.

## 3) Kafka: When Is It Better?

## Async as a Scaling Lever

Async processing is not only a reliability pattern; it is a direct scaling mechanism.

How async helps scale:

- decouples API latency from downstream processing latency
- smooths burst traffic via queue buffering instead of request-thread blocking
- allows independent scaling of producers (API) and consumers (workers)
- isolates heavy workloads (notifications, refill orchestration, integrations) from critical request paths
- supports incremental horizontal scale by increasing consumer concurrency/partitions

Practical rule:

- keep synchronous path for user-facing validation + durable write
- move side effects and cross-service fan-out to async events

Use Kafka when at least one of these is true:

1. You need durable, replayable event history.
2. Multiple downstream services consume the same events.
3. At-least-once delivery and retry controls are required.
4. Event throughput is growing beyond in-process async comfort.
5. You need independent scaling of producers and consumers.

Stay with in-process async when:

- Single service uses events only for lightweight side effects.
- Event loss during process crash is acceptable.
- Operational simplicity is a priority.

## 4) Kafka Migration Follow-Up Plan

## Phase 0: Keep Interface Stable

- Do not change `DomainEventPublisher` signature.
- Keep event types and payload contract stable.

## Phase 1: Producer Wiring

- Add `spring-kafka`.
- Implement actual producer in `KafkaDomainEventPublisher`.
- Add topic config and serializers.
- Enable with `events.publisher.type=kafka`.

Implementation details:

1. Add dependency:
   - `implementation 'org.springframework.kafka:spring-kafka'`
2. Add producer properties in `application.yml`:
   - `spring.kafka.bootstrap-servers`
   - producer `acks=all`, `retries`, `linger-ms`, `batch-size`
3. Create topic naming convention, for example:
   - `allia.patient.events.v1`
   - `allia.treatment-plan.events.v1`
4. Use JSON schema/versioned payloads:
   - include `eventType`, `eventId`, `occurredAt`, `version`, `payload`
5. Add key strategy:
   - use aggregate id as message key (`patientId`, `treatmentPlanId`) to preserve ordering per entity.

## Phase 2: Reliability Controls

- Add retries and dead-letter topic strategy.
- Add idempotency key in event payload (`eventId`, `occurredAt`).
- Add structured logs and metrics for publish success/failure.

Implementation details:

1. Retry policy:
   - bounded retries with exponential backoff.
2. Dead letter strategy:
   - `<topic>.DLQ` for publish or processing failures.
3. Idempotency:
   - consumers store processed `eventId` to avoid duplicate side effects.
4. Monitoring:
   - publish latency
   - publish failure rate
   - DLQ message count
   - consumer lag

## Phase 3: Consumer Rollout

- Introduce one consumer service/use case first.
- Validate schema compatibility and error handling.
- Add replay runbook and backfill process.

Implementation details:

1. Start with a non-critical consumer (for example audit indexer).
2. Run in shadow mode:
   - consume and log/validate without changing downstream state.
3. Add contract tests:
   - producer event contract test
   - consumer compatibility test for previous versions.
4. Enable gradually by environment:
   - dev -> staging -> production subset -> full traffic.

## Phase 4: Hardening

- Use Outbox pattern if strong consistency is required between DB write and event publication.
- Add alerting for lag, publish errors, and DLQ growth.
- Document SLA and recovery RTO/RPO.

Implementation details:

1. Outbox pattern:
   - write domain row + outbox row in same DB transaction.
   - dedicated outbox publisher relays rows to Kafka.
2. Security:
   - mTLS/SASL for brokers
   - ACL per topic (least privilege)
   - secret manager for Kafka credentials.
3. Capacity planning:
   - partition count by expected throughput and consumer parallelism.
4. DR:
   - backup broker metadata/configs
   - test broker/node failure and recovery drills.

## 5) Cutover and Rollback Strategy

Use an explicit feature flag to switch publisher implementation:

- `events.publisher.type=async` (current default)
- `events.publisher.type=kafka`

Recommended cutover:

1. Deploy code with both implementations available.
2. Keep `async` active and validate Kafka producer health in background.
3. Enable `kafka` in staging and run load/chaos tests.
4. Enable `kafka` in production canary (small percentage).
5. Expand to full production after stability window.

Rollback:

1. Switch `events.publisher.type` back to `async`.
2. Keep consumers running to drain already published events.
3. Investigate producer/infra issue and reattempt with canary.

## 6) "When to Move" Decision Checklist

Move from async to Kafka when at least 3 are true:

- Events are business-critical and cannot be lost.
- More than one downstream consumer depends on the same event stream.
- You need replay/backfill capabilities.
- Current async throughput causes latency or thread-pool contention.
- You need auditable delivery metrics and DLQ handling.
- Team has operational readiness for Kafka (monitoring, on-call, runbooks).

## 7) Suggested Config Baseline

For non-prod:

- `OAUTH2_ENABLED=false` unless explicitly testing JWT
- `events.publisher.type=async`

For prod target:

- `OAUTH2_ENABLED=true`
- `events.publisher.type=kafka`
- secrets via secret manager, not plaintext env files

## 8) Example `application.yml` Kafka Config

Below is an example baseline configuration for producer and consumer settings.

```yaml
events:
  publisher:
    type: ${EVENTS_PUBLISHER_TYPE:async} # async | kafka
  kafka:
    topics:
      patient: ${KAFKA_TOPIC_PATIENT:allia.patient.events.v1}
      treatmentPlan: ${KAFKA_TOPIC_TREATMENT_PLAN:allia.treatment-plan.events.v1}

spring:
  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}
    properties:
      security.protocol: ${KAFKA_SECURITY_PROTOCOL:PLAINTEXT}
      # For SASL-enabled clusters (example)
      sasl.mechanism: ${KAFKA_SASL_MECHANISM:}
      sasl.jaas.config: ${KAFKA_SASL_JAAS_CONFIG:}

    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JsonSerializer
      acks: all
      retries: 10
      batch-size: 16384
      linger-ms: 10
      compression-type: lz4
      properties:
        enable.idempotence: true
        max.in.flight.requests.per.connection: 5
        delivery.timeout.ms: 120000
        request.timeout.ms: 30000

    consumer:
      group-id: ${KAFKA_CONSUMER_GROUP:allia-care-java}
      key-deserializer: org.apache.kafka.common.serialization.StringDeserializer
      value-deserializer: org.springframework.kafka.support.serializer.JsonDeserializer
      auto-offset-reset: earliest
      enable-auto-commit: false
      properties:
        spring.json.trusted.packages: "com.allia.care.events"
        spring.json.use.type.headers: false
        max.poll.interval.ms: 300000
        session.timeout.ms: 45000

    listener:
      ack-mode: manual
      concurrency: 3
```

Example env values for production-like profile:

```bash
export EVENTS_PUBLISHER_TYPE=kafka
export KAFKA_BOOTSTRAP_SERVERS=broker-1:9092,broker-2:9092,broker-3:9092
export KAFKA_SECURITY_PROTOCOL=SASL_SSL
export KAFKA_SASL_MECHANISM=PLAIN
export KAFKA_SASL_JAAS_CONFIG='org.apache.kafka.common.security.plain.PlainLoginModule required username="..." password="...";'
export KAFKA_TOPIC_PATIENT=allia.patient.events.v1
export KAFKA_TOPIC_TREATMENT_PLAN=allia.treatment-plan.events.v1
```

## 9) Metrics and Grafana Examples (Positive and Negative)

Metrics exposed by the service:

- Spring HTTP metrics: `http_server_requests_seconds_*`
- Domain event publish metrics (custom):
  - `domain_events_published_total{publisher, result, event_type}`
    - `result="success"` (positive path)
    - `result="failure"` (negative path)

Prometheus endpoint:

- `/actuator/prometheus`

Ready-to-import Grafana dashboard JSON:

- `observability/grafana/allia-care-metrics-dashboard.json`

Example PromQL (positive):

```promql
sum by (uri, status) (rate(http_server_requests_seconds_count{status=~"2.."}[5m]))
```

```promql
sum by (publisher, event_type) (rate(domain_events_published_total{result="success"}[5m]))
```

Example PromQL (negative):

```promql
sum by (uri, status) (rate(http_server_requests_seconds_count{status=~"4..|5.."}[5m]))
```

```promql
sum by (publisher, event_type) (rate(domain_events_published_total{result="failure"}[5m]))
```

## 10) Async Flow Options by API (Where and How)

This section maps API endpoints to recommended async patterns and Kafka adoption options.

### API-to-Event Mapping

- `POST /patients`
  - Event: `patient.created`
  - Typical async consumers:
    - welcome/onboarding notifications
    - search index sync
    - analytics/audit enrichment

- `POST /treatment-plans`
  - Event: `treatment-plan.created`
  - Typical async consumers:
    - care timeline projection
    - refill scheduling bootstrap
    - clinician notification fan-out

- `PATCH /treatment-plans/{id}/status`
  - Event: `treatment-plan.status-updated`
  - Typical async consumers:
    - refill workflow transitions
    - SLA/escalation timers
    - operational dashboards

### Option A: In-process Async (Current Default)

Use when:

- single service owns side effects
- side effects are best-effort
- low ops complexity is preferred

How:

1. Keep `events.publisher.type=async`.
2. Publish from service layer only after successful DB write.
3. Keep async handlers idempotent.
4. Track `domain_events_published_total{result=...}` for success/failure trends.

Trade-off:

- fastest to run, but events can be lost on process crash/restart.

### Option B: Kafka for Business-Critical Flows

Use when:

- refill pipeline is business-critical
- you need replay/backfill
- multiple consumers depend on the same event stream

How:

1. Set `events.publisher.type=kafka`.
2. Publish to versioned topics:
   - `allia.patient.events.v1`
   - `allia.treatment-plan.events.v1`
3. Use message key for per-aggregate ordering:
   - `patientId` for patient events
   - `treatmentPlanId` for treatment plan events
4. Include standard envelope fields:
   - `eventId`, `eventType`, `occurredAt`, `version`, `payload`
5. Configure producer safety:
   - `acks=all`, idempotence enabled, retries with bounded backoff
6. Configure consumer safety:
   - manual ack, retry strategy, DLQ (`<topic>.DLQ`)
7. Add consumer idempotency store keyed by `eventId`.

### Option C: Hybrid Rollout (Recommended Migration Path)

Use when:

- you want safe migration with rollback

How:

1. Start with `async` in all environments.
2. Enable Kafka in staging for shadow consumption.
3. Canary Kafka in production for a subset of traffic.
4. Keep rollback switch ready:
   - `events.publisher.type=async`
5. Promote to full Kafka after lag/failure/SLA stability window.

### Retry Policy (Recommended Baseline)

Use bounded retries with explicit classification of retryable vs non-retryable failures.

Producer retry policy:

- Enable idempotent producer.
- Retry transient broker/network failures with exponential backoff.
- Keep a max retry bound to avoid infinite hot loops.
- If publish still fails after max attempts, emit failure metric and route to operator alert.

Consumer retry policy:

- Retry transient processing failures (`timeouts`, `5xx` from downstreams, temporary lock/contention).
- Do not retry non-retryable failures (`schema/validation errors`, `unknown event version`, `authorization failures`).
- After max attempts, send event to DLQ with failure reason and metadata.
- Commit offsets only after success or controlled DLQ handoff.

Backoff recommendation:

- Attempt 1: immediate
- Attempt 2: 1s
- Attempt 3: 5s
- Attempt 4: 15s
- Attempt 5: 30s (final), then DLQ

Operational safeguards:

- Include `eventId` and `attempt` count in logs/metrics.
- Keep consumers idempotent so retries are safe.
- Alert on retry spikes and DLQ growth.
- Provide replay runbook to reprocess DLQ events after remediation.

### Refill Orders: Practical Kafka Usage

When refill orders are introduced at high volume:

- Add refill API events:
  - `refill-order.created`
  - `refill-order.status-updated`
  - optional: `refill-order.cancelled`
- Use dedicated topic:
  - `allia.refill-order.events.v1`
- Partitioning guideline:
  - key by `patientId` (or `refillOrderId` depending on ordering requirement)
- Suggested consumers:
  - pharmacy dispatch
  - inventory reservation/release
  - notification service
  - billing/claims integration
  - compliance audit sink

### Implementation Boundary Rule

To keep architecture clean:

- Controllers should not publish events.
- Services publish domain events after transaction success.
- Publisher implementations (`async`/`kafka`) stay behind `DomainEventPublisher`.
