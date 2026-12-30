
package com.zaalima.shipping.command;

import com.zaalima.shipping.domain.ShipmentStatus;
import java.time.Instant;

public record ShipmentCommand(
        String id,
        String orderId,
        String origin,
        String destination,
        String customerName,
        String productId,
        Integer quantity,
        ShipmentStatus status,
        Instant createdAt
) {
}
