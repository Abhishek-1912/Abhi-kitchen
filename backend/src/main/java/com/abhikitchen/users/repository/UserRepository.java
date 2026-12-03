package com.abhikitchen.users.repository;

import com.abhikitchen.users.Role;
import com.abhikitchen.users.domain.User;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByIdAndDeletedAtIsNull(UUID id);

    Optional<User> findByPhoneAndPhoneVerifiedAtIsNotNullAndDeletedAtIsNull(String phone);

    Optional<User> findByPhoneAndRoleAndDeletedAtIsNull(String phone, Role role);

    Optional<User> findByEmailAndEmailVerifiedAtIsNotNullAndDeletedAtIsNull(String email);

    Optional<User> findByEmailAndRoleAndDeletedAtIsNull(String email, Role role);

    @Query("select u from User u where lower(u.email) = ?1 and u.deletedAt is null "
            + "and u.role in (com.abhikitchen.users.Role.ADMIN, com.abhikitchen.users.Role.KITCHEN_STAFF)")
    Optional<User> findStaffByEmail(String email);

    boolean existsByRoleAndDeletedAtIsNull(Role role);
}
