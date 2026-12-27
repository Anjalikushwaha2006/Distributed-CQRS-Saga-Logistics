package com.logistics.payment.saga;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.logistics.payment.command.application.PaymentCommandHandler;
import com.logistics.payment.command.application.ProcessPaymentCommand;
import com.logistics.payment.command.application.RefundPaymentCommand;
import com.logistics.payment.shared.InvalidPaymentStateException;
import com.logistics.payment.shared.PaymentNotFoundException;

/**
 * Saga participant: receives payment commands from the orchestrator and runs them through the same command
 * handler the REST API uses. The outcome (PAYMENT_COMPLETED / PAYMENT_FAILED / PAYMENT_REFUNDED) goes back
 * out through the outbox to the payment.events topic.
 *
 * Messages that can never succeed (malformed, unknown payment, wrong state) are logged and skipped so they
 * do not block the partition; infrastructure errors are rethrown so Kafka retries them.
 */
@Component
@ConditionalOnProperty(prefix = "payment.kafka", name = "enabled", havingValue = "true")
public class PaymentSagaListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentSagaListener.class);

    static final String PROCESS_PAYMENT = "PROCESS_PAYMENT";
    static final String REFUND_PAYMENT = "REFUND_PAYMENT";

    private final PaymentCommandHandler handler;
    private final ObjectMapper objectMapper;

    public PaymentSagaListener(PaymentCommandHandler handler, ObjectMapper objectMapper) {
        this.handler = handler;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "${payment.topics.commands}")
    public void onMessage(String message) {
        handle(message);
    }

    /** Package-visible so it can be tested without a broker. */
    void handle(String message) {
        PaymentSagaCommand cmd;
        try {
            cmd = objectMapper.readValue(message, PaymentSagaCommand.class);
        } catch (JsonProcessingException e) {
            log.error("Skipping malformed payment command: {}", message, e);
            return;
        }

        try {
            if (PROCESS_PAYMENT.equals(cmd.type())) {
                process(cmd);
            } else if (REFUND_PAYMENT.equals(cmd.type())) {
                handler.handle(RefundPaymentCommand.byOrderId(require(cmd.orderId(), "orderId"), cmd.reason(), cmd.sagaId()));
            } else {
                log.error("Skipping payment command with unknown type '{}': {}", cmd.type(), message);
            }
        } catch (IllegalArgumentException | PaymentNotFoundException | InvalidPaymentStateException e) {
            log.error("Skipping unprocessable payment command (saga {}): {}", cmd.sagaId(), e.getMessage());
        }
    }

    private void process(PaymentSagaCommand cmd) {
        handler.handle(new ProcessPaymentCommand(
                require(cmd.orderId(), "orderId"),
                require(cmd.customerId(), "customerId"),
                require(cmd.amount(), "amount"),
                require(cmd.currency(), "currency"),
                require(cmd.paymentMethod(), "paymentMethod"),
                cmd.paymentToken(),
                cmd.sagaId()));
    }

    private static <T> T require(T value, String field) {
        if (value == null || (value instanceof String s && s.isBlank())) {
            throw new IllegalArgumentException("Missing required field: " + field);
        }
        return value;
    }
}
