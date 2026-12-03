package com.abhikitchen.integrations;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * The contract an outside delivery company will be connected through (PRD 7.3). No provider is signed yet,
 * so nothing implements this and the third-party addresses refuse. Expect it to be refined against the
 * chosen provider's real API.
 */
public interface ThirdPartyDeliveryProvider {

    record Drop(UUID orderId, BigDecimal pickupLatitude, BigDecimal pickupLongitude, BigDecimal latitude,
            BigDecimal longitude) {
    }

    record Quote(BigDecimal fee, int pickupMinutes) {
    }

    record Booking(String externalReference, String trackingUrl) {
    }

    Quote getDeliveryQuote(Drop drop);

    Booking createDelivery(Drop drop);

    void cancelDelivery(String externalReference);

    String getDeliveryStatus(String externalReference);

    String getTrackingInformation(String externalReference);
}
