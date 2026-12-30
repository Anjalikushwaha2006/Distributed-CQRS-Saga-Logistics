package com.zaalima.order.event;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

// Common envelope for every message sent through Kafka (serialized as JSON)
public record SagaMessage(
        String eventId,
        String eventType,
        String orderId,
        Instant timestamp,
        Map<String, Object> payload
) {
    // Factory helper: generates the eventId and timestamp automatically
    public static SagaMessage of(String eventType, String orderId, Map<String, Object> payload) {
        return new SagaMessage(UUID.randomUUID().toString(), eventType, orderId, Instant.now(), payload);
    }
}
