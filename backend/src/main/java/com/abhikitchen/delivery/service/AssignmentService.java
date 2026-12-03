package com.abhikitchen.delivery.service;

import com.abhikitchen.common.audit.service.AuditService;
import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.common.web.Money;
import com.abhikitchen.common.web.PageResponse;
import com.abhikitchen.delivery.domain.ApprovalStatus;
import com.abhikitchen.delivery.domain.AssignmentStatus;
import com.abhikitchen.delivery.domain.Availability;
import com.abhikitchen.delivery.domain.DeliveryAssignment;
import com.abhikitchen.delivery.domain.DeliveryPartner;
import com.abhikitchen.delivery.repository.DeliveryAssignmentRepository;
import com.abhikitchen.orders.service.DeliveryOrders;
import com.abhikitchen.orders.service.OrderViews;
import com.abhikitchen.orders.settings.service.KitchenSettingsService;
import com.abhikitchen.orders.settings.service.SettingsValues;
import com.abhikitchen.payments.service.PaymentService;
import com.abhikitchen.users.service.UserAccount;
import com.abhikitchen.users.service.UserAccounts;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * One delivery from assignment to handover. Every change locks the order first and then reads the
 * assignment, so actions on one delivery happen one at a time.
 */
@Service
@Transactional
public class AssignmentService {

    private static final Sort NEWEST = Sort.by(Sort.Direction.DESC, "createdAt");
    private static final int MAX_CODE_ATTEMPTS = 5;
    private static final Duration CODE_LOCK = Duration.ofMinutes(5);

    /** The outcome of entering the delivery code. A wrong code is returned, not thrown, so the count is kept. */
    public record CodeResult(boolean accepted, DeliveryViews.Job job) {
    }

    private final DeliveryAssignmentRepository assignments;
    private final PartnerService partners;
    private final DeliveryOrders orders;
    private final PaymentService payments;
    private final KitchenSettingsService settings;
    private final UserAccounts accounts;
    private final AuditService audit;
    private final ApplicationEventPublisher events;

    AssignmentService(DeliveryAssignmentRepository assignments, PartnerService partners, DeliveryOrders orders,
            PaymentService payments, KitchenSettingsService settings, UserAccounts accounts, AuditService audit,
            ApplicationEventPublisher events) {
        this.assignments = assignments;
        this.partners = partners;
        this.orders = orders;
        this.payments = payments;
        this.settings = settings;
        this.accounts = accounts;
        this.audit = audit;
        this.events = events;
    }

    // ----- admin -----

    /** Manual assignment of an own partner (PRD 6.3). */
    public DeliveryViews.Assignment assign(UUID adminId, UUID orderId, DeliveryViews.Assign request) {
        DeliveryOrders.Info order = orders.hold(orderId);
        if (!"READY_FOR_PICKUP".equals(order.status())) {
            throw refused("ORDER_NOT_READY", "Only an order that is ready for pickup can be assigned");
        }
        DeliveryPartner partner = partners.lock(request.partnerId());
        if (partner.getApprovalStatus() != ApprovalStatus.APPROVED || !partner.isActive()
                || partner.getAvailabilityStatus() != Availability.ONLINE) {
            throw refused("PARTNER_UNAVAILABLE", "That partner is not approved, active and online");
        }
        requireFree(partner.getId());
        DeliveryAssignment assignment = new DeliveryAssignment();
        assignment.setOrderId(orderId);
        assignment.setPartnerId(partner.getId());
        assignment.setStatus(AssignmentStatus.REQUESTED);
        assignment.setPartnerEarning(request.earning());
        orders.assignedToOwnPartner(orderId, adminId);
        assignments.saveAndFlush(assignment);
        audit.record(adminId, "ASSIGN_DELIVERY", "DeliveryAssignment", assignment.getId());
        events.publishEvent(new DeliveryOffered(partners.userIdOf(partner.getId()), orderId));
        return adminView(assignment);
    }

    /** Takes a delivery away before the food leaves the kitchen. */
    public DeliveryViews.Assignment cancel(UUID adminId, UUID orderId, String reason) {
        orders.hold(orderId);
        DeliveryAssignment assignment = assignments.findByOrderIdAndStatusIn(orderId, AssignmentSets.OPEN)
                .orElseThrow(() -> refused("NO_DELIVERY", "This order has no delivery to cancel"));
        if (assignment.getStatus() != AssignmentStatus.REQUESTED
                && assignment.getStatus() != AssignmentStatus.ACCEPTED) {
            throw refused("ALREADY_PICKED_UP", "The food has been picked up, so the delivery cannot be cancelled");
        }
        assignment.setStatus(AssignmentStatus.CANCELLED);
        assignment.setRejectReason(reason);
        // The customer sees order history, so the admin's own wording stays on the assignment.
        orders.assignmentEnded(orderId, adminId, "Delivery being rearranged");
        audit.record(adminId, "CANCEL_DELIVERY", "DeliveryAssignment", assignment.getId());
        assignments.flush();
        return adminView(assignment);
    }

    /**
     * Ends an order whose food cannot be delivered (nobody at the door, payment refused, no partner), and
     * frees the partner. Cash already recorded as collected stays recorded, so it can be accounted for.
     */
    public void fail(UUID adminId, UUID orderId, String reason) {
        orders.hold(orderId);
        orders.deliveryFailed(orderId, adminId, reason);
        assignments.findByOrderIdAndStatusIn(orderId, AssignmentSets.OPEN).ifPresent(assignment -> {
            assignment.setStatus(AssignmentStatus.FAILED);
            assignment.setRejectReason(reason);
            audit.record(adminId, "FAIL_DELIVERY", "DeliveryAssignment", assignment.getId());
        });
    }

    @Transactional(readOnly = true)
    public PageResponse<DeliveryViews.Assignment> forPartner(UUID partnerId, int page, int size) {
        return PageResponse.of(
                assignments.findByPartnerIdAndStatusIn(partnerId, java.util.EnumSet.allOf(AssignmentStatus.class),
                        PageResponse.request(page, size, NEWEST)),
                list -> list.stream().map(this::adminView).toList());
    }

    // ----- partner -----

    @Transactional(readOnly = true)
    public List<DeliveryViews.Job> open(UUID userId) {
        DeliveryPartner partner = partners.working(userId);
        return assignments.findByPartnerIdAndStatusInOrderByCreatedAtAsc(partner.getId(), AssignmentSets.OPEN)
                .stream().map(this::job).toList();
    }

    @Transactional(readOnly = true)
    public DeliveryViews.Job get(UUID userId, UUID id) {
        DeliveryPartner partner = partners.working(userId);
        return job(assignments.findById(id)
                .filter(a -> partner.getId().equals(a.getPartnerId()))
                .orElseThrow(AssignmentService::notFound));
    }

    @Transactional(readOnly = true)
    public PageResponse<DeliveryViews.Past> history(UUID userId, int page, int size) {
        DeliveryPartner partner = partners.of(userId);
        return PageResponse.of(
                assignments.findByPartnerIdAndStatusIn(partner.getId(), AssignmentSets.FINISHED,
                        PageResponse.request(page, size, NEWEST)),
                list -> list.stream()
                        .map(a -> new DeliveryViews.Past(a.getId(), orders.info(a.getOrderId()).orderNumber(),
                                a.getStatus().name(), Money.format(a.getPartnerEarning()), a.getRejectReason(),
                                a.getCreatedAt(), a.getDeliveredAt()))
                        .toList());
    }

    public DeliveryViews.Job accept(UUID userId, UUID id) {
        DeliveryAssignment assignment = held(userId, id);
        require(assignment, AssignmentStatus.REQUESTED);
        partners.lock(assignment.getPartnerId());
        requireFree(assignment.getPartnerId());
        assignment.setStatus(AssignmentStatus.ACCEPTED);
        assignment.setAcceptedAt(Instant.now());
        audit.record(userId, "ACCEPT_DELIVERY", "DeliveryAssignment", id);
        assignments.flush();
        return job(assignment);
    }

    public void reject(UUID userId, UUID id, String reason) {
        DeliveryAssignment assignment = held(userId, id);
        require(assignment, AssignmentStatus.REQUESTED);
        assignment.setStatus(AssignmentStatus.REJECTED);
        assignment.setRejectReason(reason.trim());
        // The order goes back to the kitchen's list. The partner's reason stays on the assignment.
        orders.assignmentEnded(assignment.getOrderId(), userId, "Delivery partner declined");
        audit.record(userId, "REJECT_DELIVERY", "DeliveryAssignment", id);
    }

    public DeliveryViews.Job pickup(UUID userId, UUID id) {
        DeliveryAssignment assignment = held(userId, id);
        require(assignment, AssignmentStatus.ACCEPTED);
        assignment.setStatus(AssignmentStatus.PICKED_UP);
        assignment.setPickedUpAt(Instant.now());
        orders.pickedUp(assignment.getOrderId(), userId);
        assignments.flush();
        return job(assignment);
    }

    public DeliveryViews.Job startTrip(UUID userId, UUID id) {
        DeliveryAssignment assignment = held(userId, id);
        require(assignment, AssignmentStatus.PICKED_UP);
        assignment.setStatus(AssignmentStatus.OUT_FOR_DELIVERY);
        orders.outForDelivery(assignment.getOrderId(), userId);
        assignments.flush();
        return job(assignment);
    }

    /** D15: the partner records the cash at the door; the admin reconciles it later. */
    public DeliveryViews.Job cashCollected(UUID userId, UUID id) {
        DeliveryAssignment assignment = held(userId, id);
        require(assignment, AssignmentStatus.OUT_FOR_DELIVERY);
        payments.collectCash(assignment.getOrderId(), userId);
        return job(assignment);
    }

    /** Handover, proven by the code the customer reads out (PRD 6.5). */
    public CodeResult complete(UUID userId, UUID id, String code) {
        DeliveryAssignment assignment = held(userId, id);
        require(assignment, AssignmentStatus.OUT_FOR_DELIVERY);
        if (assignment.getOtpLockedUntil() != null && assignment.getOtpLockedUntil().isAfter(Instant.now())) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_CODE_ATTEMPTS",
                    "Too many wrong codes. Wait a few minutes and try again");
        }
        if (payments.cashOutstanding(assignment.getOrderId())) {
            throw refused("CASH_NOT_COLLECTED", "Collect the cash and record it first");
        }
        if (!orders.deliveryCodeMatches(assignment.getOrderId(), code)) {
            int attempts = assignment.getOtpAttempts() + 1;
            boolean lock = attempts >= MAX_CODE_ATTEMPTS;
            assignment.setOtpAttempts(lock ? 0 : attempts);
            assignment.setOtpLockedUntil(lock ? Instant.now().plus(CODE_LOCK) : null);
            return new CodeResult(false, null);
        }
        assignment.setStatus(AssignmentStatus.DELIVERED);
        assignment.setDeliveredAt(Instant.now());
        orders.delivered(assignment.getOrderId(), userId);
        audit.record(userId, "COMPLETE_DELIVERY", "DeliveryAssignment", id);
        assignments.flush();
        return new CodeResult(true, job(assignment));
    }

    // ----- for tracking -----

    /** The delivery now under way for this order, if a partner has accepted it. */
    @Transactional(readOnly = true)
    public Optional<DeliveryViews.Live> live(UUID orderId) {
        return assignments.findByOrderIdAndStatusIn(orderId, AssignmentSets.UNDER_WAY)
                .map(a -> {
                    UserAccount account =
                            accounts.findById(partners.userIdOf(a.getPartnerId())).orElseThrow();
                    return new DeliveryViews.Live(a.getId(), account.id(), account.name(), account.phone(),
                            a.getStatus().name());
                });
    }

    /** The delivery this partner is on now; location is accepted only while there is one. */
    @Transactional(readOnly = true)
    public Optional<Current> current(UUID userId) {
        DeliveryPartner partner = partners.working(userId);
        return assignments.findByPartnerIdAndStatusInOrderByCreatedAtAsc(partner.getId(), AssignmentSets.UNDER_WAY)
                .stream().findFirst()
                .map(a -> new Current(a.getId(), a.getOrderId(), a.getAcceptedAt()));
    }

    @Transactional(readOnly = true)
    public List<UUID> finishedAmong(Collection<UUID> assignmentIds) {
        return assignments.findAllById(assignmentIds).stream()
                .filter(a -> AssignmentSets.FINISHED.contains(a.getStatus()))
                .map(DeliveryAssignment::getId)
                .toList();
    }

    public record Current(UUID assignmentId, UUID orderId, Instant acceptedAt) {
    }

    // ----- helpers -----

    private DeliveryAssignment held(UUID userId, UUID id) {
        DeliveryPartner partner = partners.working(userId);
        UUID orderId = assignments.orderIdOf(id, partner.getId()).orElseThrow(AssignmentService::notFound);
        orders.hold(orderId);
        return assignments.findById(id).orElseThrow(AssignmentService::notFound);
    }

    private void requireFree(UUID partnerId) {
        if (assignments.existsByPartnerIdAndStatusIn(partnerId, AssignmentSets.UNDER_WAY)) {
            throw refused("PARTNER_BUSY", "Only one delivery can be under way at a time");
        }
    }

    private static void require(DeliveryAssignment assignment, AssignmentStatus expected) {
        if (assignment.getStatus() != expected) {
            throw refused("WRONG_DELIVERY_STEP",
                    "This delivery is " + assignment.getStatus().name().toLowerCase().replace('_', ' '));
        }
    }

    private DeliveryViews.Job job(DeliveryAssignment a) {
        DeliveryOrders.Info order = orders.info(a.getOrderId());
        OrderViews.Address address = orders.dropAddress(a.getOrderId());
        boolean underWay = AssignmentSets.UNDER_WAY.contains(a.getStatus());
        SettingsValues kitchen = settings.current().orElse(null);
        DeliveryViews.Pickup pickup = kitchen == null ? null : new DeliveryViews.Pickup("Abhi Kitchen",
                kitchen.kitchenLatitude(), kitchen.kitchenLongitude(), kitchen.supportPhone());
        String area = address == null || !AssignmentSets.OPEN.contains(a.getStatus()) ? null
                : String.join(", ", java.util.stream.Stream.of(address.street(), address.city(), address.pincode())
                        .filter(part -> part != null && !part.isBlank()).toList());
        return new DeliveryViews.Job(a.getId(), a.getOrderId(), order.orderNumber(), a.getStatus().name(),
                Money.format(a.getPartnerEarning()), order.paymentMethod(),
                payments.cashOutstanding(a.getOrderId()) ? order.total() : null,
                pickup, area,
                underWay ? orders.customer(a.getOrderId()) : null,
                underWay ? address : null,
                underWay ? orders.items(a.getOrderId()) : null,
                underWay ? order.instructions() : null,
                a.getCreatedAt());
    }

    private DeliveryViews.Assignment adminView(DeliveryAssignment a) {
        return new DeliveryViews.Assignment(a.getId(), a.getOrderId(), orders.info(a.getOrderId()).orderNumber(),
                a.getPartnerId(), a.getStatus().name(), Money.format(a.getPartnerEarning()), a.getRejectReason(),
                a.getCreatedAt(), a.getAcceptedAt(), a.getPickedUpAt(), a.getDeliveredAt());
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "DELIVERY_NOT_FOUND", "Delivery not found");
    }

    private static ApiException refused(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message);
    }
}
