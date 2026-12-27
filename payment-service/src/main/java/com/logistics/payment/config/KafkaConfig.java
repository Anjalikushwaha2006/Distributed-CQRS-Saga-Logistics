package com.logistics.payment.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Only active when payment.kafka.enabled=true, so the service also runs without a broker. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(prefix = "payment.kafka", name = "enabled", havingValue = "true")
public class KafkaConfig {

    @Bean
    public NewTopic paymentCommandsTopic(@Value("${payment.topics.commands}") String name) {
        return TopicBuilder.name(name).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic paymentEventsTopic(@Value("${payment.topics.events}") String name) {
        return TopicBuilder.name(name).partitions(3).replicas(1).build();
    }
}
