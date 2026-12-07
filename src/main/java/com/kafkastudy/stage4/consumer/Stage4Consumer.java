package com.kafkastudy.stage4.consumer;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class Stage4Consumer {

    @KafkaListener(topics = "stage4-orders", groupId = "stage4-order-group")
    public void stage4OrderConsumerGroup(ConsumerRecord<String, String> record, Acknowledgment ack) {
        String key = record.key();
        int partition = record.partition();
        long offset = record.offset();
        String value = record.value();

        log.info("[MessageConsumer.stage2ConsumerGroupA] key={}, partition={}, offset={}, value={}, ack={}", key, partition, offset, value,ack);
        ack.acknowledge();
    }
}
