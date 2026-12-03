package com.abhikitchen.payments.api;

import com.abhikitchen.common.web.PageResponse;
import com.abhikitchen.payments.service.OnlinePayments;
import com.abhikitchen.payments.service.PaymentService;
import com.abhikitchen.payments.service.PaymentViews;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The Razorpay addresses (create-order, verify, webhooks) exist so apps can be built against them, but
 * answer ONLINE_PAYMENT_UNAVAILABLE until the provider is connected.
 */
@RestController
@RequestMapping("/api/v1")
class PaymentController {

    record CreateOrder(@NotNull UUID orderId) {
    }

    record Verify(@NotNull UUID orderId, @NotBlank String providerOrderId, @NotBlank String paymentId,
            @NotBlank String signature) {
    }

    record CashUpdate(@NotNull Boolean reconciled) {
        @AssertTrue(message = "Only reconciliation can be recorded here")
        boolean isOnlyReconciling() {
            return reconciled == null || reconciled;
        }
    }

    private final PaymentService payments;

    PaymentController(PaymentService payments) {
        this.payments = payments;
    }

    @PostMapping("/payments/create-order")
    void createOrder(@Valid @RequestBody CreateOrder request) {
        throw OnlinePayments.unavailable();
    }

    @PostMapping("/payments/verify")
    void verify(@Valid @RequestBody Verify request) {
        throw OnlinePayments.unavailable();
    }

    /** Nothing is read or stored: without the provider secret no signature could be checked. */
    @PostMapping("/payments/webhooks/{provider}")
    void webhook(@PathVariable String provider) {
        throw OnlinePayments.unavailable();
    }

    @GetMapping("/payments/{id}")
    PaymentViews.Payment get(@PathVariable UUID id, @AuthenticationPrincipal UUID userId,
            Authentication authentication) {
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        return payments.get(userId, admin, id);
    }

    @PostMapping("/payments/{id}/refund")
    void refund(@PathVariable UUID id) {
        payments.refund(id);
    }

    @GetMapping("/admin/payments")
    PageResponse<PaymentViews.AdminPayment> all(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return payments.all(page, size);
    }

    @GetMapping("/admin/refunds")
    PageResponse<PaymentViews.Refund> refunds(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return payments.allRefunds(page, size);
    }

    @PatchMapping("/admin/payments/{id}/cod")
    PaymentViews.Payment reconcile(@AuthenticationPrincipal UUID admin, @PathVariable UUID id,
            @Valid @RequestBody CashUpdate request) {
        return payments.reconcileCash(admin, id);
    }
}
