package com.zaalima.order.query;

import com.zaalima.order.domain.OrderStatus;
import java.time.Instant;

// READ side: view model returned by the GET APIs
public record OrderView(
        String id,
        String customerName,
        String productId,
        int quantity,
        OrderStatus status,
        Instant updatedAt
) {}
