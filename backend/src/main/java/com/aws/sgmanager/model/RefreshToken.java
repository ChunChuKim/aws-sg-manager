package com.aws.sgmanager.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;

import java.time.LocalDateTime;

/**
 * Refresh Token 모델
 * - Access Token 갱신을 위한 Refresh Token
 * - 보안: 1회용으로 사용하고 재발급 (Rotation 정책)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "refresh_tokens")
public class RefreshToken {

    @Id
    private String id;

    /**
     * 사용자 ID (User 컬렉션과 연결)
     */
    @Indexed
    private String userId;

    /**
     * Refresh Token 값 (UUID)
     */
    @Indexed(unique = true)
    private String token;

    /**
     * 만료 시간
     */
    @Indexed(expireAfterSeconds = 0)
    private LocalDateTime expiryDate;

    /**
     * 생성 시간
     */
    private LocalDateTime createdAt;

    /**
     * 사용 여부 (Rotation 정책: 1회 사용 후 폐기)
     */
    private boolean used;

    /**
     * 사용된 시간
     */
    private LocalDateTime usedAt;

    /**
     * User Agent (보안 추적용)
     */
    private String userAgent;

    /**
     * IP 주소 (보안 추적용)
     */
    private String ipAddress;

    /**
     * 토큰이 만료되었는지 확인
     */
    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiryDate);
    }

    /**
     * 토큰이 유효한지 확인 (만료되지 않고, 사용되지 않음)
     */
    public boolean isValid() {
        return !isExpired() && !used;
    }
}
