package com.aws.sgmanager.dto;

import com.aws.sgmanager.exception.ErrorCode;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 표준화된 에러 응답 DTO
 * - 모든 API 에러는 이 형식으로 반환
 * - RFC 7807 (Problem Details for HTTP APIs) 참고
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {

    /**
     * 타임스탬프
     */
    private LocalDateTime timestamp;

    /**
     * HTTP 상태 코드
     */
    private int status;

    /**
     * 에러 코드 (내부 정의)
     */
    private int code;

    /**
     * 에러 타입/이름
     */
    private String error;

    /**
     * 사용자 친화적인 메시지
     */
    private String message;

    /**
     * 개발자용 상세 메시지
     */
    private String details;

    /**
     * 요청 경로
     */
    private String path;

    /**
     * 요청 메서드
     */
    private String method;

    /**
     * 필드별 검증 에러
     */
    private Map<String, String> fieldErrors;

    /**
     * 추가 디버깅 정보 (개발 환경에서만)
     */
    private Map<String, Object> debugInfo;

    /**
     * 관련 에러 목록 (다중 에러 발생 시)
     */
    private List<SubError> subErrors;

    /**
     * 도움말 링크
     */
    private String helpUrl;

    /**
     * 서브 에러 (검증 에러 등)
     */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class SubError {
        private String field;
        private String message;
        private Object rejectedValue;
    }

    /**
     * ErrorCode로부터 ErrorResponse 생성
     */
    public static ErrorResponse of(ErrorCode errorCode, String path, String method) {
        return ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(errorCode.getHttpStatus().value())
                .code(errorCode.getCode())
                .error(errorCode.getHttpStatus().getReasonPhrase())
                .message(errorCode.getMessage())
                .path(path)
                .method(method)
                .fieldErrors(new HashMap<>())
                .subErrors(new ArrayList<>())
                .build();
    }

    /**
     * 필드 에러 추가
     */
    public void addFieldError(String field, String message) {
        if (this.fieldErrors == null) {
            this.fieldErrors = new HashMap<>();
        }
        this.fieldErrors.put(field, message);
    }

    /**
     * 서브 에러 추가
     */
    public void addSubError(String field, String message, Object rejectedValue) {
        if (this.subErrors == null) {
            this.subErrors = new ArrayList<>();
        }
        this.subErrors.add(SubError.builder()
                .field(field)
                .message(message)
                .rejectedValue(rejectedValue)
                .build());
    }

    /**
     * 디버그 정보 추가 (개발 환경에서만)
     */
    public void addDebugInfo(String key, Object value) {
        if (this.debugInfo == null) {
            this.debugInfo = new HashMap<>();
        }
        this.debugInfo.put(key, value);
    }
}
