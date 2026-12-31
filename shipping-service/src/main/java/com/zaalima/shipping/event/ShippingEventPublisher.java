package com.zaalima.shipping.event;

import com.zaalima.shipping.query.ShipmentView;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Component
public class ShippingEventPublisher {

    private static final String SHIPPING_TOPIC = "shipping-events";

    private final KafkaTemplate<String, String> kafkaTemplate;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    public ShippingEventPublisher(
            KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    // Publish when a new shipment is created
    public void publishShipmentCreated(ShipmentView shipment) {

        Map<String, Object> payload = Map.of(
                "shipmentId", shipment.id(),
                "customerName", shipment.customerName(),
                "productId", shipment.productId(),
                "quantity", shipment.quantity(),
                "status", shipment.status().name()
        );

        SagaEvent event = new SagaEvent(
                UUID.randomUUID().toString(),
                "ShipmentCreated",
                shipment.orderId(),
                Instant.now(),
                payload
        );

        publish(event);
    }

    // Publish when shipment creation fails
    public void publishShipmentFailed(
            String orderId,
            String reason) {

        Map<String, Object> payload = Map.of(
                "reason", reason
        );

        SagaEvent event = new SagaEvent(
                UUID.randomUUID().toString(),
                "ShipmentFailed",
                orderId,
                Instant.now(),
                payload
        );

        publish(event);
    }

    // Publish whenever shipment status changes
    public void publishShipmentStatusChanged(ShipmentView shipment) {

        Map<String, Object> payload = Map.of(
                "shipmentId", shipment.id(),
                "status", shipment.status().name()
        );

        SagaEvent event = new SagaEvent(
                UUID.randomUUID().toString(),
                "ShipmentStatusUpdated",
                shipment.orderId(),
                Instant.now(),
                payload
        );

        publish(event);
    }

    // Send event to Kafka
    private void publish(SagaEvent event) {

        String jsonMessage = jsonMapper.writeValueAsString(event);

        kafkaTemplate.send(
                SHIPPING_TOPIC,
                event.orderId(),
                jsonMessage
        );
    }
}
