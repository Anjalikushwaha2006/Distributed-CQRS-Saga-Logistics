package com.logistics.payment.saga;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.logistics.payment.shared.PaymentMethod;

/**
 * Message the saga orchestrator sends on the payment.commands topic.
 * type is PROCESS_PAYMENT or REFUND_PAYMENT (compensation); the key should be the orderId.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PaymentSagaCommand(
        String type,
        String sagaId,
        String orderId,
        String customerId,
        BigDecimal amount,
        String currency,
        PaymentMethod paymentMethod,
        String paymentToken,
        String reason) {
}
