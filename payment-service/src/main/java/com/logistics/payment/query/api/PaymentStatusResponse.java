package com.logistics.payment.query.api;

import java.time.Instant;
import java.util.UUID;

import com.logistics.payment.query.model.PaymentView;
import com.logistics.payment.shared.PaymentStatus;

/** Lightweight view for callers that only need to know where a payment stands. */
public record PaymentStatusResponse(UUID paymentId, String orderId, PaymentStatus status, String reason, Instant updatedAt) {

    static PaymentStatusResponse from(PaymentView v) {
        return new PaymentStatusResponse(v.getPaymentId(), v.getOrderId(), v.getStatus(), v.getReason(), v.getUpdatedAt());
    }
}
