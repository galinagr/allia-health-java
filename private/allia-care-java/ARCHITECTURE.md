# Architecture Design

This document describes the architecture of `allia-care-java` at system and component levels.

## 1) Goals and Scope

Primary goals:

- Provide secure APIs for patient and treatment-plan operations.
- Enforce RBAC consistently across endpoints.
- Keep service modular and easy to evolve (auth, events, storage).
- Support production operations (observability, deployment, rollback).

Current scope:

- Patients: create, list, fetch by ID
- Treatment plans: create, update status
- Health endpoint with DB check
- PostgreSQL persistence + Flyway migrations
- Redis cache for read-heavy paths
- Async domain event publishing with Kafka migration path

## 2) C4-Style Overview

## Context

- Clients: internal UIs, scripts, API consumers
- API service: Spring Boot application (`server`)
- Data stores: PostgreSQL (system of record), Redis (cache)
- Optional messaging: Kafka (planned/feature-flag driven)
- Monitoring: Prometheus/Grafana (Actuator metrics endpoint)

## Container (Runtime Units)

1. `allia-care-java` API container
2. PostgreSQL
3. Redis
4. (Optional) Kafka broker(s)
5. (Optional) Prometheus + Grafana stack

## Component (Inside `server`)

- `controller`: REST endpoint entry points
- `service`: business interfaces
- `service.impl`: business implementations
- `dao`: repository/DAO interfaces
- `dao.entity`: JPA entities
- `mapper`: entity <-> DTO mapping
- `config`: security, async, cache, logging, exception handling
- `events`: domain event publishing abstraction and implementations

## Module (Multi-Module Gradle)

- `server`: runtime app and API implementation
- `common`: shared domain-neutral types (errors, constants, role/scope enums)
- `integration`: reserved for cross-module integration scenarios
- `migration`: reserved for advanced migration tooling

## 3) Request and Data Flow

Standard write flow (`POST /patients`, `POST /treatment-plans`, `PATCH /treatment-plans/{id}/status`):

1. Request enters controller.
2. Auth template (`@PreAuthorize`) enforces RBAC.
3. Service implementation validates business rules.
4. DAO persists to PostgreSQL.
5. Cache invalidation occurs when applicable.
6. Domain event is published via `DomainEventPublisher`.
7. Response DTO returned to client.

Read flow (`GET /patients`, `GET /patients/{id}`):

1. Controller receives request.
2. RBAC checks pass.
3. Service reads via DAO.
4. Cache hit/miss resolved by Spring Cache layer.
5. DTO returned.

## 4) Persistence and Schema

- Database: PostgreSQL
- Migration tool: Flyway
- Source of truth migration: `server/src/main/resources/db/migration/V1__init_schema.sql`

Core entities:

- `patients`
- `treatment_plans` (FK -> `patients`)

Versioning approach:

- Append-only Flyway migration files (`V2__...`, `V3__...`)
- No mutation of already applied production migrations

## 5) Security Architecture

Authentication:

- HTTP Basic (default/dev compatibility)
- OAuth2 Bearer JWT (optional via `OAUTH2_ENABLED`)

Authorization:

- Method-level auth templates (`CreatePatientAuthTemplate`, etc.)
- Role model centralized in `common`

See:

- `RBAC.md`
- `AUTH_ASYNC_EVENTS.md`

## 6) Caching Architecture

- Cache backend: Redis
- Configuration: Spring Cache + Redis cache manager
- Current cached operations:
  - patient list
  - patient by id

Write operations evict relevant cache entries to preserve consistency.

## 7) Events and Async Architecture

Abstraction:

- `DomainEventPublisher`

Implementations:

- `AsyncDomainEventPublisher` (default)
- `KafkaDomainEventPublisher` (feature-flag mode)

Selection:

- `events.publisher.type=async|kafka`

This keeps business services transport-agnostic and supports gradual Kafka adoption.

See migration strategy:

- `AUTH_ASYNC_EVENTS.md`

## 8) Observability Architecture

Logging:

- Structured application logs with request and service events
- Centralized exception logging in global handler

Metrics:

- Actuator + Micrometer
- Prometheus scrape endpoint: `/actuator/prometheus`
- Event metrics:
  - `domain_events_published_total{publisher,result,event_type}`

Dashboards:

- Grafana dashboard JSON:
  - `observability/grafana/allia-care-metrics-dashboard.json`

## 9) Deployment Architecture

Local:

- Docker Compose for API + PostgreSQL + Redis

Cloud/Kubernetes:

- Stateless API deployment
- Externalized config/secrets
- Readiness/liveness probes
- Horizontal replica scaling

Reference runbook:

- `README.md` Kubernetes section

## 10) Key Design Decisions

| Area | Decision | Why |
|---|---|---|
| API Framework | Spring Boot 3 | Ecosystem maturity, security/actuator support |
| Storage | PostgreSQL + Flyway | Strong consistency and migration discipline |
| Caching | Redis | Standard read optimization path |
| AuthZ pattern | Auth templates | Centralized, reusable policy definitions |
| Events | Publisher abstraction | Swap async/kafka without touching business logic |
| Testing split | Unit + integration task separation | Faster feedback + realistic API validation |

## 11) Risks and Follow-Ups

Known risks:

- In-memory users are not production-grade identity management.
- Kafka publisher is still stub-level until full producer wiring is added.
- Integration test isolation should remain explicit as test set grows.

Recommended follow-ups:

1. Full OAuth2/OIDC with external IdP and token validation policies.
2. Outbox pattern for stronger DB-write/event consistency.
3. Add ADR files per major architectural change.
4. Add environment-specific manifests and policy-as-code checks.
