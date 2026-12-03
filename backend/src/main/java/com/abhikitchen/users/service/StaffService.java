package com.abhikitchen.users.service;

import com.abhikitchen.common.audit.service.AuditService;
import com.abhikitchen.common.contact.Contacts;
import com.abhikitchen.common.error.ApiException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Kitchen staff accounts, managed by the admin (PRD 8.6). */
@Service
@Transactional
public class StaffService {

    private final UserAccounts accounts;
    private final AuditService audit;

    StaffService(UserAccounts accounts, AuditService audit) {
        this.accounts = accounts;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<UserAccount> all() {
        return accounts.staff();
    }

    public UserAccount create(UUID adminId, String name, String phone, String email, String password,
            boolean canAcceptRejectOrders) {
        // The password hash reads at most 72 bytes, which is fewer characters outside plain English.
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PASSWORD_TOO_LONG", "Choose a shorter password");
        }
        UserAccount created = accounts.createStaff(name.trim(), Contacts.mobile(phone), Contacts.email(email),
                password, canAcceptRejectOrders);
        audit.record(adminId, "CREATE_STAFF", "User", created.id());
        return created;
    }

    public UserAccount update(UUID adminId, UUID id, boolean active, boolean canAcceptRejectOrders) {
        UserAccount updated = accounts.updateStaff(id, active, canAcceptRejectOrders);
        audit.record(adminId, "UPDATE_STAFF", "User", id);
        return updated;
    }
}
