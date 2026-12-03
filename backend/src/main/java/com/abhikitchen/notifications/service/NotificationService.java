package com.abhikitchen.notifications.service;

import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.common.web.PageResponse;
import com.abhikitchen.delivery.service.DeliveryOffered;
import com.abhikitchen.notifications.domain.DevicePlatform;
import com.abhikitchen.notifications.domain.Notification;
import com.abhikitchen.notifications.domain.NotificationToken;
import com.abhikitchen.notifications.repository.NotificationRepository;
import com.abhikitchen.notifications.repository.NotificationTokenRepository;
import com.abhikitchen.orders.service.OrderStatusChanged;
import com.abhikitchen.orders.service.OrderWatch;
import com.abhikitchen.users.service.AccountDeleted;
import com.abhikitchen.users.service.UserAccount;
import com.abhikitchen.users.service.UserAccounts;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The in-app notification list. Entries are saved in the same transaction as the change they report.
 * Phone push is not sent yet: device tokens are collected for when a push service is set up.
 */
@Service
@Transactional
public class NotificationService {

    private static final String UNACCEPTED = "ORDER_UNACCEPTED";

    public record Item(UUID id, String type, String title, String message, UUID orderId, boolean read,
            Instant createdAt) {
    }

    private final NotificationRepository notifications;
    private final NotificationTokenRepository tokens;
    private final OrderWatch orders;
    private final UserAccounts accounts;
    private final Duration alertAfter;

    NotificationService(NotificationRepository notifications, NotificationTokenRepository tokens, OrderWatch orders,
            UserAccounts accounts, @Value("${app.orders.alert-unaccepted-after}") Duration alertAfter) {
        this.notifications = notifications;
        this.tokens = tokens;
        this.orders = orders;
        this.accounts = accounts;
        this.alertAfter = alertAfter;
    }

    @Transactional(readOnly = true)
    public PageResponse<Item> list(UUID userId, int page, int size) {
        return PageResponse.of(
                notifications.findByUserId(userId,
                        PageResponse.request(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))),
                list -> list.stream().map(NotificationService::view).toList());
    }

    public Item markRead(UUID userId, UUID id) {
        Notification notification = notifications.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "NOTIFICATION_NOT_FOUND",
                        "Notification not found"));
        if (notification.getReadAt() == null) {
            notification.setReadAt(Instant.now());
        }
        return view(notification);
    }

    /** A device belongs to whoever signed in on it last. */
    public void registerDevice(UUID userId, String deviceToken, DevicePlatform platform) {
        NotificationToken token = tokens.findByDeviceToken(deviceToken).orElseGet(NotificationToken::new);
        token.setUserId(userId);
        token.setDeviceToken(deviceToken);
        token.setPlatform(platform);
        tokens.save(token);
    }

    public void removeDevice(UUID userId, String deviceToken) {
        tokens.findByDeviceToken(deviceToken)
                .filter(t -> t.getUserId().equals(userId))
                .ifPresent(tokens::delete);
    }

    @EventListener
    void onOrderChanged(OrderStatusChanged event) {
        orders.find(event.orderId()).ifPresent(order ->
                OrderMessages.forChange(order.orderNumber(), event.previous(), event.status())
                        .ifPresent(m -> save(order.customerId(), "ORDER_" + event.status(), m.title(), m.text(),
                                order.id())));
    }

    @EventListener
    void onDeliveryOffered(DeliveryOffered event) {
        orders.find(event.orderId()).ifPresent(order -> save(event.partnerUserId(), "DELIVERY_OFFERED",
                "New delivery", order.orderNumber() + " is waiting for you to accept", order.id()));
    }

    /** D16: tell the people who can accept it. Nothing is rejected automatically. */
    @Scheduled(fixedDelayString = "PT1M", initialDelayString = "PT1M")
    public int alertUnaccepted() {
        int raised = 0;
        var waiting = orders.unacceptedSince(Instant.now().minus(alertAfter));
        if (waiting.isEmpty()) {
            return 0;
        }
        var deciders = accounts.orderDeciders();
        for (OrderWatch.Fact order : waiting) {
            for (UserAccount person : deciders) {
                if (!notifications.existsByUserIdAndOrderIdAndType(person.id(), order.id(), UNACCEPTED)) {
                    save(person.id(), UNACCEPTED, "Order waiting",
                            order.orderNumber() + " has not been accepted yet", order.id());
                    raised++;
                }
            }
        }
        return raised;
    }

    @EventListener
    void onAccountDeleted(AccountDeleted event) {
        notifications.deleteForUser(event.userId());
        tokens.deleteForUser(event.userId());
    }

    private void save(UUID userId, String type, String title, String message, UUID orderId) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setOrderId(orderId);
        notifications.save(notification);
    }

    private static Item view(Notification n) {
        return new Item(n.getId(), n.getType(), n.getTitle(), n.getMessage(), n.getOrderId(), n.getReadAt() != null,
                n.getCreatedAt());
    }
}
