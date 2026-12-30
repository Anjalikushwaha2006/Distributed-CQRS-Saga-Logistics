package com.zaalima.order.kafka;

import com.zaalima.order.domain.OrderStatus;
import com.zaalima.order.event.EventTypes;
import com.zaalima.order.event.SagaMessage;
import com.zaalima.order.query.OrderView;
import com.zaalima.order.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

// The saga orchestrator: listens to responses from the other services,
// updates the order status and decides the next step (or the rollback)
@Component
public class SagaCoordinator {

    private static final Logger log = LoggerFactory.getLogger(SagaCoordinator.class);

    private final OrderService orderService;   // updates the order status
    private final SagaPublisher publisher;     // sends the next command to Kafka
    private final JsonMapper jsonMapper = JsonMapper.builder().build(); // JSON -> SagaMessage

    public SagaCoordinator(OrderService orderService, SagaPublisher publisher) {
        this.orderService = orderService;
        this.publisher = publisher;
    }

    // Runs automatically whenever a message arrives on any of these topics
    @KafkaListener(topics = {"inventory-events", "payment-events", "shipping-events"})
    public void onEvent(String json) {
        try {
            SagaMessage msg = jsonMapper.readValue(json, SagaMessage.class);
            log.info("Saga event received: {} for order {}", msg.eventType(), msg.orderId());
            handle(msg);
        } catch (Exception e) {
            // A single bad message must not stop the consumer
            log.error("Could not process saga event: {}", json, e);
        }
    }

    // Decides the next step based on the event type
    private void handle(SagaMessage msg) {
        String id = msg.orderId();
        OrderView order = orderService.getOrder(id); // needed for product and quantity

        switch (msg.eventType()) {
            // Stock reserved -> update status, next step: payment
            case EventTypes.STOCK_RESERVED -> {
                orderService.updateStatus(id, OrderStatus.STOCK_RESERVED);
                publisher.publish(EventTypes.PROCESS_PAYMENT, id, details(order));
            }
            // Out of stock -> nothing was reserved, so no rollback needed; just cancel
            case EventTypes.STOCK_RESERVATION_FAILED ->
                orderService.updateStatus(id, OrderStatus.CANCELLED);

            // Payment succeeded -> update status, next step: shipment
            case EventTypes.PAYMENT_SUCCESSFUL -> {
                orderService.updateStatus(id, OrderStatus.PAYMENT_COMPLETED);
                publisher.publish(EventTypes.CREATE_SHIPMENT, id, details(order));
            }
            // Payment failed -> compensate: release the reserved stock, then cancel
            case EventTypes.PAYMENT_FAILED -> {
                publisher.publish(EventTypes.RELEASE_STOCK, id, compensation(order, msg));
                orderService.updateStatus(id, OrderStatus.CANCELLED);
            }
            // Shipment created -> the order is complete
            case EventTypes.SHIPMENT_CREATED ->
                orderService.updateStatus(id, OrderStatus.CONFIRMED);

            // Shipment failed -> compensate twice: refund the payment and release the stock
            case EventTypes.SHIPMENT_FAILED -> {
                publisher.publish(EventTypes.REFUND_PAYMENT, id, compensation(order, msg));
                publisher.publish(EventTypes.RELEASE_STOCK, id, compensation(order, msg));
                orderService.updateStatus(id, OrderStatus.CANCELLED);
            }
            default -> log.warn("Ignoring unknown event type: {}", msg.eventType());
        }
    }

    // Payload for ProcessPayment / CreateShipment (the agreed contract)
    private Map<String, Object> details(OrderView o) {
        return Map.of(
                "customerName", o.customerName(),
                "productId", o.productId(),
                "quantity", o.quantity());
    }

    // Payload for ReleaseStock / RefundPayment: the failure reason plus product details
    private Map<String, Object> compensation(OrderView o, SagaMessage failure) {
        Object reason = failure.payload() == null ? null : failure.payload().get("reason");
        return Map.of(
                "reason", reason == null ? failure.eventType() : reason,
                "productId", o.productId(),
                "quantity", o.quantity());
    }
}
