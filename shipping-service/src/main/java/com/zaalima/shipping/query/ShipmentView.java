package com.zaalima.shipping.query;

import com.zaalima.shipping.domain.ShipmentStatus;
import java.time.Instant;

public record ShipmentView(
        String id,
        String orderId,
        String origin,
        String destination,
        ShipmentStatus status,
        Instant createdAt
) {}