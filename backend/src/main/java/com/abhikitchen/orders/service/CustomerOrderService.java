package com.abhikitchen.orders.service;

import com.abhikitchen.addresses.service.AddressService;
import com.abhikitchen.addresses.service.AddressView;
import com.abhikitchen.cart.service.CartService;
import com.abhikitchen.cart.service.CheckoutLine;
import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.common.web.Money;
import com.abhikitchen.common.web.PageResponse;
import com.abhikitchen.coupons.service.AppliedCoupon;
import com.abhikitchen.coupons.service.CouponService;
import com.abhikitchen.menu.service.Selection;
import com.abhikitchen.orders.domain.Order;
import com.abhikitchen.orders.domain.OrderAddress;
import com.abhikitchen.orders.domain.OrderItem;
import com.abhikitchen.orders.domain.OrderItemAddon;
import com.abhikitchen.orders.domain.OrderStatus;
import com.abhikitchen.orders.domain.PaymentMethod;
import com.abhikitchen.orders.repository.OrderAddressRepository;
import com.abhikitchen.orders.repository.OrderItemAddonRepository;
import com.abhikitchen.orders.repository.OrderItemRepository;
import com.abhikitchen.orders.repository.OrderRepository;
import com.abhikitchen.orders.settings.service.KitchenSettingsService;
import com.abhikitchen.orders.settings.service.PublicSettings;
import com.abhikitchen.orders.settings.service.SettingsValues;
import com.abhikitchen.payments.service.OnlinePayments;
import com.abhikitchen.payments.service.OrderOwnership;
import com.abhikitchen.payments.service.PaymentService;
import com.abhikitchen.users.service.AccountDeleted;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A customer's own orders. Every lookup is by owner; someone else's order does not exist here. */
@Service
@Transactional
public class CustomerOrderService implements OrderOwnership {

    private static final Sort NEWEST = Sort.by(Sort.Direction.DESC, "createdAt");
    private static final int MAX_KEY_LENGTH = 100;
    /** The only method that works until the payment provider is connected. */
    private static final List<PaymentMethod> AVAILABLE = List.of(PaymentMethod.COD);

    private final OrderRepository orders;
    private final OrderItemRepository items;
    private final OrderItemAddonRepository itemAddons;
    private final OrderAddressRepository orderAddresses;
    private final OrderLifecycle lifecycle;
    private final OrderAssembler assembler;
    private final CartService cart;
    private final AddressService addresses;
    private final CouponService coupons;
    private final KitchenSettingsService settings;
    private final PaymentService payments;
    private final DeliveryOtpCipher otpCipher;
    private final SecureRandom random = new SecureRandom();

    CustomerOrderService(OrderRepository orders, OrderItemRepository items, OrderItemAddonRepository itemAddons,
            OrderAddressRepository orderAddresses, OrderLifecycle lifecycle, OrderAssembler assembler,
            CartService cart, AddressService addresses, CouponService coupons, KitchenSettingsService settings,
            PaymentService payments, DeliveryOtpCipher otpCipher) {
        this.orders = orders;
        this.items = items;
        this.itemAddons = itemAddons;
        this.orderAddresses = orderAddresses;
        this.lifecycle = lifecycle;
        this.assembler = assembler;
        this.cart = cart;
        this.addresses = addresses;
        this.coupons = coupons;
        this.settings = settings;
        this.payments = payments;
        this.otpCipher = otpCipher;
    }

    @Transactional(readOnly = true)
    public OrderViews.Quote quote(UUID customerId, OrderViews.QuoteRequest request) {
        SettingsValues configured = configured();
        if (request.addressId() != null) {
            requireDeliverable(addresses.get(customerId, request.addressId()));
        }
        BigDecimal subtotal = subtotal(priced(customerId), configured);
        AppliedCoupon coupon = blank(request.couponCode()) ? null
                : coupons.evaluate(customerId, request.couponCode(), subtotal);
        OrderTotals totals = OrderTotals.of(configured, subtotal,
                coupon == null ? BigDecimal.ZERO : coupon.discount());
        PublicSettings view = settings.publicView();
        return new OrderViews.Quote(Money.format(totals.subtotal()), Money.format(totals.discount()),
                Money.format(totals.tax()), Money.format(totals.deliveryFee()), Money.format(totals.total()),
                coupon == null ? null : coupon.code(), view.open(), AVAILABLE, view.avgPrepTimeMin());
    }

    /**
     * Turns the cart into an order. Repeating a request with the same key returns the order already made,
     * so a retry or a double tap never creates a second one.
     */
    public OrderViews.Detail place(UUID customerId, String idempotencyKey, OrderViews.PlaceRequest request) {
        if (blank(idempotencyKey) || idempotencyKey.length() > MAX_KEY_LENGTH) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "IDEMPOTENCY_KEY_REQUIRED",
                    "Send an Idempotency-Key header of up to 100 characters");
        }
        cart.hold(customerId);
        var existing = orders.findByCustomerIdAndIdempotencyKey(customerId, idempotencyKey);
        if (existing.isPresent()) {
            return assembler.detail(existing.get());
        }
        if (!AVAILABLE.contains(request.paymentMethod())) {
            throw OnlinePayments.unavailable();
        }
        SettingsValues configured = configured();
        if (!settings.publicView().open()) {
            throw refused("KITCHEN_CLOSED", "The kitchen is not taking orders right now");
        }
        AddressView address = addresses.get(customerId, request.addressId());
        requireDeliverable(address);
        List<CheckoutLine> lines = priced(customerId);
        BigDecimal subtotal = subtotal(lines, configured);
        AppliedCoupon coupon = blank(request.couponCode()) ? null
                : coupons.evaluate(customerId, request.couponCode(), subtotal);
        OrderTotals totals = OrderTotals.of(configured, subtotal,
                coupon == null ? BigDecimal.ZERO : coupon.discount());

        Order order = new Order();
        order.setCustomerId(customerId);
        order.setOrderNumber("AK-" + orders.nextNumber());
        order.setStatus(OrderStatus.PLACED);
        order.setPaymentMethod(request.paymentMethod());
        order.setCouponId(coupon == null ? null : coupon.couponId());
        order.setSubtotal(totals.subtotal());
        order.setDiscount(totals.discount());
        order.setTax(totals.tax());
        order.setDeliveryFee(totals.deliveryFee());
        order.setTotal(totals.total());
        order.setInstructions(blank(request.instructions()) ? null : request.instructions().trim());
        order.setIdempotencyKey(idempotencyKey);
        orders.saveAndFlush(order);
        // The cipher binds the code to the order id, which exists only after the first save.
        order.setDeliveryOtpEncrypted(
                otpCipher.encrypt("%04d".formatted(random.nextInt(10_000)), order.getId()));

        saveLines(order.getId(), lines);
        saveAddress(order.getId(), address);
        if (coupon != null) {
            // Re-checked under a lock; refusing here rolls the whole order back.
            coupons.redeem(customerId, coupon.code(), subtotal, order.getId());
        }
        payments.recordCashDue(order.getId(), order.getTotal());
        lifecycle.created(order, customerId);
        cart.clear(customerId);
        orders.flush();
        return assembler.detail(order);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderViews.Summary> list(UUID customerId, String group, int page, int size) {
        PageRequest request = PageResponse.request(page, size, NEWEST);
        Page<Order> found = group == null ? orders.findByCustomerId(customerId, request)
                : orders.findByCustomerIdAndStatusIn(customerId, statuses(group), request);
        return PageResponse.of(found, assembler::summaries);
    }

    @Transactional(readOnly = true)
    public OrderViews.Detail get(UUID customerId, UUID orderId) {
        return assembler.detail(own(customerId, orderId));
    }

    public OrderViews.Detail cancel(UUID customerId, UUID orderId, String reason) {
        own(customerId, orderId);
        Order order = lifecycle.lock(orderId);
        if (!OrderTransitions.customerMayCancel(order.getStatus())) {
            throw refused("TOO_LATE_TO_CANCEL", "The kitchen has taken this order. Please contact support");
        }
        lifecycle.move(order, OrderStatus.CANCELLED, customerId,
                blank(reason) ? "Cancelled by customer" : reason.trim());
        orders.flush();
        return assembler.detail(order);
    }

    /** The code the customer reads out at the door. Nobody else is ever sent it. */
    @Transactional(readOnly = true)
    public String deliveryOtp(UUID customerId, UUID orderId) {
        Order order = own(customerId, orderId);
        if (order.getStatus() == OrderStatus.PENDING_PAYMENT || !OrderTransitions.ACTIVE.contains(order.getStatus())
                || order.getDeliveryOtpEncrypted() == null) {
            throw refused("OTP_NOT_AVAILABLE", "This order has no delivery code");
        }
        return otpCipher.decrypt(order.getDeliveryOtpEncrypted(), order.getId());
    }

    /** The dishes and add-ons of an earlier order, for putting back into the cart. */
    @Transactional(readOnly = true)
    public List<PastLine> pastLines(UUID customerId, UUID orderId) {
        own(customerId, orderId);
        List<OrderItem> lines = items.findByOrderIdOrderByCreatedAtAscIdAsc(orderId);
        var extras = itemAddons.findByOrderItemIdIn(lines.stream().map(OrderItem::getId).toList());
        return lines.stream()
                .map(i -> new PastLine(i.getFoodItemId(), i.getItemName(), i.getQuantity(),
                        extras.stream()
                                .filter(a -> a.getOrderItemId().equals(i.getId()) && a.getAddonId() != null)
                                .map(OrderItemAddon::getAddonId)
                                .collect(java.util.stream.Collectors.toSet())))
                .toList();
    }

    public record PastLine(UUID foodItemId, String name, int quantity, Set<UUID> addonIds) {
    }

    @Override
    @Transactional(readOnly = true)
    public boolean owns(UUID customerId, UUID orderId) {
        return orders.existsByIdAndCustomerId(orderId, customerId);
    }

    @EventListener
    void onAccountDeleted(AccountDeleted event) {
        if (orders.existsByCustomerIdAndStatusIn(event.userId(), OrderTransitions.ACTIVE)) {
            throw refused("ORDER_IN_PROGRESS", "You can delete your account once your current order is finished");
        }
    }

    private void saveLines(UUID orderId, List<CheckoutLine> lines) {
        for (CheckoutLine line : lines) {
            Selection s = line.selection();
            OrderItem item = new OrderItem();
            item.setOrderId(orderId);
            item.setFoodItemId(s.foodItemId());
            item.setItemName(s.name());
            item.setUnitPrice(s.unitPrice());
            item.setQuantity(line.quantity());
            items.saveAndFlush(item);
            for (Selection.Extra extra : s.extras()) {
                OrderItemAddon addon = new OrderItemAddon();
                addon.setOrderItemId(item.getId());
                addon.setAddonId(extra.id());
                addon.setAddonName(extra.name());
                addon.setPrice(extra.price());
                itemAddons.save(addon);
            }
        }
    }

    private void saveAddress(UUID orderId, AddressView a) {
        OrderAddress snapshot = new OrderAddress();
        snapshot.setOrderId(orderId);
        snapshot.setAddressSnapshot(assembler.snapshot(new OrderViews.Address(a.label(), a.houseNo(), a.street(),
                a.landmark(), a.address(), a.city(), a.state(), a.pincode(), a.latitude(), a.longitude())));
        orderAddresses.save(snapshot);
    }

    private SettingsValues configured() {
        return settings.current()
                .orElseThrow(() -> refused("KITCHEN_NOT_CONFIGURED", "The kitchen is not taking orders yet"));
    }

    private List<CheckoutLine> priced(UUID customerId) {
        List<CheckoutLine> lines = cart.contents(customerId);
        if (lines.isEmpty()) {
            throw refused("CART_EMPTY", "Add something to your cart first");
        }
        lines.stream().map(CheckoutLine::selection).filter(s -> !s.orderable()).findFirst().ifPresent(s -> {
            throw refused("CART_HAS_PROBLEMS", s.problem());
        });
        return lines;
    }

    private static BigDecimal subtotal(List<CheckoutLine> lines, SettingsValues configured) {
        BigDecimal subtotal = lines.stream()
                .map(l -> l.selection().unitPrice().multiply(BigDecimal.valueOf(l.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (subtotal.compareTo(configured.minOrderValue()) < 0) {
            throw refused("BELOW_MINIMUM_ORDER", "The minimum order is " + Money.format(configured.minOrderValue()));
        }
        return subtotal;
    }

    private static void requireDeliverable(AddressView address) {
        if (!address.deliverable()) {
            throw refused("OUTSIDE_SERVICE_AREA", "We do not deliver to that address");
        }
    }

    private static Set<OrderStatus> statuses(String group) {
        return switch (group) {
            case "active" -> OrderTransitions.ACTIVE;
            case "completed" -> OrderTransitions.COMPLETED;
            case "cancelled" -> OrderTransitions.ENDED_UNDELIVERED;
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "UNKNOWN_GROUP",
                    "Use active, completed or cancelled");
        };
    }

    private Order own(UUID customerId, UUID orderId) {
        return orders.findById(orderId)
                .filter(o -> o.getCustomerId().equals(customerId))
                .orElseThrow(OrderLifecycle::notFound);
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static ApiException refused(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message);
    }
}
