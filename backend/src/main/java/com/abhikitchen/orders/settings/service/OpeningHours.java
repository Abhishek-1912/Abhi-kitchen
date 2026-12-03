package com.abhikitchen.orders.settings.service;

import java.time.LocalTime;

final class OpeningHours {

    private OpeningHours() {
    }

    /** A closing time earlier than the opening time means the kitchen closes after midnight. */
    static boolean covers(LocalTime opening, LocalTime closing, LocalTime now) {
        return opening.isBefore(closing)
                ? !now.isBefore(opening) && now.isBefore(closing)
                : !now.isBefore(opening) || now.isBefore(closing);
    }

    /** Great-circle distance. Used for the delivery radius only, never for arrival times (PRD 11.4). */
    static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * 6371.0088 * Math.asin(Math.sqrt(a));
    }
}
