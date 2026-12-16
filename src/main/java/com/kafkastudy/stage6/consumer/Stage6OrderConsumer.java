package com.kafkastudy.stage6.consumer;

import com.kafkastudy.stage4.dto.OrderCreatedEvent;
import com.kafkastudy.stage6.event.Stage6OrderEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import static com.kafkastudy.stage6.config.Stage6Topic.STAGE_6_ORDER_TOPIC;

@Slf4j
@Component
public class Stage6OrderConsumer {


    @KafkaListener(
            topics = STAGE_6_ORDER_TOPIC,
            groupId = "stage6-order-group",
            properties = {
                    "value.deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
                    "spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JacksonJsonDeserializer",
                    "spring.json.trusted.packages=*",
                    "spring.json.value.default.type=com.kafkastudy.stage6.event.Stage6OrderEvent"
            }
    )
    public void stage6OrderConsumerGroup(ConsumerRecord<String, Stage6OrderEvent> record) {
        log.info("[Stage6OrderConsumer.stage6OrderConsumerGroup] key={}, partition={}, offset={}", record.key(), record.partition(), record.offset());
        Stage6OrderEvent order = record.value();
        log.info("[Stage6OrderConsumer.stage6OrderConsumerGroup] 결제 성공 order={}", order);
    }
}
