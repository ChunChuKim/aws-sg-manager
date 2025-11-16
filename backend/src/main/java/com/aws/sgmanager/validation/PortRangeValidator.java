package com.aws.sgmanager.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.extern.slf4j.Slf4j;

/**
 * 포트 범위 검증기
 */
@Slf4j
public class PortRangeValidator implements ConstraintValidator<PortRange, Integer> {

    private int min;
    private int max;
    private boolean nullable;

    @Override
    public void initialize(PortRange constraintAnnotation) {
        this.min = constraintAnnotation.min();
        this.max = constraintAnnotation.max();
        this.nullable = constraintAnnotation.nullable();
    }

    @Override
    public boolean isValid(Integer value, ConstraintValidatorContext context) {
        if (value == null) {
            return nullable;
        }

        boolean valid = value >= min && value <= max;

        if (!valid) {
            log.warn("Invalid port number: {} (allowed range: {}-{})", value, min, max);
        }

        return valid;
    }
}
