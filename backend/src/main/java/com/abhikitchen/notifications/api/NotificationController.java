package com.abhikitchen.notifications.api;

import com.abhikitchen.common.web.PageResponse;
import com.abhikitchen.notifications.domain.DevicePlatform;
import com.abhikitchen.notifications.service.NotificationService;
import com.abhikitchen.users.service.UserAccounts;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
class NotificationController {

    record Device(@NotBlank @Size(max = 500) String token, @NotNull DevicePlatform platform) {
    }

    record Consent(@NotNull Boolean promotional) {
    }

    private final NotificationService notifications;
    private final UserAccounts accounts;

    NotificationController(NotificationService notifications, UserAccounts accounts) {
        this.notifications = notifications;
        this.accounts = accounts;
    }

    @PostMapping("/tokens")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void register(@AuthenticationPrincipal UUID userId, @Valid @RequestBody Device device) {
        notifications.registerDevice(userId, device.token(), device.platform());
    }

    @DeleteMapping("/tokens/{token}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@AuthenticationPrincipal UUID userId, @PathVariable String token) {
        notifications.removeDevice(userId, token);
    }

    @GetMapping
    PageResponse<NotificationService.Item> list(@AuthenticationPrincipal UUID userId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return notifications.list(userId, page, size);
    }

    @PutMapping("/{id}/read")
    NotificationService.Item read(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return notifications.markRead(userId, id);
    }

    /** Offers are sent only to customers who have said yes. Order messages do not depend on this. */
    @GetMapping("/consent")
    Consent consent(@AuthenticationPrincipal UUID userId) {
        return new Consent(accounts.promotionalConsent(userId));
    }

    @PutMapping("/consent")
    Consent setConsent(@AuthenticationPrincipal UUID userId, @Valid @RequestBody Consent consent) {
        accounts.setPromotionalConsent(userId, consent.promotional());
        return consent;
    }
}
