package com.zaalima.inventory.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zaalima.inventory.service.InventoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderEventConsumer {
    private static final Logger log = LoggerFactory.getLogger(OrderEventConsumer.class);

    private final InventoryService inventoryService;
    private final ObjectMapper objectMapper;

    public OrderEventConsumer(InventoryService inventoryService, ObjectMapper objectMapper) {
        this.inventoryService = inventoryService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(
            topics = "${inventory.kafka.topics.order-events:order-events}",
            groupId = "${spring.kafka.consumer.group-id:inventory-service-group}"
    )
    public void handleOrderEvent(String message) {
        try {
            JsonNode node = objectMapper.readTree(message);
            String eventType = node.path("eventType").asText("");
            String orderId = node.path("orderId").asText("");
            String productId = node.path("productId").asText("");
            int quantity = node.path("quantity").asInt(0);

            if (orderId.isBlank() || productId.isBlank() || quantity <= 0) {
                log.warn("Ignoring malformed order event: {}", message);
                return;
            }

            switch (eventType) {
                case "ORDER_CREATED" -> inventoryService.reserveStock(orderId, productId, quantity, "Order created");
                case "ORDER_CANCELLED", "PAYMENT_FAILED", "SHIPPING_FAILED" ->
                        inventoryService.releaseStock(orderId, productId, quantity, "Saga compensation: " + eventType);
                default -> log.info("Ignored order event type: {}", eventType);
            }
        } catch (Exception e) {
            log.error("Failed to process order event: {}", message, e);
        }
    }
}