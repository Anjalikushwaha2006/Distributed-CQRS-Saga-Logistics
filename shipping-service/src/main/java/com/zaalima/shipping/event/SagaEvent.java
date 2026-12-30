
package com.zaalima.shipping.event;

import java.time.Instant;
import java.util.Map;

public record SagaEvent(
        String eventId,
        String eventType,
        String orderId,
        Instant timestamp,
        Map<String, Object> payload
) {
}
