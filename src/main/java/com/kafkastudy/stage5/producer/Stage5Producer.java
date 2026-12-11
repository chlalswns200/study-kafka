package com.kafkastudy.stage5.producer;

import com.kafkastudy.stage4.dto.OrderCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static com.kafkastudy.stage5.topic.Stage5Topic.STAGE5_TOPIC_NAME;

@Slf4j
@Component
public class Stage5Producer {

    private final KafkaTemplate<String, String> kafkaTemplate;

    public Stage5Producer(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = new KafkaTemplate<>(producerFactory());
    }

    public ProducerFactory<String, String> producerFactory() {
        Map<String, Object> configProps = new HashMap<>();
        // acks 설정 부분
        configProps.put(ProducerConfig.ACKS_CONFIG, "0");
        configProps.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, "3000");
        configProps.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, "10000");

        return new DefaultKafkaProducerFactory<>(configProps);
    }

    public CompletableFuture<SendResult<String, String>> send(String key, String value, String ack) {
        long startTime = System.currentTimeMillis(); // 또는 System.nanoTime()

        CompletableFuture<SendResult<String, String>> future = kafkaTemplate.send(STAGE5_TOPIC_NAME, key, value);

        future.whenComplete((result, ex) -> {
            long elapsedMs = System.currentTimeMillis() - startTime;

            if (ex == null) {
                ProducerRecord<String, String> producerRecord = result.getProducerRecord();
                RecordMetadata recordMetadata = result.getRecordMetadata();
                log.info("[Stage5Producer] 전송 성공 - acks={}, partition={}, offset={}, 소요시간={}ms",
                        ack, producerRecord.partition(), recordMetadata.offset(), elapsedMs);
            } else {
                log.error("[Stage5Producer] 전송 실패 - acks={}, 소요시간={}ms, error={}",
                        ack, elapsedMs, ex.getMessage());
            }
        });

        return future;
    }
}
