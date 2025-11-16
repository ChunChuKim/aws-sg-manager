package com.aws.sgmanager.exception;

/**
 * 리소스를 찾을 수 없을 때 발생하는 예외
 */
public class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(String resourceName, String resourceId) {
        super(ErrorCode.RESOURCE_NOT_FOUND,
              String.format("%s를 찾을 수 없습니다: %s", resourceName, resourceId));
    }

    public ResourceNotFoundException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    public ResourceNotFoundException(ErrorCode errorCode) {
        super(errorCode);
    }
}
