package com.kafkastudy.stage5.producer;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static com.kafkastudy.stage5.topic.Stage5Topic.STAGE5_TOPIC_NAME;

@Slf4j
@Component
public class Stage5Producer {

    private final Map<String, KafkaTemplate<String, String>> templates = new HashMap<>();
    private final List<DefaultKafkaProducerFactory<String, String>> factories = new ArrayList<>();

    public Stage5Producer(ProducerFactory<String, String> defaultProducerFactory) {
        for (String ack : List.of("0", "1", "all")) {
            templates.put(ack, createTemplate(defaultProducerFactory, ack));
        }
    }

    private KafkaTemplate<String, String> createTemplate(
            ProducerFactory<String, String> defaultFactory, String ack) {
        Map<String, Object> configProps = new HashMap<>(defaultFactory.getConfigurationProperties());

        configProps.put(ProducerConfig.ACKS_CONFIG, ack);
        configProps.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, "3000");
        configProps.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, "10000");

        DefaultKafkaProducerFactory<String, String> factory = new DefaultKafkaProducerFactory<>(configProps);
        factories.add(factory);

        return new KafkaTemplate<>(factory);
    }

    public CompletableFuture<SendResult<String, String>> send(String key, String value, String ack) {
        KafkaTemplate<String, String> kafkaTemplate = templates.get(ack);
        if (kafkaTemplate == null) {
            throw new IllegalArgumentException("지원하지 않는 acks 설정입니다: " + ack);
        }

        long startTime = System.currentTimeMillis();
        CompletableFuture<SendResult<String, String>> future = kafkaTemplate.send(STAGE5_TOPIC_NAME, key, value);

        future.whenComplete((result, ex) -> {
            long elapsedMs = System.currentTimeMillis() - startTime;

            if (ex == null) {
                ProducerRecord<String, String> producerRecord = result.getProducerRecord();
                RecordMetadata recordMetadata = result.getRecordMetadata();
                log.info("[Stage5Producer] 전송 성공 - acks={}, partition={}, offset={}, 소요시간={}ms",
                        ack, recordMetadata.partition(), recordMetadata.offset(), elapsedMs);
            } else {
                log.error("[Stage5Producer] 전송 실패 - acks={}, 소요시간={}ms",
                        ack, elapsedMs, ex);
            }
        });

        return future;
    }

    @PreDestroy
    public void cleanup() {
        templates.values().forEach(KafkaTemplate::destroy);
        factories.forEach(DefaultKafkaProducerFactory::destroy);
    }
}