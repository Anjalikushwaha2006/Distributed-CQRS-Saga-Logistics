package com.logistics.payment.shared;

/** Lifecycle of a payment. Shared by the command model, the query model and the event contract. */
public enum PaymentStatus {
    PENDING,
    COMPLETED,
    FAILED,
    REFUNDED
}
