package com.abhikitchen.auth.repository;

import com.abhikitchen.auth.domain.OtpVerification;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface OtpVerificationRepository extends JpaRepository<OtpVerification, UUID> {

    Optional<OtpVerification> findFirstByDestinationAndPurposeOrderByCreatedAtDesc(String destination, String purpose);

    long countByDestinationAndCreatedAtAfter(String destination, Instant after);

    Optional<OtpVerification> findFirstByDestinationOrderByCreatedAtDesc(String destination);

    /** Serialises code requests for one destination until the transaction ends. */
    @Query(value = "SELECT count(*) FROM (SELECT pg_advisory_xact_lock(hashtext(?1))) AS locked", nativeQuery = true)
    long lockDestination(String destination);

    /** Counts an attempt in its own transaction, so a wrong code is never rolled back. */
    @Transactional
    @Modifying
    @Query("update OtpVerification o set o.attemptCount = o.attemptCount + 1 "
            + "where o.id = ?1 and o.attemptCount < ?2 and o.verifiedAt is null")
    int countAttempt(UUID id, int maxAttempts);

    /** Succeeds once only. */
    @Transactional
    @Modifying
    @Query("update OtpVerification o set o.verifiedAt = ?2 where o.id = ?1 and o.verifiedAt is null")
    int consume(UUID id, Instant now);

    @Transactional
    @Modifying
    @Query("delete from OtpVerification o where o.expiresAt < ?1")
    int deleteExpiredBefore(Instant cutoff);
}
