package com.zaalima.order.kafka;

import com.zaalima.order.api.dto.CreateOrderRequest;
import com.zaalima.order.domain.OrderStatus;
import com.zaalima.order.service.OrderService;
import com.zaalima.order.store.EventStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Tests the saga logic without a Kafka broker
class SagaFlowTest {

    // Fake publisher: records the commands instead of sending them to Kafka
    static class RecordingPublisher extends SagaPublisher {
        final List<String> sent = new ArrayList<>();

        RecordingPublisher() {
            super(null);
        }

        @Override
        public void publish(String eventType, String orderId, Map<String, Object> payload) {
            sent.add(eventType);
        }
    }

    private RecordingPublisher publisher;
    private OrderService orderService;
    private SagaCoordinator coordinator;
    private String orderId;

    @BeforeEach
    void setUp(@TempDir Path dir) {
        publisher = new RecordingPublisher();
        orderService = new OrderService(publisher, new EventStore(dir.resolve("events.jsonl").toString()));
        coordinator = new SagaCoordinator(orderService, publisher);
        orderId = orderService.createOrder(new CreateOrderRequest("Asha", "P1", 2)).id();
    }

    // Simulates a response event arriving from another service
    private void receive(String eventType) {
        coordinator.onEvent(String.format(
                "{\"eventId\":\"e1\",\"eventType\":\"%s\",\"orderId\":\"%s\","
                        + "\"timestamp\":\"2026-12-30T10:00:00Z\",\"payload\":{\"reason\":\"test\"}}",
                eventType, orderId));
    }

    private OrderStatus status() {
        return orderService.getOrder(orderId).status();
    }

    @Test
    void creatingAnOrderStartsTheSaga() {
        assertEquals(List.of("ReserveStock"), publisher.sent);
        assertEquals(OrderStatus.CREATED, status());
    }

    @Test
    void happyPathConfirmsTheOrder() {
        receive("StockReserved");
        assertEquals(OrderStatus.STOCK_RESERVED, status());
        receive("PaymentSuccessful");
        assertEquals(OrderStatus.PAYMENT_COMPLETED, status());
        receive("ShipmentCreated");
        assertEquals(OrderStatus.CONFIRMED, status());
        assertEquals(List.of("ReserveStock", "ProcessPayment", "CreateShipment"), publisher.sent);
    }

    @Test
    void stockFailureCancelsWithoutCompensation() {
        receive("StockReservationFailed");
        assertEquals(OrderStatus.CANCELLED, status());
        assertEquals(List.of("ReserveStock"), publisher.sent);
    }

    @Test
    void paymentFailureReleasesStockAndCancels() {
        receive("StockReserved");
        receive("PaymentFailed");
        assertEquals(OrderStatus.CANCELLED, status());
        assertEquals(List.of("ReserveStock", "ProcessPayment", "ReleaseStock"), publisher.sent);
    }

    @Test
    void shipmentFailureRefundsPaymentReleasesStockAndCancels() {
        receive("StockReserved");
        receive("PaymentSuccessful");
        receive("ShipmentFailed");
        assertEquals(OrderStatus.CANCELLED, status());
        assertEquals(List.of("ReserveStock", "ProcessPayment", "CreateShipment",
                "RefundPayment", "ReleaseStock"), publisher.sent);
    }
}
