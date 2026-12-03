package com.abhikitchen.orders.api;

import com.abhikitchen.common.web.PageResponse;
import com.abhikitchen.orders.domain.OrderStatus;
import com.abhikitchen.orders.service.OrderViews;
import com.abhikitchen.orders.service.StaffOrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
class StaffOrderController {

    record StatusChange(@NotNull OrderStatus status, @Size(max = 500) String reason) {
    }

    record Cancel(@Size(max = 500) String reason) {
    }

    private final StaffOrderService orders;

    StaffOrderController(StaffOrderService orders) {
        this.orders = orders;
    }

    @GetMapping("/orders")
    PageResponse<OrderViews.Staff> list(@AuthenticationPrincipal UUID actor,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return orders.list(actor, status, from, to, page, size);
    }

    @GetMapping("/orders/{id}")
    OrderViews.Staff get(@AuthenticationPrincipal UUID actor, @PathVariable UUID id) {
        return orders.get(actor, id);
    }

    @GetMapping("/kitchen/orders")
    List<OrderViews.Staff> board(@AuthenticationPrincipal UUID actor) {
        return orders.board(actor);
    }

    @PutMapping("/orders/{id}/status")
    OrderViews.Staff status(@AuthenticationPrincipal UUID actor, @PathVariable UUID id,
            @Valid @RequestBody StatusChange request) {
        return orders.changeStatus(actor, id, request.status(), request.reason());
    }

    @PostMapping("/orders/{id}/cancel")
    OrderViews.Staff cancel(@AuthenticationPrincipal UUID admin, @PathVariable UUID id,
            @Valid @RequestBody Cancel request) {
        return orders.cancel(admin, id, request.reason());
    }
}
