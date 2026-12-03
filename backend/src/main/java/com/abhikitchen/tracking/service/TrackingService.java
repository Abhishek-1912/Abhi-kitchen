package com.abhikitchen.tracking.service;

import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.delivery.service.AssignmentService;
import com.abhikitchen.delivery.service.DeliveryViews;
import com.abhikitchen.orders.service.DeliveryOrders;
import com.abhikitchen.orders.service.OrderViews;
import com.abhikitchen.orders.settings.service.KitchenSettingsService;
import com.abhikitchen.tracking.domain.DeliveryLocation;
import com.abhikitchen.tracking.repository.DeliveryLocationRepository;
import com.abhikitchen.users.Role;
import com.abhikitchen.users.service.UserAccount;
import com.abhikitchen.users.service.UserAccounts;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Where the partner is, for as long as a delivery is under way and no longer (PRD 11.3). */
@Service
@Transactional
public class TrackingService {

    private static final Duration CLOCK_SLACK = Duration.ofMinutes(1);

    private final DeliveryLocationRepository locations;
    private final AssignmentService assignments;
    private final DeliveryOrders orders;
    private final KitchenSettingsService settings;
    private final UserAccounts accounts;
    private final ApplicationEventPublisher events;

    TrackingService(DeliveryLocationRepository locations, AssignmentService assignments, DeliveryOrders orders,
            KitchenSettingsService settings, UserAccounts accounts, ApplicationEventPublisher events) {
        this.locations = locations;
        this.assignments = assignments;
        this.orders = orders;
        this.settings = settings;
        this.accounts = accounts;
        this.events = events;
    }

    public void record(UUID userId, TrackingViews.Point point) {
        AssignmentService.Current current = assignments.current(userId).orElseThrow(() -> new ApiException(
                HttpStatus.CONFLICT, "NO_ACTIVE_DELIVERY", "Location is collected only during a delivery"));
        Instant now = Instant.now();
        Instant at = point.recordedAt() == null ? now : point.recordedAt();
        if (at.isAfter(now.plus(CLOCK_SLACK)) || at.isBefore(current.acceptedAt().minus(CLOCK_SLACK))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "LOCATION_TIME_INVALID",
                    "That location was not recorded during this delivery");
        }
        boolean newest = locations.findFirstByAssignmentIdOrderByRecordedAtDesc(current.assignmentId())
                .map(last -> at.isAfter(last.getRecordedAt()))
                .orElse(true);
        DeliveryLocation location = new DeliveryLocation();
        location.setAssignmentId(current.assignmentId());
        location.setLatitude(point.latitude());
        location.setLongitude(point.longitude());
        location.setAccuracy(point.accuracy());
        location.setHeading(point.heading());
        location.setRecordedAt(at);
        locations.save(location);
        // A late arrival from an offline queue is stored but must not move the map backwards.
        if (newest) {
            events.publishEvent(new LocationRecorded(current.orderId(), position(location)));
        }
    }

    @Transactional(readOnly = true)
    public TrackingViews.Tracking track(UUID viewerId, UUID orderId) {
        if (!maySee(viewerId, orderId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found");
        }
        DeliveryOrders.Info order = orders.info(orderId);
        Optional<DeliveryViews.Live> live = assignments.live(orderId);
        TrackingViews.Position position = live
                .flatMap(l -> locations.findFirstByAssignmentIdOrderByRecordedAtDesc(l.assignmentId()))
                .map(TrackingService::position)
                .orElse(null);
        TrackingViews.Place pickup = settings.current()
                .map(s -> new TrackingViews.Place(s.kitchenLatitude(), s.kitchenLongitude()))
                .orElse(null);
        OrderViews.Address drop = orders.dropAddress(orderId);
        return new TrackingViews.Tracking(orderId, order.status(),
                live.map(l -> new TrackingViews.Rider(l.partnerName(), l.partnerPhone(), l.status())).orElse(null),
                position, pickup,
                drop == null ? null : new TrackingViews.Place(drop.latitude(), drop.longitude()));
    }

    /** The admin, the customer who placed the order, or the partner now delivering it (PRD 14.9). */
    @Transactional(readOnly = true)
    public boolean maySee(UUID viewerId, UUID orderId) {
        Optional<UserAccount> viewer = accounts.findById(viewerId).filter(UserAccount::active);
        if (viewer.isEmpty()) {
            return false;
        }
        Role role = viewer.get().role();
        if (role == Role.ADMIN) {
            return orders.exists(orderId);
        }
        if (role == Role.CUSTOMER) {
            return orders.exists(orderId) && orders.info(orderId).customerId().equals(viewerId);
        }
        if (role == Role.DELIVERY_PARTNER) {
            return assignments.live(orderId).map(l -> l.partnerUserId().equals(viewerId)).orElse(false);
        }
        return false;
    }

    @Transactional(readOnly = true)
    public boolean maySeeKitchenBoard(UUID viewerId) {
        return accounts.findById(viewerId)
                .filter(UserAccount::active)
                .map(a -> a.role() == Role.ADMIN || a.role() == Role.KITCHEN_STAFF)
                .orElse(false);
    }

    /** Locations are not kept once their delivery is over. */
    @Scheduled(cron = "0 15 * * * *")
    public int purgeFinished() {
        List<UUID> held = locations.assignmentsWithLocations();
        if (held.isEmpty()) {
            return 0;
        }
        List<UUID> finished = assignments.finishedAmong(held);
        return finished.isEmpty() ? 0 : locations.deleteForAssignments(finished);
    }

    private static TrackingViews.Position position(DeliveryLocation l) {
        return new TrackingViews.Position(l.getLatitude(), l.getLongitude(), l.getAccuracy(), l.getHeading(),
                l.getRecordedAt());
    }
}
