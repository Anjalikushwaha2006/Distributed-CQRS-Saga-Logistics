package com.logistics.payment.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.logistics.payment.shared.PaymentMethod;
import com.logistics.payment.shared.PaymentStatus;

/**
 * Domain event emitted by the command side. It carries the full payment state (event-carried state transfer),
 * so the query-side projector and other services never need to call back into the command model.
 *
 * @param sequence per-payment, strictly increasing; the projector uses it to ignore stale or duplicate events
 * @param sagaId   correlation id of the saga that triggered the change, if any
 */
public record PaymentEvent(
        UUID eventId,
        PaymentEventType eventType,
        UUID paymentId,
        String orderId,
        String customerId,
        BigDecimal amount,
        String currency,
        PaymentMethod paymentMethod,
        PaymentStatus status,
        String reason,
        String gatewayReference,
        String sagaId,
        long sequence,
        Instant occurredAt) {
}
