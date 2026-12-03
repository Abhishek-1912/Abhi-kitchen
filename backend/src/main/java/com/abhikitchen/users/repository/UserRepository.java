package com.abhikitchen.users.repository;

import com.abhikitchen.users.Role;
import com.abhikitchen.users.domain.User;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    List<User> findByRoleInAndDeletedAtIsNullOrderByName(Collection<Role> roles);

    Page<User> findByRoleAndDeletedAtIsNull(Role role, Pageable pageable);

    /** {@code pattern} is a lower-case LIKE pattern with ! as the escape character. */
    @Query("select u from User u where u.role = com.abhikitchen.users.Role.CUSTOMER and u.deletedAt is null "
            + "and (lower(u.name) like ?1 escape '!' or u.phone like ?1 escape '!' "
            + "or lower(u.email) like ?1 escape '!')")
    Page<User> searchCustomers(String pattern, Pageable pageable);
}
