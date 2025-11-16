package com.aws.sgmanager.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.extern.slf4j.Slf4j;

import java.util.regex.Pattern;

/**
 * CIDR 블록 검증기
 */
@Slf4j
public class CidrBlockValidator implements ConstraintValidator<CidrBlock, String> {

    private static final Pattern IPV4_CIDR_PATTERN = Pattern.compile(
        "^(([0-9]|[1-9][0-9]|1[0-9]{2}|2[0-4][0-9]|25[0-5])\\.){3}" +
        "([0-9]|[1-9][0-9]|1[0-9]{2}|2[0-4][0-9]|25[0-5])" +
        "/(\\d|[1-2]\\d|3[0-2])$"
    );

    private static final Pattern IPV6_CIDR_PATTERN = Pattern.compile(
        "^([0-9a-fA-F]{1,4}:){7}[0-9a-fA-F]{1,4}" +
        "/(\\d|[1-9]\\d|1[0-1]\\d|12[0-8])$"
    );

    private boolean ipv4Only;
    private int minPrefix;
    private int maxPrefix;

    @Override
    public void initialize(CidrBlock constraintAnnotation) {
        this.ipv4Only = constraintAnnotation.ipv4Only();
        this.minPrefix = constraintAnnotation.minPrefix();
        this.maxPrefix = constraintAnnotation.maxPrefix();
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.trim().isEmpty()) {
            return true; // @NotNull이나 @NotBlank로 처리
        }

        value = value.trim();

        // CIDR 형식 검증
        boolean isIPv4 = IPV4_CIDR_PATTERN.matcher(value).matches();
        boolean isIPv6 = !ipv4Only && IPV6_CIDR_PATTERN.matcher(value).matches();

        if (!isIPv4 && !isIPv6) {
            log.warn("Invalid CIDR format: {}", value);
            return false;
        }

        // Prefix 길이 검증
        String[] parts = value.split("/");
        if (parts.length == 2) {
            try {
                int prefix = Integer.parseInt(parts[1]);
                if (prefix < minPrefix || prefix > maxPrefix) {
                    log.warn("CIDR prefix out of range: {} (allowed: {}-{})",
                        prefix, minPrefix, maxPrefix);
                    return false;
                }
            } catch (NumberFormatException e) {
                log.warn("Invalid CIDR prefix: {}", parts[1]);
                return false;
            }
        }

        // 위험한 CIDR 블록 경고 (0.0.0.0/0 등)
        if ("0.0.0.0/0".equals(value) || "::/0".equals(value)) {
            log.warn("Potentially dangerous CIDR block detected: {}", value);
            // 경고만 하고 허용 (실제 차단은 비즈니스 로직에서)
        }

        return true;
    }
}
