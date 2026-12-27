package com.logistics.payment.event;

import java.time.Clock;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Polls the outbox and publishes unsent events to Kafka in creation order.
 * Delivery is at-least-once: consumers must de-duplicate on {@link PaymentEvent#eventId()}.
 */
@Component
@ConditionalOnProperty(prefix = "payment.kafka", name = "enabled", havingValue = "true")
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final OutboxRepository outbox;
    private final KafkaTemplate<String, String> kafka;
    private final Clock clock;
    private final String eventsTopic;

    public OutboxRelay(OutboxRepository outbox,
                       KafkaTemplate<String, String> kafka,
                       Clock clock,
                       @Value("${payment.topics.events}") String eventsTopic) {
        this.outbox = outbox;
        this.kafka = kafka;
        this.clock = clock;
        this.eventsTopic = eventsTopic;
    }

    @Scheduled(fixedDelayString = "${payment.outbox.poll-interval-ms:1000}")
    public void relay() {
        List<OutboxEvent> pending = outbox.findTop100ByPublishedAtIsNullOrderByCreatedAtAsc();
        for (OutboxEvent event : pending) {
            try {
                kafka.send(eventsTopic, event.getMessageKey(), event.getPayload()).get(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                // Stop the batch so ordering is preserved; the same event is retried on the next poll.
                log.warn("Could not publish outbox event {} ({}): {}", event.getId(), event.getEventType(), e.toString());
                return;
            }
            event.markPublished(clock.instant());
            outbox.save(event);
        }
    }
}
