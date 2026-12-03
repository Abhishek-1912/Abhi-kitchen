package com.abhikitchen.delivery.api;

import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.common.web.PageResponse;
import com.abhikitchen.delivery.service.AssignmentService;
import com.abhikitchen.delivery.service.DeliveryViews;
import com.abhikitchen.delivery.service.PartnerService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
@RequestMapping("/api/v1/delivery")
class PartnerDeliveryController {

    record Availability(@NotNull Boolean online) {
    }

    record Reject(@NotBlank @Size(max = 500) String reason) {
    }

    record Complete(@NotNull @Pattern(regexp = "\\d{4}", message = "Enter the 4-digit code") String otp) {
    }

    private final PartnerService partners;
    private final AssignmentService assignments;

    PartnerDeliveryController(PartnerService partners, AssignmentService assignments) {
        this.partners = partners;
        this.assignments = assignments;
    }

    @GetMapping("/profile")
    DeliveryViews.Partner profile(@AuthenticationPrincipal UUID userId) {
        return partners.profile(userId);
    }

    @PutMapping("/availability")
    DeliveryViews.Partner availability(@AuthenticationPrincipal UUID userId,
            @Valid @RequestBody Availability request) {
        return partners.setAvailability(userId, request.online());
    }

    @GetMapping("/assignments")
    List<DeliveryViews.Job> open(@AuthenticationPrincipal UUID userId) {
        return assignments.open(userId);
    }

    @GetMapping("/assignments/{id}")
    DeliveryViews.Job get(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return assignments.get(userId, id);
    }

    @PostMapping("/assignments/{id}/accept")
    DeliveryViews.Job accept(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return assignments.accept(userId, id);
    }

    @PostMapping("/assignments/{id}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void reject(@AuthenticationPrincipal UUID userId, @PathVariable UUID id, @Valid @RequestBody Reject request) {
        assignments.reject(userId, id, request.reason());
    }

    @PostMapping("/assignments/{id}/pickup")
    DeliveryViews.Job pickup(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return assignments.pickup(userId, id);
    }

    @PostMapping("/assignments/{id}/start-trip")
    DeliveryViews.Job startTrip(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return assignments.startTrip(userId, id);
    }

    @PostMapping("/assignments/{id}/cod-collected")
    DeliveryViews.Job cashCollected(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return assignments.cashCollected(userId, id);
    }

    @PostMapping("/assignments/{id}/complete")
    DeliveryViews.Job complete(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
            @Valid @RequestBody Complete request) {
        AssignmentService.CodeResult result = assignments.complete(userId, id, request.otp());
        if (!result.accepted()) {
            throw new ApiException(HttpStatus.CONFLICT, "WRONG_DELIVERY_CODE", "That code is not right");
        }
        return result.job();
    }

    @GetMapping("/history")
    PageResponse<DeliveryViews.Past> history(@AuthenticationPrincipal UUID userId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return assignments.history(userId, page, size);
    }
}
