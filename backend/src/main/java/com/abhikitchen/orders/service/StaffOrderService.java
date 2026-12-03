package com.abhikitchen.orders.service;

import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.common.web.PageResponse;
import com.abhikitchen.orders.domain.Order;
import com.abhikitchen.orders.domain.OrderStatus;
import com.abhikitchen.orders.repository.OrderRepository;
import com.abhikitchen.users.Role;
import com.abhikitchen.users.service.UserAccount;
import com.abhikitchen.users.service.UserAccounts;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Orders as the admin and the kitchen work with them. */
@Service
@Transactional
public class StaffOrderService {

    private static final ZoneId KITCHEN_ZONE = ZoneId.of("Asia/Kolkata");
    private static final Sort NEWEST = Sort.by(Sort.Direction.DESC, "createdAt");
    /** What may be set by hand. Delivery statuses come from the delivery flow, refunds from payments. */
    private static final Set<OrderStatus> KITCHEN_TARGETS = EnumSet.of(
            OrderStatus.ACCEPTED, OrderStatus.REJECTED, OrderStatus.PREPARING, OrderStatus.READY_FOR_PICKUP);

    private final OrderRepository orders;
    private final OrderLifecycle lifecycle;
    private final OrderAssembler assembler;
    private final UserAccounts accounts;

    StaffOrderService(OrderRepository orders, OrderLifecycle lifecycle, OrderAssembler assembler,
            UserAccounts accounts) {
        this.orders = orders;
        this.lifecycle = lifecycle;
        this.assembler = assembler;
        this.accounts = accounts;
    }

    /** Dates are Indian calendar days, both inclusive. */
    @Transactional(readOnly = true)
    public PageResponse<OrderViews.Staff> list(UUID actorId, OrderStatus status, LocalDate from, LocalDate to,
            int page, int size) {
        Role role = actor(actorId).role();
        Instant start = from == null ? Instant.EPOCH : from.atStartOfDay(KITCHEN_ZONE).toInstant();
        Instant end = (to == null ? LocalDate.now(KITCHEN_ZONE) : to).plusDays(1)
                .atStartOfDay(KITCHEN_ZONE).toInstant();
        Set<OrderStatus> wanted = status == null ? EnumSet.allOf(OrderStatus.class) : EnumSet.of(status);
        return PageResponse.of(
                orders.findByStatusInAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(wanted, start, end,
                        PageResponse.request(page, size, NEWEST)),
                list -> list.stream().map(o -> assembler.staff(o, role)).toList());
    }

    /** Orders the kitchen still has to deal with, longest waiting first. */
    @Transactional(readOnly = true)
    public List<OrderViews.Staff> board(UUID actorId) {
        Role role = actor(actorId).role();
        return orders.findByStatusInOrderByCreatedAtAsc(OrderTransitions.KITCHEN_BOARD).stream()
                .map(o -> assembler.staff(o, role))
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderViews.Staff get(UUID actorId, UUID orderId) {
        Order order = orders.findById(orderId).orElseThrow(OrderLifecycle::notFound);
        return assembler.staff(order, actor(actorId).role());
    }

    public OrderViews.Staff changeStatus(UUID actorId, UUID orderId, OrderStatus to, String reason) {
        if (!KITCHEN_TARGETS.contains(to)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "STATUS_NOT_SETTABLE",
                    "That status cannot be set here");
        }
        UserAccount actor = actor(actorId);
        boolean decides = to == OrderStatus.ACCEPTED || to == OrderStatus.REJECTED;
        if (decides && actor.role() != Role.ADMIN && !actor.canAcceptRejectOrders()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You cannot accept or reject orders");
        }
        String why = reason == null || reason.isBlank() ? null : reason.trim();
        if (to == OrderStatus.REJECTED && why == null) {
            throw reasonRequired();
        }
        Order order = lifecycle.lock(orderId);
        lifecycle.move(order, to, actorId, why);
        orders.flush();
        return assembler.staff(order, actor.role());
    }

    public OrderViews.Staff cancel(UUID adminId, UUID orderId, String reason) {
        if (reason == null || reason.isBlank()) {
            throw reasonRequired();
        }
        Order order = lifecycle.lock(orderId);
        lifecycle.move(order, OrderStatus.CANCELLED, adminId, reason.trim());
        orders.flush();
        return assembler.staff(order, Role.ADMIN);
    }

    private UserAccount actor(UUID id) {
        return accounts.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Unknown account"));
    }

    private static ApiException reasonRequired() {
        return new ApiException(HttpStatus.BAD_REQUEST, "REASON_REQUIRED", "Give a reason");
    }
}
