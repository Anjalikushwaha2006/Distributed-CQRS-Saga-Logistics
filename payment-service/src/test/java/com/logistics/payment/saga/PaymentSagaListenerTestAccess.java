package com.logistics.payment.saga;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logistics.payment.command.application.PaymentCommandHandler;

/**
 * The real listener is only a bean when Kafka is enabled. This exposes its package-private handle() method
 * so the message handling can be tested without a broker.
 */
public class PaymentSagaListenerTestAccess {

    private final PaymentSagaListener listener;

    public PaymentSagaListenerTestAccess(PaymentCommandHandler handler, ObjectMapper objectMapper) {
        this.listener = new PaymentSagaListener(handler, objectMapper);
    }

    public void handle(String message) {
        listener.handle(message);
    }
}
