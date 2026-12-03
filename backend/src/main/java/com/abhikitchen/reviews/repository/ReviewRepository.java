package com.abhikitchen.reviews.repository;

import com.abhikitchen.reviews.domain.Review;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewRepository extends JpaRepository<Review, UUID> {}
