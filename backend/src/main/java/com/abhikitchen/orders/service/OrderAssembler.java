package com.abhikitchen.orders.service;

import com.abhikitchen.common.web.Money;
import com.abhikitchen.orders.domain.Order;
import com.abhikitchen.orders.domain.OrderItem;
import com.abhikitchen.orders.domain.OrderItemAddon;
import com.abhikitchen.orders.repository.OrderAddressRepository;
import com.abhikitchen.orders.repository.OrderItemAddonRepository;
import com.abhikitchen.orders.repository.OrderItemRepository;
import com.abhikitchen.orders.repository.OrderStatusHistoryRepository;
import com.abhikitchen.payments.service.PaymentService;
import com.abhikitchen.users.Role;
import com.abhikitchen.users.service.UserAccounts;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Turns stored orders into what each audience may see. */
@Component
class OrderAssembler {

    private final OrderItemRepository items;
    private final OrderItemAddonRepository addons;
    private final OrderAddressRepository addresses;
    private final OrderStatusHistoryRepository history;
    private final PaymentService payments;
    private final OrderDeliveries deliveries;
    private final UserAccounts accounts;
    private final JsonMapper json;

    OrderAssembler(OrderItemRepository items, OrderItemAddonRepository addons, OrderAddressRepository addresses,
            OrderStatusHistoryRepository history, PaymentService payments, OrderDeliveries deliveries,
            UserAccounts accounts, JsonMapper json) {
        this.items = items;
        this.addons = addons;
        this.addresses = addresses;
        this.history = history;
        this.payments = payments;
        this.deliveries = deliveries;
        this.accounts = accounts;
        this.json = json;
    }

    List<OrderViews.Summary> summaries(List<Order> orders) {
        Map<UUID, List<OrderItem>> lines = items.findByOrderIdIn(orders.stream().map(Order::getId).toList()).stream()
                .collect(Collectors.groupingBy(OrderItem::getOrderId));
        return orders.stream()
                .map(o -> new OrderViews.Summary(o.getId(), o.getOrderNumber(), o.getStatus(),
                        Money.format(o.getTotal()),
                        lines.getOrDefault(o.getId(), List.of()).stream()
                                .map(i -> i.getQuantity() + " × " + i.getItemName()).toList(),
                        o.getCreatedAt()))
                .toList();
    }

    OrderViews.Detail detail(Order o) {
        return new OrderViews.Detail(o.getId(), o.getOrderNumber(), o.getStatus(), o.getPaymentMethod(),
                Money.format(o.getSubtotal()), Money.format(o.getDiscount()), Money.format(o.getTax()),
                Money.format(o.getDeliveryFee()), Money.format(o.getTotal()), o.getInstructions(), o.getReason(),
                o.getCreatedAt(), itemsOf(o.getId()), addressOf(o.getId()), historyOf(o.getId()),
                payments.forOrder(o.getId()).orElse(null), OrderTransitions.customerMayCancel(o.getStatus()));
    }

    OrderViews.Staff staff(Order o, Role viewer) {
        boolean admin = viewer == Role.ADMIN;
        return new OrderViews.Staff(o.getId(), o.getOrderNumber(), o.getStatus(), o.getInstructions(), o.getReason(),
                o.getCreatedAt(), itemsOf(o.getId()),
                admin ? contact(o.getCustomerId()) : null,
                admin ? addressOf(o.getId()) : null,
                admin ? o.getPaymentMethod() : null,
                admin ? Money.format(o.getTotal()) : null,
                admin ? historyOf(o.getId()) : null,
                admin ? payments.forOrder(o.getId()).orElse(null) : null,
                admin ? deliveries.latestFor(o.getId()).orElse(null) : null);
    }

    String snapshot(OrderViews.Address address) {
        return json.writeValueAsString(address);
    }

    List<OrderViews.Item> itemsOf(UUID orderId) {
        List<OrderItem> lines = items.findByOrderIdOrderByCreatedAtAscIdAsc(orderId);
        Collection<UUID> ids = lines.stream().map(OrderItem::getId).toList();
        Map<UUID, List<OrderItemAddon>> extras = addons.findByOrderItemIdIn(ids).stream()
                .collect(Collectors.groupingBy(OrderItemAddon::getOrderItemId));
        return lines.stream()
                .map(i -> new OrderViews.Item(i.getFoodItemId(), i.getItemName(), i.getQuantity(),
                        Money.format(i.getUnitPrice()),
                        Money.format(i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity()))),
                        extras.getOrDefault(i.getId(), List.of()).stream()
                                .map(a -> new OrderViews.Extra(a.getAddonName(), Money.format(a.getPrice())))
                                .toList()))
                .toList();
    }

    OrderViews.Address addressOf(UUID orderId) {
        return addresses.findByOrderId(orderId)
                .map(a -> json.readValue(a.getAddressSnapshot(), OrderViews.Address.class))
                .orElse(null);
    }

    private List<OrderViews.Step> historyOf(UUID orderId) {
        return history.findByOrderIdOrderByChangedAtAsc(orderId).stream()
                .map(h -> new OrderViews.Step(h.getNewStatus(), h.getReason(), h.getChangedAt()))
                .toList();
    }

    OrderViews.Contact contact(UUID customerId) {
        return accounts.findById(customerId)
                .map(a -> new OrderViews.Contact(a.id(), a.name(), a.phone()))
                .orElse(null);
    }
}
