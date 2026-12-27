package com.logistics.payment.query.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.logistics.payment.query.model.PaymentView;
import com.logistics.payment.shared.PaymentMethod;
import com.logistics.payment.shared.PaymentStatus;

public record PaymentResponse(
        UUID paymentId,
        String orderId,
        String customerId,
        BigDecimal amount,
        String currency,
        PaymentMethod paymentMethod,
        PaymentStatus status,
        String reason,
        String gatewayReference,
        Instant createdAt,
        Instant updatedAt) {

    static PaymentResponse from(PaymentView v) {
        return new PaymentResponse(v.getPaymentId(), v.getOrderId(), v.getCustomerId(), v.getAmount(),
                v.getCurrency(), v.getPaymentMethod(), v.getStatus(), v.getReason(), v.getGatewayReference(),
                v.getCreatedAt(), v.getUpdatedAt());
    }
}
