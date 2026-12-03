package com.abhikitchen.tracking.service;

import java.util.UUID;

record LocationRecorded(UUID orderId, TrackingViews.Position position) {
}
