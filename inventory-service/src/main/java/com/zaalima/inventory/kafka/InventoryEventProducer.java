package com.zaalima.inventory.kafka;

import com.zaalima.inventory.event.InventoryEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class InventoryEventProducer {
    private static final Logger log = LoggerFactory.getLogger(InventoryEventProducer.class);

    private final KafkaTemplate<String, InventoryEvent> kafkaTemplate;
    private final String inventoryEventsTopic;
    private final boolean kafkaEnabled;

    public InventoryEventProducer(
            KafkaTemplate<String, InventoryEvent> kafkaTemplate,
            @Value("${inventory.kafka.topics.inventory-events:inventory-events}") String inventoryEventsTopic,
            @Value("${spring.kafka.listener.auto-startup:false}") boolean kafkaEnabled
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.inventoryEventsTopic = inventoryEventsTopic;
        this.kafkaEnabled = kafkaEnabled;
    }

    public void publish(InventoryEvent event) {
        if (!kafkaEnabled) {
            log.info("[Kafka Disabled Locally] Event recorded: type={}, productId={}, orderId={}, qtyDelta={}",
                    event.eventType(), event.productId(), event.orderId(), event.quantityDelta());
            return;
        }
        kafkaTemplate.send(inventoryEventsTopic, event.productId(), event);
        log.info("Published event {} to topic {}", event.eventId(), inventoryEventsTopic);
    }
}