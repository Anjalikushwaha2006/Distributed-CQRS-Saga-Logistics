package com.logistics.payment;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logistics.payment.command.application.PaymentCommandHandler;
import com.logistics.payment.event.OutboxEvent;
import com.logistics.payment.event.OutboxRepository;
import com.logistics.payment.event.PaymentEvent;
import com.logistics.payment.event.PaymentEventType;
import com.logistics.payment.query.model.PaymentView;
import com.logistics.payment.query.model.PaymentViewRepository;
import com.logistics.payment.query.projection.PaymentProjector;
import com.logistics.payment.saga.PaymentSagaListenerTestAccess;
import com.logistics.payment.shared.PaymentMethod;
import com.logistics.payment.shared.PaymentStatus;

@SpringBootTest
class PaymentSagaAndProjectionTest {

    @Autowired PaymentCommandHandler handler;
    @Autowired PaymentViewRepository views;
    @Autowired OutboxRepository outbox;
    @Autowired PaymentProjector projector;
    @Autowired ObjectMapper json;

    private List<OutboxEvent> eventsFor(String orderId) {
        return outbox.findAll().stream().filter(e -> e.getMessageKey().equals(orderId)).toList();
    }

    @Test
    void sagaProcessCommand_chargesAndEmitsPaymentCompleted() throws Exception {
        String orderId = "ORD-" + UUID.randomUUID();
        PaymentSagaListenerTestAccess listener = new PaymentSagaListenerTestAccess(handler, json);

        listener.handle("""
                {"type":"PROCESS_PAYMENT","sagaId":"saga-42","orderId":"%s","customerId":"C1",
                 "amount":75.25,"currency":"INR","paymentMethod":"UPI","extraField":"ignored"}
                """.formatted(orderId));

        PaymentView view = views.findByOrderId(orderId).orElseThrow();
        assertThat(view.getStatus()).isEqualTo(PaymentStatus.COMPLETED);

        List<OutboxEvent> events = eventsFor(orderId);
        assertThat(events).hasSize(1);
        PaymentEvent event = json.readValue(events.get(0).getPayload(), PaymentEvent.class);
        assertThat(event.eventType()).isEqualTo(PaymentEventType.PAYMENT_COMPLETED);
        assertThat(event.sagaId()).isEqualTo("saga-42");
        assertThat(event.amount()).isEqualByComparingTo("75.25");
        assertThat(events.get(0).getPublishedAt()).isNull();
    }

    @Test
    void sagaProcessCommand_redeliveredMessage_doesNotChargeTwice() {
        String orderId = "ORD-" + UUID.randomUUID();
        PaymentSagaListenerTestAccess listener = new PaymentSagaListenerTestAccess(handler, json);
        String msg = """
                {"type":"PROCESS_PAYMENT","sagaId":"s","orderId":"%s","customerId":"C1",
                 "amount":10,"currency":"INR","paymentMethod":"CARD"}
                """.formatted(orderId);

        listener.handle(msg);
        listener.handle(msg);

        assertThat(eventsFor(orderId)).hasSize(1);
    }

    @Test
    void sagaRefundCommand_compensatesByOrderId() throws Exception {
        String orderId = "ORD-" + UUID.randomUUID();
        PaymentSagaListenerTestAccess listener = new PaymentSagaListenerTestAccess(handler, json);
        listener.handle("""
                {"type":"PROCESS_PAYMENT","sagaId":"s","orderId":"%s","customerId":"C1",
                 "amount":10,"currency":"INR","paymentMethod":"CARD"}
                """.formatted(orderId));

        listener.handle("""
                {"type":"REFUND_PAYMENT","sagaId":"s","orderId":"%s","reason":"Shipment failed"}
                """.formatted(orderId));

        assertThat(views.findByOrderId(orderId).orElseThrow().getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(eventsFor(orderId)).extracting(OutboxEvent::getEventType)
                .containsExactlyInAnyOrder("PAYMENT_COMPLETED", "PAYMENT_REFUNDED");
    }

    @Test
    void badSagaMessages_areSkippedWithoutThrowing() {
        PaymentSagaListenerTestAccess listener = new PaymentSagaListenerTestAccess(handler, json);

        listener.handle("not json at all");
        listener.handle("{\"type\":\"DANCE\"}");
        listener.handle("{\"type\":\"PROCESS_PAYMENT\",\"orderId\":\"x\"}");           // missing fields
        listener.handle("{\"type\":\"REFUND_PAYMENT\",\"orderId\":\"no-such-order\"}"); // unknown payment

        assertThat(views.findByOrderId("x")).isEmpty();
    }

    @Test
    void projector_ignoresDuplicateAndOutOfOrderEvents() {
        UUID paymentId = UUID.randomUUID();
        String orderId = "ORD-" + UUID.randomUUID();
        Instant t0 = Instant.parse("2026-01-01T00:00:00Z");

        PaymentEvent completed = event(paymentId, orderId, PaymentStatus.COMPLETED, 1, t0);
        PaymentEvent refunded = event(paymentId, orderId, PaymentStatus.REFUNDED, 2, t0.plusSeconds(60));

        projector.on(refunded);   // arrives first
        projector.on(completed);  // stale: must not overwrite
        projector.on(refunded);   // duplicate

        PaymentView view = views.findById(paymentId).orElseThrow();
        assertThat(view.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(view.getSequence()).isEqualTo(2);
    }

    private PaymentEvent event(UUID paymentId, String orderId, PaymentStatus status, long seq, Instant at) {
        return new PaymentEvent(UUID.randomUUID(),
                status == PaymentStatus.REFUNDED ? PaymentEventType.PAYMENT_REFUNDED : PaymentEventType.PAYMENT_COMPLETED,
                paymentId, orderId, "C1", new BigDecimal("10.00"), "INR", PaymentMethod.CARD, status,
                null, "REF", null, seq, at);
    }
}
