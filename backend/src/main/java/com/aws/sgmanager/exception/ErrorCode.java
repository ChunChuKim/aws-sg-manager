package com.aws.sgmanager.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/**
 * 에러 코드 정의
 * - 체계적인 에러 코드 관리
 * - HTTP 상태 코드와 매핑
 * - 사용자 친화적인 메시지
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // ==================== Common Errors (1000-1999) ====================
    INVALID_INPUT(1000, HttpStatus.BAD_REQUEST, "입력값이 유효하지 않습니다"),
    RESOURCE_NOT_FOUND(1001, HttpStatus.NOT_FOUND, "요청한 리소스를 찾을 수 없습니다"),
    RESOURCE_ALREADY_EXISTS(1002, HttpStatus.CONFLICT, "리소스가 이미 존재합니다"),
    UNAUTHORIZED(1003, HttpStatus.UNAUTHORIZED, "인증이 필요합니다"),
    FORBIDDEN(1004, HttpStatus.FORBIDDEN, "접근 권한이 없습니다"),
    INTERNAL_SERVER_ERROR(1005, HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다"),
    SERVICE_UNAVAILABLE(1006, HttpStatus.SERVICE_UNAVAILABLE, "서비스를 일시적으로 사용할 수 없습니다"),

    // ==================== Validation Errors (2000-2999) ====================
    INVALID_CIDR_BLOCK(2000, HttpStatus.BAD_REQUEST, "CIDR 블록 형식이 올바르지 않습니다"),
    INVALID_PORT_RANGE(2001, HttpStatus.BAD_REQUEST, "포트 범위가 유효하지 않습니다 (0-65535)"),
    INVALID_PROTOCOL(2002, HttpStatus.BAD_REQUEST, "프로토콜이 유효하지 않습니다 (tcp, udp, icmp, -1)"),
    INVALID_IP_ADDRESS(2003, HttpStatus.BAD_REQUEST, "IP 주소 형식이 올바르지 않습니다"),
    INVALID_DATE_RANGE(2004, HttpStatus.BAD_REQUEST, "날짜 범위가 유효하지 않습니다"),
    MISSING_REQUIRED_FIELD(2005, HttpStatus.BAD_REQUEST, "필수 입력값이 누락되었습니다"),
    INVALID_FIELD_LENGTH(2006, HttpStatus.BAD_REQUEST, "입력값 길이가 유효하지 않습니다"),
    BUSINESS_JUSTIFICATION_REQUIRED(2007, HttpStatus.BAD_REQUEST, "비즈니스 정당성 설명이 필요합니다 (최소 10자)"),

    // ==================== Authentication Errors (3000-3999) ====================
    INVALID_CREDENTIALS(3000, HttpStatus.UNAUTHORIZED, "인증 정보가 올바르지 않습니다"),
    TOKEN_EXPIRED(3001, HttpStatus.UNAUTHORIZED, "토큰이 만료되었습니다. 다시 로그인해주세요"),
    TOKEN_INVALID(3002, HttpStatus.UNAUTHORIZED, "유효하지 않은 토큰입니다"),
    REFRESH_TOKEN_EXPIRED(3003, HttpStatus.UNAUTHORIZED, "Refresh 토큰이 만료되었습니다. 다시 로그인해주세요"),
    REFRESH_TOKEN_ALREADY_USED(3004, HttpStatus.UNAUTHORIZED, "이미 사용된 Refresh 토큰입니다. 보안을 위해 모든 토큰이 폐기되었습니다"),
    ACCOUNT_LOCKED(3005, HttpStatus.FORBIDDEN, "계정이 잠겼습니다. 관리자에게 문의하세요"),
    ACCOUNT_DISABLED(3006, HttpStatus.FORBIDDEN, "비활성화된 계정입니다"),
    PASSWORD_MISMATCH(3007, HttpStatus.BAD_REQUEST, "비밀번호가 일치하지 않습니다"),

    // ==================== User Errors (4000-4999) ====================
    USER_NOT_FOUND(4000, HttpStatus.NOT_FOUND, "사용자를 찾을 수 없습니다"),
    USERNAME_ALREADY_EXISTS(4001, HttpStatus.CONFLICT, "이미 존재하는 사용자명입니다"),
    EMAIL_ALREADY_EXISTS(4002, HttpStatus.CONFLICT, "이미 사용 중인 이메일입니다"),
    USER_ALREADY_ACTIVATED(4003, HttpStatus.CONFLICT, "이미 활성화된 사용자입니다"),
    INSUFFICIENT_PERMISSIONS(4004, HttpStatus.FORBIDDEN, "작업을 수행할 권한이 없습니다"),

    // ==================== Security Group Errors (5000-5999) ====================
    SECURITY_GROUP_NOT_FOUND(5000, HttpStatus.NOT_FOUND, "보안 그룹을 찾을 수 없습니다"),
    SECURITY_GROUP_ALREADY_EXISTS(5001, HttpStatus.CONFLICT, "동일한 이름의 보안 그룹이 이미 존재합니다"),
    SECURITY_GROUP_IN_USE(5002, HttpStatus.CONFLICT, "사용 중인 보안 그룹은 삭제할 수 없습니다"),
    SECURITY_GROUP_RULE_NOT_FOUND(5003, HttpStatus.NOT_FOUND, "보안 그룹 규칙을 찾을 수 없습니다"),
    SECURITY_GROUP_RULE_LIMIT_EXCEEDED(5004, HttpStatus.BAD_REQUEST, "보안 그룹 규칙 개수가 한도를 초과했습니다"),
    DANGEROUS_CIDR_BLOCK(5005, HttpStatus.BAD_REQUEST, "0.0.0.0/0은 보안상 위험합니다. 특정 IP 범위를 사용하세요"),
    EXPIRED_RULE(5006, HttpStatus.BAD_REQUEST, "만료된 규칙입니다"),

    // ==================== Request Errors (6000-6999) ====================
    REQUEST_NOT_FOUND(6000, HttpStatus.NOT_FOUND, "요청을 찾을 수 없습니다"),
    REQUEST_ALREADY_PROCESSED(6001, HttpStatus.CONFLICT, "이미 처리된 요청입니다"),
    REQUEST_NOT_PENDING(6002, HttpStatus.BAD_REQUEST, "대기 중인 요청만 처리할 수 있습니다"),
    CANNOT_APPROVE_OWN_REQUEST(6003, HttpStatus.FORBIDDEN, "본인이 생성한 요청은 승인할 수 없습니다"),
    APPROVAL_COMMENTS_REQUIRED(6004, HttpStatus.BAD_REQUEST, "승인/거부 시 코멘트가 필요합니다"),

    // ==================== AWS API Errors (7000-7999) ====================
    AWS_CREDENTIALS_INVALID(7000, HttpStatus.UNAUTHORIZED, "AWS 자격증명이 유효하지 않습니다"),
    AWS_PERMISSION_DENIED(7001, HttpStatus.FORBIDDEN, "AWS 리소스에 대한 권한이 없습니다"),
    AWS_SERVICE_ERROR(7002, HttpStatus.SERVICE_UNAVAILABLE, "AWS 서비스 오류가 발생했습니다"),
    AWS_THROTTLING(7003, HttpStatus.TOO_MANY_REQUESTS, "AWS API 호출 한도를 초과했습니다. 잠시 후 다시 시도하세요"),
    AWS_NETWORK_ERROR(7004, HttpStatus.SERVICE_UNAVAILABLE, "AWS 연결에 실패했습니다"),
    AWS_RESOURCE_NOT_FOUND(7005, HttpStatus.NOT_FOUND, "AWS에서 리소스를 찾을 수 없습니다"),
    VPC_NOT_FOUND(7006, HttpStatus.NOT_FOUND, "VPC를 찾을 수 없습니다"),

    // ==================== Database Errors (8000-8999) ====================
    DATABASE_CONNECTION_ERROR(8000, HttpStatus.SERVICE_UNAVAILABLE, "데이터베이스 연결에 실패했습니다"),
    DATABASE_QUERY_ERROR(8001, HttpStatus.INTERNAL_SERVER_ERROR, "데이터베이스 쿼리 실행 중 오류가 발생했습니다"),
    DUPLICATE_KEY_ERROR(8002, HttpStatus.CONFLICT, "중복된 데이터가 존재합니다"),
    DATA_INTEGRITY_VIOLATION(8003, HttpStatus.CONFLICT, "데이터 무결성 제약 조건 위반"),

    // ==================== Notification Errors (9000-9999) ====================
    EMAIL_SEND_FAILED(9000, HttpStatus.INTERNAL_SERVER_ERROR, "이메일 전송에 실패했습니다"),
    SLACK_NOTIFICATION_FAILED(9001, HttpStatus.INTERNAL_SERVER_ERROR, "Slack 알림 전송에 실패했습니다"),
    NOTIFICATION_SERVICE_UNAVAILABLE(9002, HttpStatus.SERVICE_UNAVAILABLE, "알림 서비스를 사용할 수 없습니다");

    private final int code;
    private final HttpStatus httpStatus;
    private final String message;

    /**
     * 에러 코드로 ErrorCode 조회
     */
    public static ErrorCode fromCode(int code) {
        for (ErrorCode errorCode : values()) {
            if (errorCode.code == code) {
                return errorCode;
            }
        }
        return INTERNAL_SERVER_ERROR;
    }
}
