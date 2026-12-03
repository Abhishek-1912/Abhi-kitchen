package com.abhikitchen.auth.repository;

import com.abhikitchen.auth.domain.RefreshToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Transactional
    @Modifying
    @Query("update RefreshToken t set t.revokedAt = ?2, t.rotatedAt = ?2 where t.id = ?1 and t.revokedAt is null")
    int rotate(UUID id, Instant now);

    @Transactional
    @Modifying
    @Query("update RefreshToken t set t.revokedAt = ?2 where t.tokenHash = ?1 and t.revokedAt is null")
    int revoke(String tokenHash, Instant now);

    @Transactional
    @Modifying
    @Query("update RefreshToken t set t.revokedAt = ?2 where t.userId = ?1 and t.revokedAt is null")
    int revokeAll(UUID userId, Instant now);
}
