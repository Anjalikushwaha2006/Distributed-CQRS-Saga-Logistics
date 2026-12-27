package com.logistics.payment.event;

/** Event names other saga participants consume from the payment.events topic. */
public enum PaymentEventType {
    PAYMENT_COMPLETED,
    PAYMENT_FAILED,
    PAYMENT_REFUNDED
}
