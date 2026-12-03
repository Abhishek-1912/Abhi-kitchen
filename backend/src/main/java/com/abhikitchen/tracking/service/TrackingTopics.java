package com.abhikitchen.tracking.service;

import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The only destinations that exist. Anything else, wildcards included, is refused. */
public final class TrackingTopics {

    public static final String KITCHEN = "/topic/kitchen/orders";

    private static final Pattern ORDER = Pattern.compile(
            "/topic/orders/([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})/tracking");

    private TrackingTopics() {
    }

    public static Optional<UUID> orderOf(String destination) {
        if (destination == null) {
            return Optional.empty();
        }
        Matcher match = ORDER.matcher(destination);
        return match.matches() ? Optional.of(UUID.fromString(match.group(1))) : Optional.empty();
    }
}
