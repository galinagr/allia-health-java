package com.allia.care.common;

public enum Scope {
    PATIENT_READ,
    PATIENT_WRITE,
    TREATMENT_PLAN_WRITE,
    TREATMENT_PLAN_STATUS_UPDATE;

    public String authority() {
        return "SCOPE_" + name();
    }
}
