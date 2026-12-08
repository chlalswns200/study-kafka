package com.kafkastudy.stage4.consumer;

import com.kafkastudy.stage4.dto.OrderCreatedEvent;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.concurrent.CopyOnWriteArrayList;

@Slf4j
@Component
public class Stage4Consumer {

    private final CopyOnWriteArrayList<OrderCreatedEvent> orderCreatedEvents = new CopyOnWriteArrayList<>();

    @KafkaListener(
            topics = "stage4-orders",
            groupId = "stage4-order-group",
            properties = {
                    "value.deserializer=org.springframework.kafka.support.serializer.JacksonJsonDeserializer",
                    "spring.json.trusted.packages=com.kafkastudy.*"
            })
    public void stage4OrderConsumerGroup(ConsumerRecord<String, OrderCreatedEvent> record) {
        log.info("[MessageConsumer.stage4OrderConsumerGroup] key={}, partition={}, offset={}", record.key(), record.partition(), record.offset());
        OrderCreatedEvent order = record.value();
        orderCreatedEvents.add(order);
        log.info("[MessageConsumer.stage4OrderConsumerGroup] 결제 성공 order={}", order);
        log.info("[MessageConsumer.stage4OrderConsumerGroup] 결제 목록 orders={}", orderCreatedEvents);
    }
}
