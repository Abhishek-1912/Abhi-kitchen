package com.abhikitchen.orders.service;

import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.common.web.Money;
import com.abhikitchen.orders.domain.DeliveryMode;
import com.abhikitchen.orders.domain.Order;
import com.abhikitchen.orders.domain.OrderStatus;
import com.abhikitchen.orders.repository.OrderRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What delivery and tracking may ask of, and do to, an order. */
@Service
@Transactional
public class DeliveryOrders {

    public record Info(UUID id, UUID customerId, String orderNumber, String status, String paymentMethod,
            String total, String instructions) {
    }

    private final OrderRepository orders;
    private final OrderLifecycle lifecycle;
    private final OrderAssembler assembler;
    private final DeliveryOtpCipher otpCipher;

    DeliveryOrders(OrderRepository orders, OrderLifecycle lifecycle, OrderAssembler assembler,
            DeliveryOtpCipher otpCipher) {
        this.orders = orders;
        this.lifecycle = lifecycle;
        this.assembler = assembler;
        this.otpCipher = otpCipher;
    }

    @Transactional(readOnly = true)
    public Info info(UUID orderId) {
        return info(orders.findById(orderId).orElseThrow(OrderLifecycle::notFound));
    }

    @Transactional(readOnly = true)
    public boolean exists(UUID orderId) {
        return orders.existsById(orderId);
    }

    @Transactional(readOnly = true)
    public List<OrderViews.Item> items(UUID orderId) {
        return assembler.itemsOf(orderId);
    }

    @Transactional(readOnly = true)
    public OrderViews.Address dropAddress(UUID orderId) {
        return assembler.addressOf(orderId);
    }

    @Transactional(readOnly = true)
    public OrderViews.Contact customer(UUID orderId) {
        return assembler.contact(info(orderId).customerId());
    }

    /**
     * Holds the order until the surrounding transaction ends. Everything that changes a delivery takes this
     * first, so two actions on one order cannot interleave.
     */
    public Info hold(UUID orderId) {
        return info(lifecycle.lock(orderId));
    }

    public void assignedToOwnPartner(UUID orderId, UUID adminId) {
        Order order = lifecycle.lock(orderId);
        lifecycle.move(order, OrderStatus.DELIVERY_ASSIGNED, adminId, null);
        order.setDeliveryMode(DeliveryMode.OWN_DELIVERY);
    }

    public void assignmentEnded(UUID orderId, UUID actorId, String reason) {
        Order order = lifecycle.lock(orderId);
        lifecycle.move(order, OrderStatus.READY_FOR_PICKUP, actorId, reason);
        order.setDeliveryMode(null);
    }

    public void pickedUp(UUID orderId, UUID actorId) {
        lifecycle.move(lifecycle.lock(orderId), OrderStatus.PICKED_UP, actorId, null);
    }

    public void outForDelivery(UUID orderId, UUID actorId) {
        lifecycle.move(lifecycle.lock(orderId), OrderStatus.OUT_FOR_DELIVERY, actorId, null);
    }

    @Transactional(readOnly = true)
    public boolean deliveryCodeMatches(UUID orderId, String code) {
        Order order = orders.findById(orderId).orElseThrow(OrderLifecycle::notFound);
        if (order.getDeliveryOtpEncrypted() == null) {
            throw new ApiException(HttpStatus.CONFLICT, "OTP_NOT_AVAILABLE", "This order has no delivery code");
        }
        return MessageDigest.isEqual(
                otpCipher.decrypt(order.getDeliveryOtpEncrypted(), orderId).getBytes(StandardCharsets.UTF_8),
                code.getBytes(StandardCharsets.UTF_8));
    }

    public void delivered(UUID orderId, UUID actorId) {
        lifecycle.move(lifecycle.lock(orderId), OrderStatus.DELIVERED, actorId, null);
    }

    public void deliveryFailed(UUID orderId, UUID adminId, String reason) {
        lifecycle.failDelivery(lifecycle.lock(orderId), adminId, reason);
    }

    private static Info info(Order o) {
        return new Info(o.getId(), o.getCustomerId(), o.getOrderNumber(), o.getStatus().name(),
                o.getPaymentMethod().name(), Money.format(o.getTotal()), o.getInstructions());
    }
}
