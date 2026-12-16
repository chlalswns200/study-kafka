package com.kafkastudy.stage6.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class Stage6Topic {

    public static final String STAGE_6_ORDER_TOPIC = "stage6-orders";
    public static final String STAGE_6_ORDER_DLT_TOPIC = "stage6-orders-dlt";

    @Bean
    public NewTopic stage6OrderTopic() {
        return TopicBuilder
                .name("stage6-orders")
                .partitions(3)
                .replicas(3)
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, "2")
                .build();
    }

    @Bean
    public NewTopic stage6OrderDltTopic() {
        return TopicBuilder
                .name("stage6-orders-dlt")
                .partitions(3)
                .replicas(3)
                .build();
    }
}
