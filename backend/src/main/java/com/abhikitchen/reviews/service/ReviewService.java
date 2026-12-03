package com.abhikitchen.reviews.service;

import com.abhikitchen.common.error.ApiException;
import com.abhikitchen.common.web.PageResponse;
import com.abhikitchen.orders.service.OrderWatch;
import com.abhikitchen.reviews.domain.Review;
import com.abhikitchen.reviews.repository.ReviewRepository;
import com.abhikitchen.users.service.AccountDeleted;
import java.time.Instant;
import java.util.UUID;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One review per delivered order, written by the customer who placed it. */
@Service
@Transactional
public class ReviewService {

    public record Item(UUID id, UUID orderId, String orderNumber, int rating, String comment, Instant createdAt) {
    }

    private final ReviewRepository reviews;
    private final OrderWatch orders;

    ReviewService(ReviewRepository reviews, OrderWatch orders) {
        this.reviews = reviews;
        this.orders = orders;
    }

    public Item add(UUID customerId, UUID orderId, int rating, String comment) {
        OrderWatch.Fact order = orders.find(orderId)
                .filter(o -> o.customerId().equals(customerId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));
        if (!"DELIVERED".equals(order.status())) {
            throw new ApiException(HttpStatus.CONFLICT, "ORDER_NOT_DELIVERED",
                    "You can review an order once it has been delivered");
        }
        if (reviews.existsByOrderId(orderId)) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_REVIEWED", "You have already reviewed this order");
        }
        Review review = new Review();
        review.setOrderId(orderId);
        review.setCustomerId(customerId);
        review.setRating(rating);
        review.setComment(comment == null || comment.isBlank() ? null : comment.trim());
        return view(reviews.saveAndFlush(review), order.orderNumber());
    }

    @Transactional(readOnly = true)
    public PageResponse<Item> mine(UUID customerId, int page, int size) {
        return PageResponse.of(
                reviews.findByCustomerId(customerId,
                        PageResponse.request(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))),
                list -> list.stream()
                        .map(r -> view(r, orders.find(r.getOrderId()).map(OrderWatch.Fact::orderNumber).orElse(null)))
                        .toList());
    }

    /** The rating stays in the kitchen's figures; the words may identify the person. */
    @EventListener
    void onAccountDeleted(AccountDeleted event) {
        reviews.forgetComments(event.userId());
    }

    private static Item view(Review r, String orderNumber) {
        return new Item(r.getId(), r.getOrderId(), orderNumber, r.getRating(), r.getComment(), r.getCreatedAt());
    }
}
