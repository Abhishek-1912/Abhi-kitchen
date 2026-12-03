package com.abhikitchen.delivery.api;

import com.abhikitchen.common.error.ApiException;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Third-party delivery addresses, switched off until a provider is signed (PRD 7). */
@RestController
@RequestMapping("/api/v1")
class ThirdPartyDeliveryController {

    @PostMapping("/admin/orders/{id}/third-party-quote")
    void quote(@PathVariable UUID id) {
        throw unavailable();
    }

    @PostMapping("/admin/orders/{id}/third-party-delivery")
    void book(@PathVariable UUID id) {
        throw unavailable();
    }

    /** Nothing is read or stored: without a provider no signature could be checked. */
    @PostMapping("/delivery/webhooks/{provider}")
    void webhook(@PathVariable String provider) {
        throw unavailable();
    }

    private static ApiException unavailable() {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "THIRD_PARTY_DELIVERY_UNAVAILABLE",
                "Third-party delivery is not set up yet");
    }
}
