package com.kafkastudy.stage4.topic;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.stereotype.Component;

@Component
public class Stage4Topic {

    @Bean
    public NewTopic stage4OrderTopic() {
        return TopicBuilder.name("stage4-orders")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
