package com.logistics.payment.command.application;

import java.time.Clock;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.logistics.payment.command.domain.Payment;
import com.logistics.payment.event.OutboxEvent;
import com.logistics.payment.event.OutboxRepository;
import com.logistics.payment.event.PaymentEvent;
import com.logistics.payment.event.PaymentEventType;

/**
 * Turns a state change into a {@link PaymentEvent}. Must be called inside the command's transaction:
 * the event is saved to the outbox atomically with the aggregate, and published in-process so the
 * query-side projector runs right after commit.
 */
@Component
public class PaymentEventRecorder {

    private final OutboxRepository outbox;
    private final ApplicationEventPublisher publisher;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public PaymentEventRecorder(OutboxRepository outbox, ApplicationEventPublisher publisher,
                                ObjectMapper objectMapper, Clock clock) {
        this.outbox = outbox;
        this.publisher = publisher;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    public PaymentEvent record(PaymentEventType type, Payment payment, String sagaId) {
        PaymentEvent event = new PaymentEvent(
                UUID.randomUUID(),
                type,
                payment.getId(),
                payment.getOrderId(),
                payment.getCustomerId(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getMethod(),
                payment.getStatus(),
                payment.getReason(),
                payment.getGatewayReference(),
                sagaId,
                payment.getSequence(),
                clock.instant());

        try {
            outbox.save(new OutboxEvent(event.eventId(), event.orderId(), type.name(),
                    objectMapper.writeValueAsString(event), event.occurredAt()));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialise " + type + " for payment " + payment.getId(), e);
        }
        publisher.publishEvent(event);
        return event;
    }
}
