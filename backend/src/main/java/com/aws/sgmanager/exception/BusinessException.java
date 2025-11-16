package com.aws.sgmanager.exception;

import lombok.Getter;

/**
 * 비즈니스 로직 예외
 * - 비즈니스 규칙 위반 시 발생
 * - 사용자에게 명확한 메시지 전달
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;
    private final String userMessage;
    private final Object[] messageArgs;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
        this.userMessage = errorCode.getMessage();
        this.messageArgs = new Object[0];
    }

    public BusinessException(ErrorCode errorCode, String userMessage) {
        super(userMessage);
        this.errorCode = errorCode;
        this.userMessage = userMessage;
        this.messageArgs = new Object[0];
    }

    public BusinessException(ErrorCode errorCode, Object... messageArgs) {
        super(String.format(errorCode.getMessage(), messageArgs));
        this.errorCode = errorCode;
        this.userMessage = String.format(errorCode.getMessage(), messageArgs);
        this.messageArgs = messageArgs;
    }

    public BusinessException(ErrorCode errorCode, Throwable cause) {
        super(errorCode.getMessage(), cause);
        this.errorCode = errorCode;
        this.userMessage = errorCode.getMessage();
        this.messageArgs = new Object[0];
    }

    public BusinessException(ErrorCode errorCode, String userMessage, Throwable cause) {
        super(userMessage, cause);
        this.errorCode = errorCode;
        this.userMessage = userMessage;
        this.messageArgs = new Object[0];
    }
}
