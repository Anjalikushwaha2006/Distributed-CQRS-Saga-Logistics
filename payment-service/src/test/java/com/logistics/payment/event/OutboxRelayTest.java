package com.logistics.payment.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

class OutboxRelayTest {

    private final Instant now = Instant.parse("2026-12-21T10:00:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
    private final OutboxRepository repo = mock(OutboxRepository.class);
    private final OutboxRelay relay = new OutboxRelay(repo, kafka, clock, "payment.events");

    private OutboxEvent row(String key) {
        return new OutboxEvent(UUID.randomUUID(), key, "PAYMENT_COMPLETED", "{}", now.minusSeconds(5));
    }

    @Test
    void publishesPendingEventsAndMarksThem() {
        OutboxEvent a = row("ORD-1");
        OutboxEvent b = row("ORD-2");
        when(repo.findTop100ByPublishedAtIsNullOrderByCreatedAtAsc()).thenReturn(List.of(a, b));
        when(kafka.send(any(String.class), any(String.class), any(String.class)))
                .thenReturn(CompletableFuture.completedFuture(mock(SendResult.class)));

        relay.relay();

        verify(kafka).send("payment.events", "ORD-1", "{}");
        verify(kafka).send("payment.events", "ORD-2", "{}");
        assertThat(a.getPublishedAt()).isEqualTo(now);
        assertThat(b.getPublishedAt()).isEqualTo(now);
        verify(repo, times(2)).save(any(OutboxEvent.class));
    }

    @Test
    void stopsAtFirstFailure_soOrderingIsPreservedAndEventIsRetried() {
        OutboxEvent a = row("ORD-1");
        OutboxEvent b = row("ORD-2");
        when(repo.findTop100ByPublishedAtIsNullOrderByCreatedAtAsc()).thenReturn(List.of(a, b));
        when(kafka.send(eq("payment.events"), eq("ORD-1"), any(String.class)))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("broker down")));

        relay.relay();

        assertThat(a.getPublishedAt()).isNull();
        assertThat(b.getPublishedAt()).isNull();
        verify(kafka, never()).send(eq("payment.events"), eq("ORD-2"), any(String.class));
        verify(repo, never()).save(any(OutboxEvent.class));
    }
}
