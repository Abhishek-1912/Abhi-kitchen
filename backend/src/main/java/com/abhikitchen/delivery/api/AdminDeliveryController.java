package com.abhikitchen.delivery.api;

import com.abhikitchen.common.web.PageResponse;
import com.abhikitchen.delivery.service.AssignmentService;
import com.abhikitchen.delivery.service.DeliveryViews;
import com.abhikitchen.delivery.service.PartnerService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
class AdminDeliveryController {

    record Approval(@NotNull @Pattern(regexp = "APPROVED|DECLINED") String decision) {
    }

    record Status(@NotNull Boolean active) {
    }

    record Cancel(@NotBlank @Size(max = 500) String reason) {
    }

    private final PartnerService partners;
    private final AssignmentService assignments;

    AdminDeliveryController(PartnerService partners, AssignmentService assignments) {
        this.partners = partners;
        this.assignments = assignments;
    }

    @GetMapping("/partners")
    PageResponse<DeliveryViews.Partner> all(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return partners.all(page, size);
    }

    @PostMapping("/partners")
    @ResponseStatus(HttpStatus.CREATED)
    DeliveryViews.Partner create(@AuthenticationPrincipal UUID admin,
            @Valid @RequestBody DeliveryViews.NewPartner input) {
        return partners.create(admin, input);
    }

    @PutMapping("/partners/{id}/approval")
    DeliveryViews.Partner approval(@AuthenticationPrincipal UUID admin, @PathVariable UUID id,
            @Valid @RequestBody Approval request) {
        return partners.decide(admin, id, "APPROVED".equals(request.decision()));
    }

    @PatchMapping("/partners/{id}/status")
    DeliveryViews.Partner status(@AuthenticationPrincipal UUID admin, @PathVariable UUID id,
            @Valid @RequestBody Status request) {
        return partners.setActive(admin, id, request.active());
    }

    @GetMapping("/partners/{id}/deliveries")
    PageResponse<DeliveryViews.Assignment> deliveries(@PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return assignments.forPartner(id, page, size);
    }

    @PostMapping("/orders/{id}/assign-delivery")
    @ResponseStatus(HttpStatus.CREATED)
    DeliveryViews.Assignment assign(@AuthenticationPrincipal UUID admin, @PathVariable UUID id,
            @Valid @RequestBody DeliveryViews.Assign request) {
        return assignments.assign(admin, id, request);
    }

    @PostMapping("/orders/{id}/cancel-delivery")
    DeliveryViews.Assignment cancel(@AuthenticationPrincipal UUID admin, @PathVariable UUID id,
            @Valid @RequestBody Cancel request) {
        return assignments.cancel(admin, id, request.reason().trim());
    }

    /** The reason is shown to the customer as why the order was cancelled. */
    @PostMapping("/orders/{id}/delivery-failed")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void failed(@AuthenticationPrincipal UUID admin, @PathVariable UUID id, @Valid @RequestBody Cancel request) {
        assignments.fail(admin, id, request.reason().trim());
    }
}
