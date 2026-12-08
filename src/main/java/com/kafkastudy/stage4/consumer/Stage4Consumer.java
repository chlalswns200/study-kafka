package com.kafkastudy.stage4.consumer;

import com.kafkastudy.stage4.dto.OrderCreatedEvent;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class Stage4Consumer {

    @KafkaListener(
            topics = "stage4-orders",
            groupId = "stage4-order-group",
            properties = {
                    "value.deserializer=org.springframework.kafka.support.serializer.JacksonJsonDeserializer",
                    "spring.json.trusted.packages=com.kafkastudy.*"
            })
    public void stage4OrderConsumerGroup(ConsumerRecord<String, OrderCreatedEvent> record) {
        OrderCreatedEvent order = record.value();
        log.info("[MessageConsumer.stage4OrderConsumerGroup] key={}, partition={}, offset={}", record.key(), record.partition(), record.offset());
        log.info("[MessageConsumer.stage4OrderConsumerGroup] 결제 성공 order={}", order);
    }
}
