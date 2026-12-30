
package com.zaalima.shipping.event;

import com.zaalima.shipping.service.ShipmentService;
import com.zaalima.shipping.service.ShipmentService.KafkaShipmentResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

@Component
public class ShippingEventConsumer {

    private static final Logger logger =
            LoggerFactory.getLogger(ShippingEventConsumer.class);

    private final ShipmentService shipmentService;
    private final ShippingEventPublisher eventPublisher;

    private final JsonMapper jsonMapper =
            JsonMapper.builder().build();

    public ShippingEventConsumer(
            ShipmentService shipmentService,
            ShippingEventPublisher eventPublisher) {

        this.shipmentService = shipmentService;
        this.eventPublisher = eventPublisher;
    }

    @KafkaListener(
            topics = "order-events",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consumeOrderEvent(String message) {

        Map<?, ?> event;

        try {
            event = jsonMapper.readValue(message, Map.class);
        } catch (Exception exception) {
            logger.error("Unable to parse incoming Kafka event", exception);
            return;
        }

        String eventType = getString(event.get("eventType"));

        // Ignore events not intended for Shipping Service.
        if (!"CreateShipment".equals(eventType)) {
            logger.debug("Ignoring event type: {}", eventType);
            return;
        }

        String orderId = getString(event.get("orderId"));

        if (orderId == null || orderId.isBlank()) {
            logger.error("CreateShipment event has no valid orderId");
            return;
        }

        Object payloadObject = event.get("payload");

        if (!(payloadObject instanceof Map<?, ?> payload)) {
            eventPublisher.publishShipmentFailed(
                    orderId,
                    "Invalid or missing shipment payload"
            );
            return;
        }

        String customerName =
                getString(payload.get("customerName"));

        String productId =
                getString(payload.get("productId"));

        Object quantityObject = payload.get("quantity");

        if (!(quantityObject instanceof Number quantityNumber)) {
            eventPublisher.publishShipmentFailed(
                    orderId,
                    "Invalid shipment quantity"
            );
            return;
        }

        int quantity = quantityNumber.intValue();

        KafkaShipmentResult result;

        try {
            result = shipmentService.createShipmentFromKafkaWithResult(
                    orderId,
                    customerName,
                    productId,
                    quantity
            );

        } catch (IllegalArgumentException exception) {

            logger.error(
                    "Shipment creation failed for order {}: {}",
                    orderId,
                    exception.getMessage()
            );

            eventPublisher.publishShipmentFailed(
                    orderId,
                    exception.getMessage()
            );
            return;
        }

        // Publish only when a new shipment was created.
        if (result.created()) {

            eventPublisher.publishShipmentCreated(
                    result.shipment()
            );

            logger.info(
                    "Shipment created successfully for order {}",
                    orderId
            );

        } else {

            logger.info(
                    "Duplicate CreateShipment event ignored for order {}",
                    orderId
            );
        }
    }

    private String getString(Object value) {
        return value instanceof String string ? string : null;
    }
}
