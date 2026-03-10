CREATE TABLE patients (
    id UUID PRIMARY KEY,
    first_name VARCHAR(255) NOT NULL,
    last_name VARCHAR(255) NOT NULL,
    date_of_birth DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE treatment_plans (
    id UUID PRIMARY KEY,
    patient_id UUID NOT NULL REFERENCES patients(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    status VARCHAR(32) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_treatment_plans_patient_id ON treatment_plans(patient_id);

CREATE TABLE organizations (
    id UUID PRIMARY KEY,
    code VARCHAR(128) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE auth_users (
    id UUID PRIMARY KEY,
    username VARCHAR(128) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE auth_roles (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(64) NOT NULL UNIQUE
);

CREATE TABLE auth_scopes (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(128) NOT NULL UNIQUE
);

CREATE TABLE auth_user_organizations (
    user_id UUID NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, organization_id)
);

CREATE TABLE auth_user_global_roles (
    user_id UUID NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES auth_roles(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE auth_user_org_roles (
    user_id UUID NOT NULL REFERENCES auth_users(id) ON DELETE CASCADE,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES auth_roles(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, organization_id, role_id)
);

CREATE TABLE auth_role_scopes (
    role_id BIGINT NOT NULL REFERENCES auth_roles(id) ON DELETE CASCADE,
    scope_id BIGINT NOT NULL REFERENCES auth_scopes(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (role_id, scope_id)
);

CREATE INDEX idx_auth_user_org_roles_user ON auth_user_org_roles(user_id);
CREATE INDEX idx_auth_user_org_roles_org ON auth_user_org_roles(organization_id);
CREATE INDEX idx_auth_user_global_roles_user ON auth_user_global_roles(user_id);
CREATE INDEX idx_auth_user_organizations_org ON auth_user_organizations(organization_id);
CREATE INDEX idx_auth_role_scopes_scope ON auth_role_scopes(scope_id);

INSERT INTO auth_roles (name) VALUES
    ('DOCTOR'),
    ('NURSE'),
    ('PHARMACIST'),
    ('ADMIN'),
    ('FULL_ADMIN'),
    ('USER');

INSERT INTO auth_scopes (name) VALUES
    ('PATIENT_READ'),
    ('PATIENT_WRITE'),
    ('TREATMENT_PLAN_WRITE'),
    ('TREATMENT_PLAN_STATUS_UPDATE');
