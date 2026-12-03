package com.abhikitchen;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.abhikitchen.addresses.domain.UserAddress;
import com.abhikitchen.auth.domain.OtpVerification;
import com.abhikitchen.auth.domain.RefreshToken;
import com.abhikitchen.cart.domain.Cart;
import com.abhikitchen.cart.domain.CartItem;
import com.abhikitchen.cart.domain.CartItemAddon;
import com.abhikitchen.categories.domain.FoodCategory;
import com.abhikitchen.common.audit.domain.AuditLog;
import com.abhikitchen.common.outbox.domain.OutboxEvent;
import com.abhikitchen.coupons.domain.Banner;
import com.abhikitchen.coupons.domain.Coupon;
import com.abhikitchen.coupons.domain.CouponUsage;
import com.abhikitchen.coupons.domain.DiscountType;
import com.abhikitchen.delivery.domain.AssignmentStatus;
import com.abhikitchen.delivery.domain.DeliveryAssignment;
import com.abhikitchen.delivery.domain.DeliveryEvent;
import com.abhikitchen.delivery.domain.DeliveryPartner;
import com.abhikitchen.delivery.domain.DeliveryProviderConfig;
import com.abhikitchen.menu.domain.FoodAddon;
import com.abhikitchen.menu.domain.FoodAddonGroup;
import com.abhikitchen.menu.domain.FoodItem;
import com.abhikitchen.menu.domain.FoodItemAddon;
import com.abhikitchen.notifications.domain.DevicePlatform;
import com.abhikitchen.notifications.domain.Notification;
import com.abhikitchen.notifications.domain.NotificationToken;
import com.abhikitchen.orders.domain.Order;
import com.abhikitchen.orders.domain.OrderAddress;
import com.abhikitchen.orders.domain.OrderItem;
import com.abhikitchen.orders.domain.OrderItemAddon;
import com.abhikitchen.orders.domain.OrderStatus;
import com.abhikitchen.orders.domain.OrderStatusHistory;
import com.abhikitchen.orders.domain.PaymentMethod;
import com.abhikitchen.orders.repository.OrderRepository;
import com.abhikitchen.orders.settings.domain.KitchenSettings;
import com.abhikitchen.payments.domain.Payment;
import com.abhikitchen.payments.domain.PaymentStatus;
import com.abhikitchen.payments.domain.PaymentType;
import com.abhikitchen.payments.domain.PaymentWebhook;
import com.abhikitchen.payments.domain.Refund;
import com.abhikitchen.payments.domain.RefundStatus;
import com.abhikitchen.reviews.domain.Review;
import com.abhikitchen.tracking.domain.DeliveryLocation;
import com.abhikitchen.users.ContactChannel;
import com.abhikitchen.users.Role;
import com.abhikitchen.users.domain.StaffPermission;
import com.abhikitchen.users.domain.User;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** Hibernate validates every mapping against the migrated schema at startup; these tests add data and rules. */
@Transactional
class DatabaseTest extends PostgresTest {

    @Autowired
    EntityManager em;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    OrderRepository orders;

    private final List<Object[]> saved = new ArrayList<>();

    /** Other tests commit a settings row; removing it here is rolled back afterwards. */
    @BeforeEach
    void noKitchenSettings() {
        jdbc.update("DELETE FROM kitchen_settings");
    }

    private <T> T save(T entity) {
        em.persist(entity);
        em.flush();
        saved.add(new Object[] {entity.getClass(), em.getEntityManagerFactory().getPersistenceUnitUtil().getIdentifier(entity)});
        return entity;
    }

    private static BigDecimal rs(String value) {
        return new BigDecimal(value);
    }

    @Test
    void schemaHasTheThirtyFiveApprovedTables() {
        Integer count = jdbc.queryForObject("SELECT count(*) FROM information_schema.tables "
                + "WHERE table_schema = 'public' AND table_name <> 'flyway_schema_history'", Integer.class);
        assertThat(count).isEqualTo(35);
    }

    @Test
    void everyEntityCanBeSavedAndReadBack() {
        Graph g = graph();
        em.clear();
        assertThat(saved).hasSize(35);
        for (Object[] row : saved) {
            assertThat(em.find((Class<?>) row[0], row[1])).as(((Class<?>) row[0]).getSimpleName()).isNotNull();
        }
        assertThat(orders.findByCustomerIdAndIdempotencyKey(g.customer, "key-1")).isPresent();
    }

    @Test
    void repeatedIdempotencyKeyCannotCreateASecondOrder() {
        Graph g = graph();
        assertThatThrownBy(() -> save(order(g.customer, "AK-2", "key-1"))).hasMessageContaining("uq_orders_idempotency");
    }

    @Test
    void orderTotalMustAddUp() {
        Graph g = graph();
        Order wrong = order(g.customer, "AK-3", "key-3");
        wrong.setTotal(rs("1.00"));
        assertThatThrownBy(() -> save(wrong)).hasMessageContaining("ck_orders_total");
    }

    @Test
    void ratingMustBeOneToFive() {
        Graph g = graph();
        assertThatThrownBy(() -> jdbc.update("UPDATE reviews SET rating = 6 WHERE order_id = ?", g.order))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void assignmentNeedsExactlyOneCarrier() {
        Graph g = graph();
        assertThatThrownBy(() -> jdbc.update("UPDATE delivery_assignments SET provider_id = ?", g.provider))
                .hasMessageContaining("ck_assignment_carrier");
    }

    @Test
    void orderCannotHaveTwoLiveAssignments() {
        Graph g = graph();
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO delivery_assignments (order_id, provider_id, status) VALUES (?, ?, 'REQUESTED')",
                g.order, g.provider)).hasMessageContaining("uq_assignment_live_order");
    }

    @Test
    void customerHasOnlyOneDefaultAddress() {
        Graph g = graph();
        assertThatThrownBy(() -> save(address(g.customer))).hasMessageContaining("uq_user_addresses_default");
    }

    @Test
    void repeatedPaymentWebhookIsRejected() {
        graph();
        assertThatThrownBy(() -> save(webhook())).hasMessageContaining("provider_event_id");
    }

    private record Graph(UUID customer, UUID order, UUID provider) {
    }

    private static UserAddress address(UUID customer) {
        UserAddress a = new UserAddress();
        a.setUserId(customer);
        a.setAddress("Test address");
        a.setCity("Bengaluru");
        a.setState("Karnataka");
        a.setPincode("560038");
        a.setLatitude(rs("12.971600"));
        a.setLongitude(rs("77.641200"));
        a.setDefault(true);
        return a;
    }

    private static Order order(UUID customer, String number, String key) {
        Order o = new Order();
        o.setCustomerId(customer);
        o.setOrderNumber(number);
        o.setStatus(OrderStatus.PLACED);
        o.setPaymentMethod(PaymentMethod.COD);
        o.setSubtotal(rs("100.00"));
        o.setTax(rs("5.00"));
        o.setDiscount(rs("10.00"));
        o.setDeliveryFee(rs("30.00"));
        o.setTotal(rs("125.00"));
        o.setIdempotencyKey(key);
        return o;
    }

    private static PaymentWebhook webhook() {
        PaymentWebhook w = new PaymentWebhook();
        w.setProviderEventId("evt_1");
        w.setEventType("payment.captured");
        w.setPayload("{\"id\":\"evt_1\"}");
        w.setSignatureValid(true);
        return w;
    }

    private Graph graph() {
        User u = new User();
        u.setName("Test Customer");
        u.setPhone("+910000000000");
        u.setRole(Role.CUSTOMER);
        UUID user = save(u).getId();

        StaffPermission sp = new StaffPermission();
        sp.setUserId(user);
        save(sp);
        save(address(user));

        OtpVerification otp = new OtpVerification();
        otp.setDestination(u.getPhone());
        otp.setChannel(ContactChannel.MOBILE);
        otp.setOtpHash("hash");
        otp.setPurpose("LOGIN");
        otp.setExpiresAt(Instant.now().plusSeconds(300));
        save(otp);

        RefreshToken rt = new RefreshToken();
        rt.setUserId(user);
        rt.setTokenHash("token-hash");
        rt.setExpiresAt(Instant.now().plusSeconds(300));
        save(rt);

        FoodCategory c = new FoodCategory();
        c.setName("Category");
        UUID category = save(c).getId();

        FoodItem f = new FoodItem();
        f.setCategoryId(category);
        f.setName("Dish");
        f.setPrice(rs("100.00"));
        f.setVeg(true);
        f.setPreparationTimeMin(20);
        UUID food = save(f).getId();

        FoodAddonGroup group = new FoodAddonGroup();
        group.setName("Extras");
        UUID groupId = save(group).getId();

        FoodAddon addon = new FoodAddon();
        addon.setGroupId(groupId);
        addon.setName("Extra");
        addon.setPrice(rs("20.00"));
        UUID addonId = save(addon).getId();

        FoodItemAddon link = new FoodItemAddon();
        link.setFoodItemId(food);
        link.setAddonId(addonId);
        save(link);

        Cart cart = new Cart();
        cart.setCustomerId(user);
        UUID cartId = save(cart).getId();
        CartItem ci = new CartItem();
        ci.setCartId(cartId);
        ci.setFoodItemId(food);
        ci.setQuantity(1);
        UUID cartItem = save(ci).getId();
        CartItemAddon cia = new CartItemAddon();
        cia.setCartItemId(cartItem);
        cia.setAddonId(addonId);
        save(cia);

        Coupon coupon = new Coupon();
        coupon.setCode("TEST10");
        coupon.setDiscountType(DiscountType.FLAT);
        coupon.setDiscountValue(rs("10.00"));
        coupon.setStartDate(Instant.now());
        coupon.setExpiryDate(Instant.now().plusSeconds(3600));
        UUID couponId = save(coupon).getId();

        Order o = order(user, "AK-1", "key-1");
        o.setCouponId(couponId);
        UUID orderId = save(o).getId();

        OrderItem item = new OrderItem();
        item.setOrderId(orderId);
        item.setFoodItemId(food);
        item.setItemName("Dish");
        item.setUnitPrice(rs("100.00"));
        item.setQuantity(1);
        UUID itemId = save(item).getId();
        OrderItemAddon oia = new OrderItemAddon();
        oia.setOrderItemId(itemId);
        oia.setAddonId(addonId);
        oia.setAddonName("Extra");
        oia.setPrice(rs("20.00"));
        save(oia);
        OrderAddress oa = new OrderAddress();
        oa.setOrderId(orderId);
        oa.setAddressSnapshot("{\"city\":\"Bengaluru\"}");
        save(oa);
        OrderStatusHistory h = new OrderStatusHistory();
        h.setOrderId(orderId);
        h.setNewStatus(OrderStatus.PLACED);
        save(h);

        CouponUsage usage = new CouponUsage();
        usage.setCouponId(couponId);
        usage.setCustomerId(user);
        usage.setOrderId(orderId);
        save(usage);
        Banner banner = new Banner();
        banner.setImageUrl("https://example.test/banner.png");
        banner.setTitle("Banner");
        save(banner);

        KitchenSettings settings = new KitchenSettings();
        settings.setOpeningTime(LocalTime.of(11, 0));
        settings.setClosingTime(LocalTime.of(23, 0));
        settings.setServiceRadiusKm(rs("5.00"));
        settings.setMinOrderValue(rs("0.00"));
        settings.setAvgPrepTimeMin(20);
        settings.setDeliveryCharge(rs("30.00"));
        settings.setTaxRate(rs("5.00"));
        settings.setKitchenLatitude(rs("12.971600"));
        settings.setKitchenLongitude(rs("77.641200"));
        save(settings);

        Payment payment = new Payment();
        payment.setOrderId(orderId);
        payment.setProvider("RAZORPAY");
        payment.setPaymentMethod(PaymentType.UPI);
        payment.setAmount(rs("125.00"));
        payment.setStatus(PaymentStatus.CAPTURED);
        UUID paymentId = save(payment).getId();
        Refund refund = new Refund();
        refund.setPaymentId(paymentId);
        refund.setRefundAmount(rs("125.00"));
        refund.setStatus(RefundStatus.PENDING);
        save(refund);
        save(webhook());

        Review review = new Review();
        review.setOrderId(orderId);
        review.setCustomerId(user);
        review.setRating(5);
        save(review);

        DeliveryPartner partner = new DeliveryPartner();
        partner.setUserId(user);
        partner.setVehicleType("SCOOTER");
        UUID partnerId = save(partner).getId();
        DeliveryProviderConfig provider = new DeliveryProviderConfig();
        provider.setProviderName("Test provider");
        UUID providerId = save(provider).getId();
        DeliveryAssignment assignment = new DeliveryAssignment();
        assignment.setOrderId(orderId);
        assignment.setPartnerId(partnerId);
        assignment.setStatus(AssignmentStatus.ACCEPTED);
        UUID assignmentId = save(assignment).getId();
        DeliveryLocation location = new DeliveryLocation();
        location.setAssignmentId(assignmentId);
        location.setLatitude(rs("12.971600"));
        location.setLongitude(rs("77.641200"));
        location.setRecordedAt(Instant.now());
        save(location);
        DeliveryEvent event = new DeliveryEvent();
        event.setAssignmentId(assignmentId);
        event.setEventType("PICKED_UP");
        save(event);

        Notification n = new Notification();
        n.setUserId(user);
        n.setType("ORDER");
        n.setTitle("Title");
        n.setMessage("Message");
        save(n);
        NotificationToken token = new NotificationToken();
        token.setUserId(user);
        token.setDeviceToken("device-token");
        token.setPlatform(DevicePlatform.ANDROID);
        save(token);

        AuditLog audit = new AuditLog();
        audit.setActorId(user);
        audit.setAction("CREATE");
        audit.setEntityType("Order");
        audit.setEntityId(orderId);
        save(audit);
        OutboxEvent outbox = new OutboxEvent();
        outbox.setEventType("PUSH");
        outbox.setPayload("{}");
        save(outbox);

        return new Graph(user, orderId, providerId);
    }
}
