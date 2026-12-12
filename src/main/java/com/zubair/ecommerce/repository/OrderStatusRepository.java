package com.zubair.ecommerce.repository;

import com.zubair.ecommerce.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrderStatusRepository
        extends JpaRepository<OrderStatus, UUID> {
}