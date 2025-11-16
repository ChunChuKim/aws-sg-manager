package com.aws.sgmanager.repository;

import com.aws.sgmanager.model.RefreshToken;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * RefreshToken Repository
 */
@Repository
public interface RefreshTokenRepository extends MongoRepository<RefreshToken, String> {

    /**
     * 토큰 값으로 조회
     */
    Optional<RefreshToken> findByToken(String token);

    /**
     * 사용자 ID로 모든 토큰 조회
     */
    List<RefreshToken> findByUserId(String userId);

    /**
     * 사용자 ID로 유효한 토큰 조회 (만료되지 않고 사용되지 않음)
     */
    List<RefreshToken> findByUserIdAndUsedFalseAndExpiryDateAfter(String userId, LocalDateTime now);

    /**
     * 사용자 ID로 모든 토큰 삭제 (로그아웃 시)
     */
    void deleteByUserId(String userId);

    /**
     * 만료된 토큰 삭제
     */
    void deleteByExpiryDateBefore(LocalDateTime now);

    /**
     * 사용된 토큰 삭제
     */
    void deleteByUsedTrue();
}
