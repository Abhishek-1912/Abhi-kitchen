package com.abhikitchen.orders.service;

import com.abhikitchen.common.audit.service.AuditService;
import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.coupons.service.CouponService;
import com.abhikitchen.orders.domain.Order;
import com.abhikitchen.orders.domain.OrderStatus;
import com.abhikitchen.orders.domain.OrderStatusHistory;
import com.abhikitchen.orders.repository.OrderRepository;
import com.abhikitchen.orders.repository.OrderStatusHistoryRepository;
import com.abhikitchen.payments.service.PaymentService;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Every status change goes through here, so history, coupons, cash and the audit log stay in step. */
@Component
class OrderLifecycle {

    private final OrderRepository orders;
    private final OrderStatusHistoryRepository history;
    private final CouponService coupons;
    private final PaymentService payments;
    private final AuditService audit;

    OrderLifecycle(OrderRepository orders, OrderStatusHistoryRepository history, CouponService coupons,
            PaymentService payments, AuditService audit) {
        this.orders = orders;
        this.history = history;
        this.coupons = coupons;
        this.payments = payments;
        this.audit = audit;
    }

    Order lock(UUID orderId) {
        return orders.lockById(orderId).orElseThrow(OrderLifecycle::notFound);
    }

    void created(Order order, UUID actorId) {
        record(order.getId(), null, order.getStatus(), actorId, null);
        audit.record(actorId, "PLACE_ORDER", "Order", order.getId());
    }

    /** {@code order} must be locked by the caller. */
    void move(Order order, OrderStatus to, UUID actorId, String reason) {
        OrderStatus from = order.getStatus();
        if (!OrderTransitions.allowed(from, to)) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_STATUS_CHANGE",
                    "An order that is " + words(from) + " cannot become " + words(to));
        }
        order.setStatus(to);
        if (to == OrderStatus.CANCELLED || to == OrderStatus.REJECTED) {
            order.setReason(reason);
            coupons.release(order.getId());
            payments.voidCash(order.getId());
        }
        record(order.getId(), from, to, actorId, reason);
        audit.record(actorId, "ORDER_" + to.name(), "Order", order.getId());
    }

    static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found");
    }

    private void record(UUID orderId, OrderStatus from, OrderStatus to, UUID actorId, String reason) {
        OrderStatusHistory entry = new OrderStatusHistory();
        entry.setOrderId(orderId);
        entry.setOldStatus(from);
        entry.setNewStatus(to);
        entry.setChangedBy(actorId);
        entry.setReason(reason);
        history.save(entry);
    }

    private static String words(OrderStatus status) {
        return status.name().toLowerCase().replace('_', ' ');
    }
}
