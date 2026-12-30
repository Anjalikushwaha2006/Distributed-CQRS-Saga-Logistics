package com.zaalima.order.command;

import com.zaalima.order.domain.OrderStatus;
import java.time.Instant;

// WRITE side: every change is stored as an immutable command record
public record OrderCommand(
        String id,
        String customerName,
        String productId,
        int quantity,
        OrderStatus status,
        Instant createdAt
) {}
