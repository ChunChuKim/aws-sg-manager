package com.aws.sgmanager.exception;

import com.aws.sgmanager.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import software.amazon.awssdk.services.ec2.model.Ec2Exception;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

/**
 * 전역 예외 처리 핸들러
 * - 모든 예외를 잡아서 표준화된 에러 응답 반환
 * - 에러 로깅
 * - 운영/개발 환경별 다른 응답 (스택 트레이스 포함 여부)
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @Value("${spring.profiles.active:dev}")
    private String activeProfile;

    /**
     * 비즈니스 예외 처리
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(
            BusinessException ex,
            HttpServletRequest request) {

        log.warn("Business exception occurred: {} - {}", ex.getErrorCode(), ex.getMessage());

        ErrorResponse errorResponse = ErrorResponse.of(
            ex.getErrorCode(),
            request.getRequestURI(),
            request.getMethod()
        );
        errorResponse.setMessage(ex.getUserMessage());

        // 개발 환경에서만 스택 트레이스 포함
        if (isDevEnvironment()) {
            errorResponse.addDebugInfo("exception", ex.getClass().getSimpleName());
            errorResponse.addDebugInfo("stackTrace", getStackTraceString(ex));
        }

        return ResponseEntity
                .status(ex.getErrorCode().getHttpStatus())
                .body(errorResponse);
    }

    /**
     * 검증 예외 처리 (커스텀)
     */
    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(
            ValidationException ex,
            HttpServletRequest request) {

        log.warn("Validation exception occurred: {}", ex.getMessage());

        ErrorResponse errorResponse = ErrorResponse.of(
            ex.getErrorCode(),
            request.getRequestURI(),
            request.getMethod()
        );
        errorResponse.setFieldErrors(ex.getFieldErrors());

        return ResponseEntity
                .status(ex.getErrorCode().getHttpStatus())
                .body(errorResponse);
    }

    /**
     * 리소스를 찾을 수 없을 때
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFoundException(
            ResourceNotFoundException ex,
            HttpServletRequest request) {

        log.warn("Resource not found: {}", ex.getMessage());

        ErrorResponse errorResponse = ErrorResponse.of(
            ex.getErrorCode(),
            request.getRequestURI(),
            request.getMethod()
        );

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(errorResponse);
    }

    /**
     * AWS 서비스 예외 처리
     */
    @ExceptionHandler({AwsServiceException.class, Ec2Exception.class})
    public ResponseEntity<ErrorResponse> handleAwsServiceException(
            Exception ex,
            HttpServletRequest request) {

        ErrorCode errorCode;
        String awsErrorCode = null;
        String awsErrorMessage = ex.getMessage();

        if (ex instanceof AwsServiceException) {
            AwsServiceException awsEx = (AwsServiceException) ex;
            errorCode = awsEx.getErrorCode();
            awsErrorCode = awsEx.getAwsErrorCode();
            awsErrorMessage = awsEx.getAwsErrorMessage();
        } else if (ex instanceof Ec2Exception) {
            Ec2Exception ec2Ex = (Ec2Exception) ex;
            awsErrorCode = ec2Ex.awsErrorDetails().errorCode();
            awsErrorMessage = ec2Ex.awsErrorDetails().errorMessage();
            errorCode = mapEc2ErrorToErrorCode(ec2Ex);
        } else {
            errorCode = ErrorCode.AWS_SERVICE_ERROR;
        }

        log.error("AWS service exception: code={}, message={}",
            awsErrorCode, awsErrorMessage, ex);

        ErrorResponse errorResponse = ErrorResponse.of(
            errorCode,
            request.getRequestURI(),
            request.getMethod()
        );
        errorResponse.setDetails(awsErrorMessage);

        if (isDevEnvironment()) {
            errorResponse.addDebugInfo("awsErrorCode", awsErrorCode);
            errorResponse.addDebugInfo("awsErrorMessage", awsErrorMessage);
        }

        return ResponseEntity
                .status(errorCode.getHttpStatus())
                .body(errorResponse);
    }

    /**
     * Bean Validation 예외 처리 (@Valid 검증 실패)
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        log.warn("Validation failed: {}", ex.getMessage());

        ErrorResponse errorResponse = ErrorResponse.of(
            ErrorCode.INVALID_INPUT,
            request.getRequestURI(),
            request.getMethod()
        );

        // 필드별 에러 메시지 추출
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errorResponse.addFieldError(error.getField(), error.getDefaultMessage());
            errorResponse.addSubError(
                error.getField(),
                error.getDefaultMessage(),
                error.getRejectedValue()
            );
        }

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(errorResponse);
    }

    /**
     * Bind 예외 처리
     */
    @ExceptionHandler(BindException.class)
    public ResponseEntity<ErrorResponse> handleBindException(
            BindException ex,
            HttpServletRequest request) {

        ErrorResponse errorResponse = ErrorResponse.of(
            ErrorCode.INVALID_INPUT,
            request.getRequestURI(),
            request.getMethod()
        );

        for (FieldError error : ex.getFieldErrors()) {
            errorResponse.addFieldError(error.getField(), error.getDefaultMessage());
        }

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(errorResponse);
    }

    /**
     * 인증 예외 처리
     */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthenticationException(
            AuthenticationException ex,
            HttpServletRequest request) {

        log.warn("Authentication failed: {}", ex.getMessage());

        ErrorCode errorCode = ex instanceof BadCredentialsException
                ? ErrorCode.INVALID_CREDENTIALS
                : ErrorCode.UNAUTHORIZED;

        ErrorResponse errorResponse = ErrorResponse.of(
            errorCode,
            request.getRequestURI(),
            request.getMethod()
        );

        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(errorResponse);
    }

    /**
     * 접근 거부 예외 처리
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDeniedException(
            AccessDeniedException ex,
            HttpServletRequest request) {

        log.warn("Access denied: {}", ex.getMessage());

        ErrorResponse errorResponse = ErrorResponse.of(
            ErrorCode.FORBIDDEN,
            request.getRequestURI(),
            request.getMethod()
        );

        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(errorResponse);
    }

    /**
     * 요청 파라미터 누락
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingServletRequestParameter(
            MissingServletRequestParameterException ex,
            HttpServletRequest request) {

        ErrorResponse errorResponse = ErrorResponse.of(
            ErrorCode.MISSING_REQUIRED_FIELD,
            request.getRequestURI(),
            request.getMethod()
        );
        errorResponse.setDetails(String.format("Required parameter '%s' is missing", ex.getParameterName()));

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(errorResponse);
    }

    /**
     * 타입 불일치
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentTypeMismatch(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request) {

        ErrorResponse errorResponse = ErrorResponse.of(
            ErrorCode.INVALID_INPUT,
            request.getRequestURI(),
            request.getMethod()
        );
        errorResponse.setDetails(String.format("Invalid value '%s' for parameter '%s'",
            ex.getValue(), ex.getName()));

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(errorResponse);
    }

    /**
     * HTTP 메시지 읽기 실패 (JSON 파싱 에러 등)
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex,
            HttpServletRequest request) {

        ErrorResponse errorResponse = ErrorResponse.of(
            ErrorCode.INVALID_INPUT,
            request.getRequestURI(),
            request.getMethod()
        );
        errorResponse.setDetails("Invalid request body format");

        if (isDevEnvironment()) {
            errorResponse.addDebugInfo("originalMessage", ex.getMessage());
        }

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(errorResponse);
    }

    /**
     * 핸들러를 찾을 수 없음 (404)
     */
    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoHandlerFoundException(
            NoHandlerFoundException ex,
            HttpServletRequest request) {

        ErrorResponse errorResponse = ErrorResponse.of(
            ErrorCode.RESOURCE_NOT_FOUND,
            request.getRequestURI(),
            request.getMethod()
        );
        errorResponse.setMessage("Requested endpoint not found");

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(errorResponse);
    }

    /**
     * 모든 예외의 최종 핸들러
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleAllExceptions(
            Exception ex,
            HttpServletRequest request) {

        log.error("Unhandled exception occurred", ex);

        ErrorResponse errorResponse = ErrorResponse.of(
            ErrorCode.INTERNAL_SERVER_ERROR,
            request.getRequestURI(),
            request.getMethod()
        );

        // 개발 환경에서만 상세 정보 제공
        if (isDevEnvironment()) {
            errorResponse.setDetails(ex.getMessage());
            errorResponse.addDebugInfo("exception", ex.getClass().getName());
            errorResponse.addDebugInfo("stackTrace", getStackTraceString(ex));
        } else {
            errorResponse.setMessage("An unexpected error occurred. Please contact support.");
        }

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorResponse);
    }

    /**
     * EC2 에러 코드를 ErrorCode로 매핑
     */
    private ErrorCode mapEc2ErrorToErrorCode(Ec2Exception ex) {
        String errorCode = ex.awsErrorDetails().errorCode();

        return switch (errorCode) {
            case "UnauthorizedOperation", "InvalidClientTokenId" -> ErrorCode.AWS_PERMISSION_DENIED;
            case "RequestLimitExceeded", "Throttling" -> ErrorCode.AWS_THROTTLING;
            case "InvalidSecurityGroupID.NotFound", "InvalidGroup.NotFound" -> ErrorCode.SECURITY_GROUP_NOT_FOUND;
            case "InvalidVpcID.NotFound" -> ErrorCode.VPC_NOT_FOUND;
            case "InvalidPermission.Duplicate" -> ErrorCode.RESOURCE_ALREADY_EXISTS;
            default -> ErrorCode.AWS_SERVICE_ERROR;
        };
    }

    /**
     * 개발 환경 여부 확인
     */
    private boolean isDevEnvironment() {
        return "dev".equals(activeProfile) || "local".equals(activeProfile);
    }

    /**
     * 스택 트레이스를 문자열로 변환
     */
    private String getStackTraceString(Exception ex) {
        StringBuilder sb = new StringBuilder();
        for (StackTraceElement element : ex.getStackTrace()) {
            sb.append(element.toString()).append("\n");
            if (sb.length() > 2000) { // 너무 길면 자르기
                sb.append("... (truncated)");
                break;
            }
        }
        return sb.toString();
    }
}
