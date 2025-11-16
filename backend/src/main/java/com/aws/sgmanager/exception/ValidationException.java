package com.aws.sgmanager.exception;

import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

/**
 * 입력 검증 예외
 * - 필드별 검증 에러 메시지 포함
 */
@Getter
public class ValidationException extends BusinessException {

    private final Map<String, String> fieldErrors;

    public ValidationException(ErrorCode errorCode) {
        super(errorCode);
        this.fieldErrors = new HashMap<>();
    }

    public ValidationException(ErrorCode errorCode, String message) {
        super(errorCode, message);
        this.fieldErrors = new HashMap<>();
    }

    public ValidationException(ErrorCode errorCode, Map<String, String> fieldErrors) {
        super(errorCode);
        this.fieldErrors = fieldErrors != null ? fieldErrors : new HashMap<>();
    }

    public ValidationException(String field, String message) {
        super(ErrorCode.INVALID_INPUT, message);
        this.fieldErrors = new HashMap<>();
        this.fieldErrors.put(field, message);
    }

    public void addFieldError(String field, String message) {
        this.fieldErrors.put(field, message);
    }
}
