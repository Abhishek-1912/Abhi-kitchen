package com.abhikitchen.delivery.service;

import static com.abhikitchen.delivery.domain.AssignmentStatus.ACCEPTED;
import static com.abhikitchen.delivery.domain.AssignmentStatus.CANCELLED;
import static com.abhikitchen.delivery.domain.AssignmentStatus.DELIVERED;
import static com.abhikitchen.delivery.domain.AssignmentStatus.FAILED;
import static com.abhikitchen.delivery.domain.AssignmentStatus.OUT_FOR_DELIVERY;
import static com.abhikitchen.delivery.domain.AssignmentStatus.PICKED_UP;
import static com.abhikitchen.delivery.domain.AssignmentStatus.REJECTED;
import static com.abhikitchen.delivery.domain.AssignmentStatus.REQUESTED;

import com.abhikitchen.delivery.domain.AssignmentStatus;
import java.util.EnumSet;
import java.util.Set;

final class AssignmentSets {

    /** The partner is committed to the delivery: one at a time (D19), and location is collected. */
    static final Set<AssignmentStatus> UNDER_WAY = EnumSet.of(ACCEPTED, PICKED_UP, OUT_FOR_DELIVERY);
    static final Set<AssignmentStatus> OPEN = EnumSet.of(REQUESTED, ACCEPTED, PICKED_UP, OUT_FOR_DELIVERY);
    static final Set<AssignmentStatus> FINISHED = EnumSet.of(DELIVERED, REJECTED, CANCELLED, FAILED);

    private AssignmentSets() {
    }
}
