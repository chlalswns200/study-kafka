package com.kafkastudy.stage6.producer;

import com.kafkastudy.stage6.event.Stage6OrderEvent;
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
public class Stage6Producer {
    private final KafkaTemplate<String, Stage6OrderEvent> kafkaTemplate;

    public Stage6Producer(ProducerFactory<String, Stage6OrderEvent> producerFactory) {
        this.kafkaTemplate = new KafkaTemplate<>(
                producerFactory,
                Map.of(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JacksonJsonSerializer.class)
        );
    }

    public CompletableFuture<SendResult<String, Stage6OrderEvent>> send(String topic, Stage6OrderEvent event) {
        CompletableFuture<SendResult<String, Stage6OrderEvent>> future = kafkaTemplate.send(topic, event.orderId(), event);

        future.whenComplete((result, ex) -> {
            if (ex == null) {
                log.info("[Stage6Producer] 전송 성공 - topic={}, key={}", topic, event.orderId());
            } else {
                log.error("[Stage6Producer] 전송 실패 - topic={}, key={}", topic, event.orderId(), ex);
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
