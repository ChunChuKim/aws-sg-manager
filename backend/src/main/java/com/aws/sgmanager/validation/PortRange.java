package com.aws.sgmanager.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * 포트 범위 검증 애노테이션
 * 유효한 포트 범위: 0-65535
 */
@Documented
@Constraint(validatedBy = PortRangeValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface PortRange {
    String message() default "Invalid port number. Must be between {min} and {max}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /**
     * 최소 포트 번호
     */
    int min() default 0;

    /**
     * 최대 포트 번호
     */
    int max() default 65535;

    /**
     * null 허용 여부 (프로토콜이 -1인 경우 포트가 null일 수 있음)
     */
    boolean nullable() default true;
}
