package com.aws.sgmanager.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * CIDR 블록 형식 검증 애노테이션
 * 예: 10.0.0.0/8, 192.168.1.0/24, 0.0.0.0/0
 */
@Documented
@Constraint(validatedBy = CidrBlockValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface CidrBlock {
    String message() default "Invalid CIDR block format. Expected format: x.x.x.x/x (e.g., 10.0.0.0/8)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /**
     * IPv4만 허용할지 여부
     */
    boolean ipv4Only() default true;

    /**
     * 최소 prefix 길이 (기본: 0)
     */
    int minPrefix() default 0;

    /**
     * 최대 prefix 길이 (기본: 32 for IPv4, 128 for IPv6)
     */
    int maxPrefix() default 32;
}
