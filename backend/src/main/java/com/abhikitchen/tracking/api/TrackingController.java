package com.abhikitchen.tracking.api;

import com.abhikitchen.tracking.service.TrackingService;
import com.abhikitchen.tracking.service.TrackingViews;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
class TrackingController {

    private final TrackingService tracking;

    TrackingController(TrackingService tracking) {
        this.tracking = tracking;
    }

    @PostMapping("/delivery/location")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void location(@AuthenticationPrincipal UUID userId, @Valid @RequestBody TrackingViews.Point point) {
        tracking.record(userId, point);
    }

    /** The same information the socket pushes, for when the connection drops. */
    @GetMapping("/orders/{id}/tracking")
    TrackingViews.Tracking track(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return tracking.track(userId, id);
    }
}
