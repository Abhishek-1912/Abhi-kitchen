package com.abhikitchen.customers.api;

import com.abhikitchen.common.audit.service.AuditService;
import com.abhikitchen.common.contact.Contacts;
import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.users.service.UserAccount;
import com.abhikitchen.users.service.UserAccounts;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customers/profile")
public class ProfileController {

    record Update(@NotBlank @Size(max = 120) String name, @NotBlank @Size(max = 20) String phone,
            @Size(max = 254) String email) {
    }

    private final UserAccounts accounts;
    private final AuditService audit;

    ProfileController(UserAccounts accounts, AuditService audit) {
        this.accounts = accounts;
        this.audit = audit;
    }

    @GetMapping
    public UserAccount view(@AuthenticationPrincipal UUID userId) {
        return accounts.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account not found"));
    }

    @PutMapping
    public UserAccount update(@AuthenticationPrincipal UUID userId, @Valid @RequestBody Update request) {
        String email = request.email() == null || request.email().isBlank() ? null : Contacts.email(request.email());
        return accounts.updateProfile(userId, request.name().trim(), Contacts.mobile(request.phone()), email);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void delete(@AuthenticationPrincipal UUID userId) {
        accounts.delete(userId);
        audit.record(userId, "DELETE_ACCOUNT", "User", userId);
    }
}
