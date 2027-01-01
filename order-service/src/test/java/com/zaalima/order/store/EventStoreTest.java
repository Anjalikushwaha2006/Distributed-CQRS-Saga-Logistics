package com.zaalima.order.store;

import com.zaalima.order.api.dto.CreateOrderRequest;
import com.zaalima.order.domain.OrderStatus;
import com.zaalima.order.kafka.SagaPublisher;
import com.zaalima.order.service.OrderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EventStoreTest {

    // Publisher that does nothing, so no Kafka is needed
    static class NoOpPublisher extends SagaPublisher {
        NoOpPublisher() {
            super(null);
        }

        @Override
        public void publish(String eventType, String orderId, Map<String, Object> payload) {
        }
    }

    @Test
    void ordersSurviveARestart(@TempDir Path dir) {
        String file = dir.resolve("events.jsonl").toString();
        SagaPublisher publisher = new NoOpPublisher();

        OrderService first = new OrderService(publisher, new EventStore(file));
        String id = first.createOrder(new CreateOrderRequest("Asha", "P1", 2)).id();
        first.updateStatus(id, OrderStatus.CONFIRMED);

        // Simulate a restart: a new service instance reads the same file
        OrderService second = new OrderService(publisher, new EventStore(file));
        assertEquals(OrderStatus.CONFIRMED, second.getOrder(id).status());
        assertEquals(2, second.listCommands().size());
    }
}
