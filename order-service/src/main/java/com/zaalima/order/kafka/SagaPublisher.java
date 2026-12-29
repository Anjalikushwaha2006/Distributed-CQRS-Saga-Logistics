package com.zaalima.order.kafka;

import com.zaalima.order.event.SagaMessage;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

// @Component -> Spring idha thaanaave create panni vechukkum (namma "new" pannanum illa)
@Component
public class SagaPublisher {

    // Ella command-um indha oru topic-ku dhaan pogum (namma team agree panna maari)
    private static final String ORDER_TOPIC = "order-events";

    // Kafka-ku message anuppura Spring tool. String key, String value anuppurom
    private final KafkaTemplate<String, String> kafkaTemplate;

    // SagaMessage-a JSON text-aa maathura tool (Kafka-la text dhaan anuppalaam)
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    // Spring thaanaave KafkaTemplate-a ulla kodukkum (constructor injection)
    public SagaPublisher(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    // Oru command create panni anuppum. eventType = "ReserveStock" maari
    public void publish(String eventType, String orderId, java.util.Map<String, Object> payload) {
        // Pudhu SagaMessage (eventId, time automatic-aa varum)
        SagaMessage message = SagaMessage.of(eventType, orderId, payload);
        // Object -> JSON text
        String json = jsonMapper.writeValueAsString(message);
        // orderId key-aa vaikkurom: oru order-oda ella messages-um orey partition-la, order maaraama pogum
        kafkaTemplate.send(ORDER_TOPIC, orderId, json);
    }
}
