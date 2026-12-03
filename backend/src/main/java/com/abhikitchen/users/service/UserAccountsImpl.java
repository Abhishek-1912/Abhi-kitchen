package com.abhikitchen.users.service;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import java.util.Locale;
import java.util.List;
import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.users.ContactChannel;
import com.abhikitchen.users.Role;
import com.abhikitchen.users.domain.StaffPermission;
import com.abhikitchen.users.domain.User;
import com.abhikitchen.users.domain.UserStatus;
import com.abhikitchen.users.repository.StaffPermissionRepository;
import com.abhikitchen.users.repository.UserRepository;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class UserAccountsImpl implements UserAccounts {

    private final UserRepository users;
    private final StaffPermissionRepository permissions;
    private final PasswordEncoder passwords;
    private final ApplicationEventPublisher events;
    private final String dummyHash;

    UserAccountsImpl(UserRepository users, StaffPermissionRepository permissions, PasswordEncoder passwords,
            ApplicationEventPublisher events) {
        this.users = users;
        this.permissions = permissions;
        this.passwords = passwords;
        this.events = events;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAccount> findById(UUID id) {
        return users.findByIdAndDeletedAtIsNull(id).map(this::view);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAccount> findForOtpSignIn(ContactChannel channel, String destination) {
        Optional<User> found = channel == ContactChannel.MOBILE
                ? users.findByPhoneAndPhoneVerifiedAtIsNotNullAndDeletedAtIsNull(destination)
                        .or(() -> users.findByPhoneAndRoleAndDeletedAtIsNull(destination, Role.DELIVERY_PARTNER))
                : users.findByEmailAndEmailVerifiedAtIsNotNullAndDeletedAtIsNull(destination)
                        .or(() -> users.findByEmailAndRoleAndDeletedAtIsNull(destination, Role.DELIVERY_PARTNER));
        // Admin and staff use passwords only.
        return found.filter(u -> u.getRole() == Role.CUSTOMER || u.getRole() == Role.DELIVERY_PARTNER)
                .map(this::view);
    }

    @Override
    public UserAccount markVerified(UUID id, ContactChannel channel) {
        User user = require(id);
        if (channel == ContactChannel.MOBILE && user.getPhoneVerifiedAt() == null) {
            user.setPhoneVerifiedAt(Instant.now());
        }
        if (channel == ContactChannel.EMAIL && user.getEmailVerifiedAt() == null) {
            user.setEmailVerifiedAt(Instant.now());
        }
        return view(users.saveAndFlush(user));
    }

    @Override
    public UserAccount createCustomer(String name, String phone, String email, ContactChannel verified) {
        requireFree(null, verified, verified == ContactChannel.MOBILE ? phone : email);
        User user = new User();
        user.setName(name);
        user.setPhone(phone);
        user.setEmail(email);
        user.setRole(Role.CUSTOMER);
        stamp(user, verified);
        return view(users.saveAndFlush(user));
    }

    @Override
    public UserAccount createDeliveryPartner(String name, String phone, String email) {
        requireFree(null, ContactChannel.MOBILE, phone);
        if (users.findByPhoneAndRoleAndDeletedAtIsNull(phone, Role.DELIVERY_PARTNER).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "CONTACT_IN_USE",
                    "That mobile number already belongs to a delivery partner");
        }
        if (email != null) {
            requireFree(null, ContactChannel.EMAIL, email);
            if (users.findByEmailAndRoleAndDeletedAtIsNull(email, Role.DELIVERY_PARTNER).isPresent()) {
                throw new ApiException(HttpStatus.CONFLICT, "CONTACT_IN_USE",
                        "That email already belongs to a delivery partner");
            }
        }
        User user = new User();
        user.setName(name);
        user.setPhone(phone);
        user.setEmail(email);
        user.setRole(Role.DELIVERY_PARTNER);
        return view(users.saveAndFlush(user));
    }

    @Override
    public Optional<UserAccount> authenticateStaff(String email, String password) {
        Optional<User> user = users.findStaffByEmail(email);
        // Hash even when there is no such account, so timing does not reveal which emails exist.
        boolean matches = passwords.matches(password, user.map(User::getPasswordHash).orElse(dummyHash));
        return user.filter(u -> matches && u.getStatus() == UserStatus.ACTIVE).map(this::view);
    }

    @Override
    public boolean createFirstAdmin(String name, String phone, String email, String password) {
        if (users.existsByRoleAndDeletedAtIsNull(Role.ADMIN)) {
            return false;
        }
        User user = new User();
        user.setName(name);
        user.setPhone(phone);
        user.setEmail(email);
        user.setPasswordHash(passwords.encode(password));
        user.setRole(Role.ADMIN);
        users.saveAndFlush(user);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean promotionalConsent(UUID id) {
        return require(id).isPromoConsent();
    }

    @Override
    public void setPromotionalConsent(UUID id, boolean consent) {
        require(id).setPromoConsent(consent);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserAccount> orderDeciders() {
        return users.findByRoleInAndDeletedAtIsNullOrderByName(List.of(Role.ADMIN, Role.KITCHEN_STAFF)).stream()
                .map(this::view)
                .filter(a -> a.active() && a.canAcceptRejectOrders())
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserAccount> customers(String query, Pageable pageable) {
        if (query == null || query.isBlank()) {
            return users.findByRoleAndDeletedAtIsNull(Role.CUSTOMER, pageable).map(this::view);
        }
        String escaped = query.trim().toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return users.searchCustomers("%" + escaped + "%", pageable).map(this::view);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserAccount> staff() {
        return users.findByRoleInAndDeletedAtIsNullOrderByName(List.of(Role.KITCHEN_STAFF)).stream()
                .map(this::view)
                .toList();
    }

    @Override
    public UserAccount createStaff(String name, String phone, String email, String password,
            boolean canAcceptRejectOrders) {
        requireFree(null, ContactChannel.EMAIL, email);
        if (users.findByEmailAndRoleAndDeletedAtIsNull(email, Role.DELIVERY_PARTNER).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "CONTACT_IN_USE",
                    "That email already belongs to a delivery partner");
        }
        User user = new User();
        user.setName(name);
        user.setPhone(phone);
        user.setEmail(email);
        user.setPasswordHash(passwords.encode(password));
        user.setRole(Role.KITCHEN_STAFF);
        users.saveAndFlush(user);
        permit(user.getId(), canAcceptRejectOrders);
        return view(user);
    }

    @Override
    public UserAccount updateStaff(UUID id, boolean active, boolean canAcceptRejectOrders) {
        User user = require(id);
        if (user.getRole() != Role.KITCHEN_STAFF) {
            throw new ApiException(HttpStatus.NOT_FOUND, "STAFF_NOT_FOUND", "Staff member not found");
        }
        user.setStatus(active ? UserStatus.ACTIVE : UserStatus.INACTIVE);
        users.saveAndFlush(user);
        permit(id, canAcceptRejectOrders);
        return view(user);
    }

    private void permit(UUID userId, boolean canAcceptReject) {
        StaffPermission permission = permissions.findById(userId).orElseGet(() -> {
            StaffPermission fresh = new StaffPermission();
            fresh.setUserId(userId);
            return fresh;
        });
        permission.setCanAcceptReject(canAcceptReject);
        permissions.saveAndFlush(permission);
    }

    @Override
    public UserAccount updateProfile(UUID id, String name, String phone, String email) {
        User user = require(id);
        user.setName(name);
        if (!Objects.equals(user.getPhone(), phone)) {
            user.setPhone(phone);
            user.setPhoneVerifiedAt(null);
        }
        if (!Objects.equals(user.getEmail(), email)) {
            user.setEmail(email);
            user.setEmailVerifiedAt(null);
        }
        if (user.getPhoneVerifiedAt() == null && user.getEmailVerifiedAt() == null) {
            throw new ApiException(HttpStatus.CONFLICT, "NO_VERIFIED_CONTACT",
                    "Verify the new mobile number or email by OTP, so you can still sign in");
        }
        return view(users.saveAndFlush(user));
    }

    @Override
    public UserAccount setVerifiedContact(UUID id, ContactChannel channel, String destination) {
        User user = require(id);
        requireFree(id, channel, destination);
        if (channel == ContactChannel.MOBILE) {
            user.setPhone(destination);
        } else {
            user.setEmail(destination);
        }
        stamp(user, channel);
        return view(users.saveAndFlush(user));
    }

    @Override
    public void delete(UUID id) {
        User user = require(id);
        // Orders keep their own snapshots; the account itself keeps no personal data.
        user.setName("Deleted user");
        user.setPhone("deleted");
        user.setEmail(null);
        user.setPhoneVerifiedAt(null);
        user.setEmailVerifiedAt(null);
        user.setPromoConsent(false);
        user.setStatus(UserStatus.INACTIVE);
        user.setDeletedAt(Instant.now());
        users.saveAndFlush(user);
        events.publishEvent(new AccountDeleted(id));
    }

    private void requireFree(UUID ownId, ContactChannel channel, String destination) {
        findOwner(channel, destination)
                .filter(owner -> !owner.getId().equals(ownId))
                .ifPresent(owner -> {
                    throw new ApiException(HttpStatus.CONFLICT, "CONTACT_IN_USE",
                            "That mobile number or email already belongs to an account");
                });
    }

    private Optional<User> findOwner(ContactChannel channel, String destination) {
        return channel == ContactChannel.MOBILE
                ? users.findByPhoneAndPhoneVerifiedAtIsNotNullAndDeletedAtIsNull(destination)
                : users.findByEmailAndEmailVerifiedAtIsNotNullAndDeletedAtIsNull(destination)
                        .or(() -> users.findStaffByEmail(destination));
    }

    private static void stamp(User user, ContactChannel channel) {
        if (channel == ContactChannel.MOBILE) {
            user.setPhoneVerifiedAt(Instant.now());
        } else {
            user.setEmailVerifiedAt(Instant.now());
        }
    }

    private User require(UUID id) {
        return users.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account not found"));
    }

    private UserAccount view(User u) {
        boolean canAccept = u.getRole() == Role.ADMIN || (u.getRole() == Role.KITCHEN_STAFF
                && permissions.findById(u.getId()).map(StaffPermission::isCanAcceptReject).orElse(false));
        return new UserAccount(u.getId(), u.getName(), u.getPhone(), u.getPhoneVerifiedAt() != null, u.getEmail(),
                u.getEmailVerifiedAt() != null, u.getRole(), u.getStatus() == UserStatus.ACTIVE, canAccept);
    }
}
