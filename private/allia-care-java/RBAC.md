# RBAC Guide

This document explains how authorization is implemented in `allia-care-java`.

Related architecture guide: [`AUTH_ASYNC_EVENTS.md`](AUTH_ASYNC_EVENTS.md)

## Overview

- Authentication:
  - HTTP Basic (default for local/dev)
  - DB-backed `UserDetailsService` is available via `security.auth.source=db`
  - Optional OAuth2 JWT validation can be enabled with `OAUTH2_ENABLED=true`
- Authorization:
  - method-level auth templates using Spring Security `@PreAuthorize`
  - decisions are attached to controller endpoints via reusable auth-template annotations
- Source of truth:
  - role constants live in `common/src/main/java/com/allia/care/common/Role.java`
  - scope constants live in `common/src/main/java/com/allia/care/common/Scope.java`

## Roles

### Roles available in the codebase ("real roles")

- `DOCTOR`
- `NURSE`
- `PHARMACIST`
- `ADMIN`
- `FULL_ADMIN`
- `USER`

### Roles currently enforced on API templates

The current endpoint auth templates actively use:

- `DOCTOR`
- `NURSE`
- `PHARMACIST`
- `ADMIN`

`FULL_ADMIN` and `USER` are defined and ready for expanded policies, but are not yet attached to current endpoint templates.

## Auth Template Pattern

The project follows a partner-style pattern with dedicated authorization templates instead of repeating inline rules.

Templates are in:

- `server/src/main/java/com/allia/care/config/auth/CreatePatientAuthTemplate.java`
- `server/src/main/java/com/allia/care/config/auth/ReadPatientAuthTemplate.java`
- `server/src/main/java/com/allia/care/config/auth/CreateTreatmentPlanAuthTemplate.java`
- `server/src/main/java/com/allia/care/config/auth/UpdateTreatmentPlanStatusAuthTemplate.java`

These are applied in controllers:

- `server/src/main/java/com/allia/care/controller/PatientsController.java`
- `server/src/main/java/com/allia/care/controller/TreatmentPlansController.java`

## Route-to-Role Matrix

- `POST /patients` -> `DOCTOR | NURSE | ADMIN`
- `GET /patients` -> `DOCTOR | NURSE | PHARMACIST | ADMIN`
- `GET /patients/{id}` -> `DOCTOR | NURSE | PHARMACIST | ADMIN`
- `POST /treatment-plans` -> `DOCTOR | ADMIN`
- `PATCH /treatment-plans/{id}/status` -> `DOCTOR | NURSE | ADMIN`

## Scope Model

Available scope authorities:

- `SCOPE_PATIENT_READ`
- `SCOPE_PATIENT_WRITE`
- `SCOPE_TREATMENT_PLAN_WRITE`
- `SCOPE_TREATMENT_PLAN_STATUS_UPDATE`

At the moment, endpoint templates are primarily role-based. Scope enforcement is available for adoption in the next RBAC iteration.

## Runtime Credentials

For in-memory auth mode, users are loaded from environment variables:

- `RBAC_DOCTOR_PASSWORD`
- `RBAC_NURSE_PASSWORD`
- `RBAC_PHARMACIST_PASSWORD`
- `RBAC_ADMIN_PASSWORD`

For DB auth mode (`security.auth.source=db`), principals are loaded from auth tables (`auth_users`, role joins, scope joins).

Do not commit real credentials. Use `.env` only for local/demo and a secret manager in deployed environments.

## How to Evolve RBAC

Recommended next steps if you want to increase RBAC complexity:

1. Move users/roles to persistent storage (DB-backed principals).
2. Introduce scoped authorities (for example `SCOPE_PATIENT_READ`, `SCOPE_PATIENT_WRITE`).
3. Add org/user-context checks (for example org ownership and self-access policies).
4. Replace HTTP Basic with OAuth2/JWT and claims-based authorization.
5. Add integration tests for deny/allow cases per endpoint and role/scope combination.
