package com.abhikitchen.addresses.repository;

import com.abhikitchen.addresses.domain.UserAddress;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface UserAddressRepository extends JpaRepository<UserAddress, UUID> {

    List<UserAddress> findByUserIdAndDeletedAtIsNull(UUID userId);

    List<UserAddress> findByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID userId);

    Optional<UserAddress> findByIdAndUserIdAndDeletedAtIsNull(UUID id, UUID userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update UserAddress a set a.isDefault = false where a.userId = ?1 and a.isDefault = true")
    void clearDefault(UUID userId);

    /** Serialises changes to one customer's addresses until the transaction ends. */
    @Query(value = "SELECT count(*) FROM (SELECT pg_advisory_xact_lock(hashtext(CAST(?1 AS text)))) AS locked",
            nativeQuery = true)
    long lockCustomer(UUID userId);
}
