package com.abhikitchen.delivery.service;

import com.abhikitchen.common.web.Money;
import com.abhikitchen.delivery.domain.DeliveryAssignment;
import com.abhikitchen.delivery.repository.DeliveryAssignmentRepository;
import com.abhikitchen.delivery.repository.DeliveryPartnerRepository;
import com.abhikitchen.orders.service.OrderDeliveries;
import com.abhikitchen.orders.service.OrderViews;
import com.abhikitchen.users.service.UserAccount;
import com.abhikitchen.users.service.UserAccounts;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Tells the admin's order views who is delivering. Reads only, so it needs none of the delivery workflow. */
@Component
class LatestOrderDeliveries implements OrderDeliveries {

    private final DeliveryAssignmentRepository assignments;
    private final DeliveryPartnerRepository partners;
    private final UserAccounts accounts;

    LatestOrderDeliveries(DeliveryAssignmentRepository assignments, DeliveryPartnerRepository partners,
            UserAccounts accounts) {
        this.assignments = assignments;
        this.partners = partners;
        this.accounts = accounts;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OrderViews.Delivery> latestFor(UUID orderId) {
        return assignments.findFirstByOrderIdOrderByCreatedAtDescIdDesc(orderId).map(this::view);
    }

    private OrderViews.Delivery view(DeliveryAssignment a) {
        UserAccount partner = Optional.ofNullable(a.getPartnerId())
                .flatMap(partners::findById)
                .flatMap(p -> accounts.findById(p.getUserId()))
                .orElse(null);
        return new OrderViews.Delivery(a.getId(), a.getPartnerId(), partner == null ? null : partner.name(),
                partner == null ? null : partner.phone(), a.getStatus().name(),
                a.getPartnerEarning() == null ? null : Money.format(a.getPartnerEarning()), a.getRejectReason(),
                a.getCreatedAt(), a.getDeliveredAt());
    }
}
