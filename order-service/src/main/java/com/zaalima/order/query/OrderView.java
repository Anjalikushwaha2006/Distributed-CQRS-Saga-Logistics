package com.zaalima.order.query;

import com.zaalima.order.domain.OrderStatus;
import java.time.Instant;

// READ side: GET API-kku thani view model (latest nilai mattum)
public record OrderView(
        String id,
        String customerName,
        String productId,
        int quantity,
        OrderStatus status,
        Instant updatedAt
) {}
