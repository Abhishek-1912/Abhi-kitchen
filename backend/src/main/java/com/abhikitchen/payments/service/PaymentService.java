package com.abhikitchen.payments.service;

import com.abhikitchen.common.audit.service.AuditService;
import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.common.web.Money;
import com.abhikitchen.common.web.PageResponse;
import com.abhikitchen.payments.domain.CodStatus;
import com.abhikitchen.payments.domain.Payment;
import com.abhikitchen.payments.domain.PaymentStatus;
import com.abhikitchen.payments.domain.PaymentType;
import com.abhikitchen.payments.repository.PaymentRepository;
import com.abhikitchen.payments.repository.RefundRepository;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PaymentService {

    private static final Sort NEWEST = Sort.by(Sort.Direction.DESC, "createdAt");

    private final PaymentRepository payments;
    private final RefundRepository refunds;
    private final ObjectProvider<OrderOwnership> ownership;
    private final ObjectProvider<PaymentOrders> orders;
    private final AuditService audit;

    PaymentService(PaymentRepository payments, RefundRepository refunds, ObjectProvider<OrderOwnership> ownership,
            ObjectProvider<PaymentOrders> orders, AuditService audit) {
        this.payments = payments;
        this.refunds = refunds;
        this.ownership = ownership;
        this.orders = orders;
        this.audit = audit;
    }

    /** Cash to be taken at the door. */
    public void recordCashDue(UUID orderId, BigDecimal amount) {
        Payment payment = new Payment();
        payment.setOrderId(orderId);
        payment.setProvider("CASH");
        payment.setPaymentMethod(PaymentType.COD);
        payment.setAmount(amount);
        payment.setStatus(PaymentStatus.INITIATED);
        payment.setCodStatus(CodStatus.PENDING);
        payments.save(payment);
    }

    /** The delivery partner took the cash at the door. Safe to repeat. */
    public void collectCash(UUID orderId, UUID collectedBy) {
        Payment payment = cashFor(orderId);
        if (payment.getCodStatus() == CodStatus.PENDING) {
            payment.setCodStatus(CodStatus.COLLECTED);
            payment.setStatus(PaymentStatus.CAPTURED);
            payment.setCodCollectedBy(collectedBy);
            audit.record(collectedBy, "COLLECT_CASH", "Payment", payment.getId());
        }
    }

    @Transactional(readOnly = true)
    public boolean cashOutstanding(UUID orderId) {
        return payments.findByOrderId(orderId).stream()
                .anyMatch(p -> p.getPaymentMethod() == PaymentType.COD && p.getCodStatus() == CodStatus.PENDING);
    }

    /** The order will not be delivered, so no cash is due any more. */
    public void voidCash(UUID orderId) {
        payments.findByOrderId(orderId).stream()
                .filter(p -> p.getPaymentMethod() == PaymentType.COD && p.getCodStatus() == CodStatus.PENDING)
                .forEach(p -> p.setStatus(PaymentStatus.FAILED));
    }

    @Transactional(readOnly = true)
    public Optional<PaymentViews.Payment> forOrder(UUID orderId) {
        return payments.findByOrderId(orderId).stream().findFirst().map(PaymentService::view);
    }

    @Transactional(readOnly = true)
    public PaymentViews.Payment get(UUID userId, boolean admin, UUID id) {
        Payment payment = require(id);
        if (!admin && !ownership.getObject().owns(userId, payment.getOrderId())) {
            throw notFound();
        }
        return view(payment);
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentViews.AdminPayment> all(int page, int size) {
        return PageResponse.of(payments.findAll(PageResponse.request(page, size, NEWEST)),
                list -> list.stream().map(this::adminView).toList());
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentViews.Refund> allRefunds(int page, int size) {
        return PageResponse.of(refunds.findAll(PageResponse.request(page, size, NEWEST)),
                list -> list.stream()
                        .map(r -> new PaymentViews.Refund(r.getId(), r.getPaymentId(),
                                Money.format(r.getRefundAmount()), r.getStatus().name(), r.getReason(),
                                r.getCreatedAt()))
                        .toList());
    }

    /** The admin confirms that collected cash has reached the kitchen. */
    public PaymentViews.Payment reconcileCash(UUID adminId, UUID id) {
        Payment payment = require(id);
        if (payment.getCodStatus() != CodStatus.COLLECTED) {
            throw new ApiException(HttpStatus.CONFLICT, "CASH_NOT_COLLECTED",
                    "Only cash that has been collected can be reconciled");
        }
        payment.setCodStatus(CodStatus.RECONCILED);
        audit.record(adminId, "RECONCILE_CASH", "Payment", id);
        return view(payment);
    }

    /** Refunds need the payment provider, which is not connected. Cash is never refunded through it. */
    @Transactional(readOnly = true)
    public void refund(UUID id) {
        if (require(id).getPaymentMethod() == PaymentType.COD) {
            throw new ApiException(HttpStatus.CONFLICT, "REFUND_NOT_APPLICABLE",
                    "Cash orders have nothing to refund online");
        }
        throw OnlinePayments.unavailable();
    }

    private Payment cashFor(UUID orderId) {
        return payments.findByOrderId(orderId).stream()
                .filter(p -> p.getPaymentMethod() == PaymentType.COD)
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "NOT_A_CASH_ORDER",
                        "This order is not paid in cash"));
    }

    private Payment require(UUID id) {
        return payments.findById(id).orElseThrow(PaymentService::notFound);
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "PAYMENT_NOT_FOUND", "Payment not found");
    }

    private PaymentViews.AdminPayment adminView(Payment p) {
        PaymentViews.Payment payment = view(p);
        PaymentViews.OrderRef order = orders.getObject().orderRef(p.getOrderId()).orElse(null);
        return new PaymentViews.AdminPayment(payment.id(), payment.orderId(),
                order == null ? null : order.orderNumber(), order == null ? null : order.customer(),
                payment.provider(), payment.method(), payment.amount(), payment.status(), payment.codStatus(),
                payment.createdAt());
    }

    private static PaymentViews.Payment view(Payment p) {
        return new PaymentViews.Payment(p.getId(), p.getOrderId(), p.getProvider(), p.getPaymentMethod().name(),
                Money.format(p.getAmount()), p.getStatus().name(),
                p.getCodStatus() == null ? null : p.getCodStatus().name(), p.getCreatedAt());
    }
}
