package com.abhikitchen.orders.api;

import com.abhikitchen.common.web.PageResponse;
import com.abhikitchen.orders.service.CustomerOrderService;
import com.abhikitchen.orders.service.OrderViews;
import com.abhikitchen.orders.service.ReorderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
class OrderController {

    record Cancel(@Size(max = 500) String reason) {
    }

    record DeliveryCode(String otp) {
    }

    private final CustomerOrderService orders;
    private final ReorderService reorders;

    OrderController(CustomerOrderService orders, ReorderService reorders) {
        this.orders = orders;
        this.reorders = reorders;
    }

    @PostMapping("/quote")
    OrderViews.Quote quote(@AuthenticationPrincipal UUID userId,
            @Valid @RequestBody OrderViews.QuoteRequest request) {
        return orders.quote(userId, request);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    OrderViews.Detail place(@AuthenticationPrincipal UUID userId,
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            @Valid @RequestBody OrderViews.PlaceRequest request) {
        return orders.place(userId, key, request);
    }

    @GetMapping
    PageResponse<OrderViews.Summary> list(@AuthenticationPrincipal UUID userId,
            @RequestParam(required = false) String group, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return orders.list(userId, group, page, size);
    }

    @GetMapping("/{id}")
    OrderViews.Detail get(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return orders.get(userId, id);
    }

    @PostMapping("/{id}/cancel")
    OrderViews.Detail cancel(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
            @Valid @RequestBody(required = false) Cancel request) {
        return orders.cancel(userId, id, request == null ? null : request.reason());
    }

    @PostMapping("/{id}/reorder")
    ReorderService.Reordered reorder(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return reorders.reorder(userId, id);
    }

    @GetMapping("/{id}/delivery-otp")
    ResponseEntity<DeliveryCode> deliveryOtp(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new DeliveryCode(orders.deliveryOtp(userId, id)));
    }
}
