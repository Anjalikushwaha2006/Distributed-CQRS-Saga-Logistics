package com.zaalima.order.kafka;

import com.zaalima.order.event.SagaMessage;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

// Spring creates and manages this class automatically
@Component
public class SagaPublisher {

    // All commands go to this single topic (as agreed with the team)
    private static final String ORDER_TOPIC = "order-events";

    // Spring tool used to send messages to Kafka
    private final KafkaTemplate<String, String> kafkaTemplate;

    // Converts a SagaMessage object into JSON text
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    // Spring injects the KafkaTemplate (constructor injection)
    public SagaPublisher(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    // Builds a command message and sends it, e.g. eventType = "ReserveStock"
    public void publish(String eventType, String orderId, java.util.Map<String, Object> payload) {
        SagaMessage message = SagaMessage.of(eventType, orderId, payload);
        String json = jsonMapper.writeValueAsString(message);
        // The orderId is the message key, so all messages of one order go to
        // the same partition and keep their order
        kafkaTemplate.send(ORDER_TOPIC, orderId, json);
    }
}
