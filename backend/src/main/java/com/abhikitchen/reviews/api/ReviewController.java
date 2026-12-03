package com.abhikitchen.reviews.api;

import com.abhikitchen.common.web.PageResponse;
import com.abhikitchen.reviews.service.ReviewService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
class ReviewController {

    record Rating(@NotNull @Min(1) @Max(5) Integer rating, @Size(max = 1000) String comment) {
    }

    private final ReviewService reviews;

    ReviewController(ReviewService reviews) {
        this.reviews = reviews;
    }

    @PostMapping("/orders/{id}/review")
    @ResponseStatus(HttpStatus.CREATED)
    ReviewService.Item add(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
            @Valid @RequestBody Rating rating) {
        return reviews.add(userId, id, rating.rating(), rating.comment());
    }

    @GetMapping("/reviews/me")
    PageResponse<ReviewService.Item> mine(@AuthenticationPrincipal UUID userId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return reviews.mine(userId, page, size);
    }
}
