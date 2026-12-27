package com.logistics.payment.command.application;

import java.util.UUID;

/** Identify the payment by paymentId (REST) or orderId (saga compensation); at least one is required. */
public record RefundPaymentCommand(UUID paymentId, String orderId, String reason, String sagaId) {

    public static RefundPaymentCommand byPaymentId(UUID paymentId, String reason, String sagaId) {
        return new RefundPaymentCommand(paymentId, null, reason, sagaId);
    }

    public static RefundPaymentCommand byOrderId(String orderId, String reason, String sagaId) {
        return new RefundPaymentCommand(null, orderId, reason, sagaId);
    }
}
