package com.aws.sgmanager.service;

import com.aws.sgmanager.model.RefreshToken;
import com.aws.sgmanager.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * Refresh Token 서비스
 * - Access Token 갱신을 위한 Refresh Token 관리
 * - Rotation 정책: 1회 사용 후 새로운 토큰 발급
 * - 자동 정리: 만료되거나 사용된 토큰 주기적 삭제
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${app.jwt.refresh-expiration:604800000}") // 기본 7일
    private Long refreshTokenDurationMs;

    /**
     * Refresh Token 생성
     */
    public RefreshToken createRefreshToken(String userId, String userAgent, String ipAddress) {
        RefreshToken refreshToken = RefreshToken.builder()
                .userId(userId)
                .token(UUID.randomUUID().toString())
                .expiryDate(LocalDateTime.now().plusSeconds(refreshTokenDurationMs / 1000))
                .createdAt(LocalDateTime.now())
                .used(false)
                .userAgent(userAgent)
                .ipAddress(ipAddress)
                .build();

        RefreshToken saved = refreshTokenRepository.save(refreshToken);
        log.info("Created refresh token for user: {}, expires at: {}", userId, saved.getExpiryDate());

        return saved;
    }

    /**
     * 토큰 값으로 Refresh Token 조회
     */
    public Optional<RefreshToken> findByToken(String token) {
        return refreshTokenRepository.findByToken(token);
    }

    /**
     * Refresh Token 검증 및 사용 처리
     * - Rotation 정책: 사용된 토큰은 즉시 폐기
     */
    public RefreshToken verifyAndMarkAsUsed(RefreshToken token) {
        if (token.isExpired()) {
            refreshTokenRepository.delete(token);
            throw new IllegalStateException("Refresh token has expired. Please login again.");
        }

        if (token.isUsed()) {
            // 재사용 시도 감지 - 보안 위협 가능성
            log.warn("Refresh token reuse attempt detected - userId: {}, token: {}",
                token.getUserId(), token.getToken());
            // 해당 사용자의 모든 Refresh Token 삭제 (보안 조치)
            deleteAllUserTokens(token.getUserId());
            throw new IllegalStateException("Refresh token has already been used. All tokens have been revoked for security.");
        }

        // 토큰 사용 처리
        token.setUsed(true);
        token.setUsedAt(LocalDateTime.now());
        refreshTokenRepository.save(token);

        log.info("Refresh token used - userId: {}", token.getUserId());

        return token;
    }

    /**
     * 특정 사용자의 모든 Refresh Token 삭제 (로그아웃 시)
     */
    public void deleteAllUserTokens(String userId) {
        refreshTokenRepository.deleteByUserId(userId);
        log.info("Deleted all refresh tokens for user: {}", userId);
    }

    /**
     * 특정 토큰 삭제
     */
    public void deleteToken(RefreshToken token) {
        refreshTokenRepository.delete(token);
        log.info("Deleted refresh token: {}", token.getToken());
    }

    /**
     * 만료된 Refresh Token 자동 정리
     * - 매시간 실행
     */
    @Scheduled(cron = "0 0 * * * *") // 매시간 정시에 실행
    public void cleanupExpiredTokens() {
        log.info("Starting cleanup of expired refresh tokens");

        try {
            // 만료된 토큰 삭제
            refreshTokenRepository.deleteByExpiryDateBefore(LocalDateTime.now());

            // 사용된 토큰 삭제 (7일 이상 지난 것)
            refreshTokenRepository.deleteByUsedTrue();

            log.info("Completed cleanup of expired refresh tokens");
        } catch (Exception e) {
            log.error("Error during refresh token cleanup", e);
        }
    }

    /**
     * 특정 사용자의 유효한 토큰 개수 조회
     */
    public long countValidTokensForUser(String userId) {
        return refreshTokenRepository
            .findByUserIdAndUsedFalseAndExpiryDateAfter(userId, LocalDateTime.now())
            .size();
    }

    /**
     * 특정 사용자의 유효한 토큰 개수 제한
     * - 최대 5개까지만 유지 (보안)
     */
    public void enforceTokenLimit(String userId, int maxTokens) {
        var validTokens = refreshTokenRepository
            .findByUserIdAndUsedFalseAndExpiryDateAfter(userId, LocalDateTime.now());

        if (validTokens.size() >= maxTokens) {
            // 가장 오래된 토큰부터 삭제
            validTokens.stream()
                .sorted((t1, t2) -> t1.getCreatedAt().compareTo(t2.getCreatedAt()))
                .limit(validTokens.size() - maxTokens + 1)
                .forEach(refreshTokenRepository::delete);

            log.info("Enforced token limit for user: {}, removed {} old tokens",
                userId, validTokens.size() - maxTokens + 1);
        }
    }
}
