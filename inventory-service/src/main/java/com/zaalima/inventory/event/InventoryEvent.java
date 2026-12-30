package com.zaalima.inventory.event;

import java.time.Instant;
import java.util.UUID;

public record InventoryEvent(
        String eventId,
        String orderId,
        String productId,
        String productName,
        int quantityDelta,
        int resultingQuantity,
        InventoryEventType eventType,
        String reason,
        Instant occurredAt
) {
    public static InventoryEvent create(
            String orderId,
            String productId,
            String productName,
            int quantityDelta,
            int resultingQuantity,
            InventoryEventType eventType,
            String reason
    ) {
        return new InventoryEvent(
                UUID.randomUUID().toString(),
                orderId,
                productId,
                productName,
                quantityDelta,
                resultingQuantity,
                eventType,
                reason,
                Instant.now()
        );
    }
}