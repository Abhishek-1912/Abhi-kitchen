package com.abhikitchen.coupons.repository;

import com.abhikitchen.coupons.domain.Banner;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BannerRepository extends JpaRepository<Banner, UUID> {}
