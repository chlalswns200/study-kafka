package com.kafkastudy.stage4.producer;

import com.kafkastudy.stage4.dto.OrderCreatedEvent;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.SendResult;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
public class Stage4Producer {

    private final KafkaTemplate<String, OrderCreatedEvent> kafkaTemplate;

    public Stage4Producer(ProducerFactory<String, OrderCreatedEvent> producerFactory) {
        this.kafkaTemplate = new KafkaTemplate<>(
                producerFactory,
                Map.of(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JacksonJsonSerializer.class)
        );
    }

    public CompletableFuture<SendResult<String, OrderCreatedEvent>> send(String topic, OrderCreatedEvent event) {
        CompletableFuture<SendResult<String, OrderCreatedEvent>> future = kafkaTemplate.send(topic, event.orderId(), event);

        future.whenComplete((result, ex) -> {
            if (ex == null) {
                log.info("[Stage4Producer] 전송 성공 - topic={}, key={}", topic, event.orderId());
            } else {
                log.error("[Stage4Producer] 전송 실패 - topic={}, key={}", topic, event.orderId(), ex);
            }
        });

        return future;
    }

    @PreDestroy
    public void cleanup() {
        if (this.kafkaTemplate != null) {
            this.kafkaTemplate.destroy();
        }
    }
}
