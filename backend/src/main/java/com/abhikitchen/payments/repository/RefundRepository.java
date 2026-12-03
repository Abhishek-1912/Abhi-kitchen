package com.abhikitchen.payments.repository;

import com.abhikitchen.payments.domain.Refund;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RefundRepository extends JpaRepository<Refund, UUID> {}
