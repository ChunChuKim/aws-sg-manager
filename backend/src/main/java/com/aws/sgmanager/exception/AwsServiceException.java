package com.aws.sgmanager.exception;

import lombok.Getter;

/**
 * AWS 서비스 호출 예외
 * - AWS SDK 호출 중 발생하는 에러 래핑
 */
@Getter
public class AwsServiceException extends BusinessException {

    private final String awsErrorCode;
    private final String awsErrorMessage;

    public AwsServiceException(ErrorCode errorCode, String awsErrorCode, String awsErrorMessage) {
        super(errorCode, awsErrorMessage);
        this.awsErrorCode = awsErrorCode;
        this.awsErrorMessage = awsErrorMessage;
    }

    public AwsServiceException(ErrorCode errorCode, Throwable cause) {
        super(errorCode, cause);
        this.awsErrorCode = null;
        this.awsErrorMessage = cause.getMessage();
    }

    public AwsServiceException(ErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message, cause);
        this.awsErrorCode = null;
        this.awsErrorMessage = message;
    }
}
