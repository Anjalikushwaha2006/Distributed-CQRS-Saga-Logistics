package com.logistics.payment.command.application;

import java.math.BigDecimal;

import com.logistics.payment.shared.PaymentMethod;

public record ProcessPaymentCommand(
        String orderId,
        String customerId,
        BigDecimal amount,
        String currency,
        PaymentMethod method,
        String paymentToken,
        String sagaId) {
}
