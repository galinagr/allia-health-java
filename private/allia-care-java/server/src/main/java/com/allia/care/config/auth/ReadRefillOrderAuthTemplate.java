package com.allia.care.config.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.security.access.prepost.PreAuthorize;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@PreAuthorize(
    "hasAnyRole(T(com.allia.care.common.Role).DOCTOR.name(), T(com.allia.care.common.Role).NURSE.name(), T(com.allia.care.common.Role).PHARMACIST.name(), T(com.allia.care.common.Role).ADMIN.name())"
)
public @interface ReadRefillOrderAuthTemplate {
}
