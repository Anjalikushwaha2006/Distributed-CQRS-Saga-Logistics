package com.logistics.payment.event;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Transactional outbox row. Written in the same transaction as the aggregate change, then relayed to Kafka,
 * so a payment is never committed without its event (and vice versa). Rows are kept after publishing as an event log.
 */
@Entity
@Table(name = "payment_outbox")
public class OutboxEvent {

    @Id
    private UUID id;

    /** Kafka message key (the order id), so all events of one order stay ordered on one partition. */
    @Column(nullable = false)
    private String messageKey;

    @Column(nullable = false)
    private String eventType;

    @Column(nullable = false, length = 4000)
    private String payload;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant publishedAt;

    protected OutboxEvent() {
    }

    public OutboxEvent(UUID id, String messageKey, String eventType, String payload, Instant createdAt) {
        this.id = id;
        this.messageKey = messageKey;
        this.eventType = eventType;
        this.payload = payload;
        this.createdAt = createdAt;
    }

    public void markPublished(Instant at) {
        this.publishedAt = at;
    }

    public UUID getId() {
        return id;
    }

    public String getMessageKey() {
        return messageKey;
    }

    public String getEventType() {
        return eventType;
    }

    public String getPayload() {
        return payload;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }
}
