package com.kafkastudy.stage5.topic;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.stereotype.Component;

@Configuration
public class Stage5Topic {

    public static final String STAGE5_TOPIC_NAME = "stage5-messages";

    @Bean
    public NewTopic stage5MessageTopic() {
        return TopicBuilder.name(STAGE5_TOPIC_NAME)
                .partitions(3)
                .replicas(3)
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, "2")
                .build();
    }
}
