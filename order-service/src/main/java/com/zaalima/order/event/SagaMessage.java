package com.zaalima.order.event;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

// Kafka-la anuppura ella message-um indha oru format (JSON-aa maarum)
public record SagaMessage(
        String eventId,
        String eventType,
        String orderId,
        Instant timestamp,
        Map<String, Object> payload
) {
    // Pudhu message create panna chinna helper: eventId, time thaanaa varum
    public static SagaMessage of(String eventType, String orderId, Map<String, Object> payload) {
        return new SagaMessage(UUID.randomUUID().toString(), eventType, orderId, Instant.now(), payload);
    }
}
