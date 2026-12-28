package com.zaalima.order.command;

import com.zaalima.order.domain.OrderStatus;
import java.time.Instant;

// WRITE side: ovvoru maatramum oru command record-aa log-la serum
public record OrderCommand(
        String id,
        String customerName,
        String productId,
        int quantity,
        OrderStatus status,
        Instant createdAt
) {}
