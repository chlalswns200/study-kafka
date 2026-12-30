package com.kafkastudy.stage6.consumer;

import com.kafkastudy.stage6.entity.Stage6Payment;
import com.kafkastudy.stage6.event.Stage6OrderEvent;
import com.kafkastudy.stage6.service.Stage6Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.stereotype.Component;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import static com.kafkastudy.stage6.config.Stage6Topic.STAGE_6_ORDER_DLT_TOPIC;
import static com.kafkastudy.stage6.config.Stage6Topic.STAGE_6_ORDER_TOPIC;

@Slf4j
@Component
@RequiredArgsConstructor
public class Stage6OrderConsumer {

    private final Stage6Service stage6Service;


    @KafkaListener(
            topics = STAGE_6_ORDER_TOPIC,
            groupId = "stage6-order-group",
            containerFactory = "stage6KafkaListener",
            properties = {
                    "value.deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
                    "spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JacksonJsonDeserializer",
                    "spring.json.trusted.packages=com.kafkastudy.*",
                    "spring.json.value.default.type=com.kafkastudy.stage6.event.Stage6OrderEvent"
            }
    )
    public void stage6OrderConsumerGroup(ConsumerRecord<String, Stage6OrderEvent> record) {
        log.info("[Stage6OrderConsumer.stage6OrderConsumerGroup] key={}, partition={}, offset={}",
                record.key(), record.partition(), record.offset());
        Stage6OrderEvent order = record.value();

        if (order == null) {
            throw new IllegalArgumentException("주문 데이터가 null입니다.");
        }

        if (order.orderId() != null && order.orderId().startsWith("fail")) {
            log.warn("[Stage6OrderConsumer] 일시적 장애 발생 - orderId={}", order.orderId());
            throw new IllegalStateException("일시적 장애: orderId=" + order.orderId());
        }

        if (order.quantity() <= 0) {
            log.warn("[Stage6OrderConsumer] 데이터 오류 발생 - orderId={}, quantity={}", order.orderId(), order.quantity());
            throw new IllegalArgumentException("수량은 1 이상이어야 합니다: quantity=" + order.quantity());
        }

        if (order.eventId() == null) {
            throw new IllegalArgumentException("등록된 eventId가 없습니다.");
        }

        try {
            Stage6Payment savedPayment = stage6Service.savePaymentEvent(order.eventId(), order.orderId(), order.quantity());
            log.info("[Stage6OrderConsumer.stage6OrderConsumerGroup] 결제 성공 savedPayment={}", savedPayment);
        } catch (DataIntegrityViolationException e) {
            log.info("[Stage6OrderConsumer.stage6OrderConsumerGroup] 중복 건너뜀");
        }
    }

    @KafkaListener(
            topics = STAGE_6_ORDER_DLT_TOPIC,
            groupId = "stage6-dlt-group"
    )
    public void stage6DltConsumerGroup(ConsumerRecord<String, String> record) {
        Header causeHeader = record.headers().lastHeader(KafkaHeaders.DLT_EXCEPTION_CAUSE_FQCN);
        String exceptionCause = (causeHeader != null)
                ? new String(causeHeader.value(), StandardCharsets.UTF_8)
                : "unknown";

        Header offsetHeader = record.headers().lastHeader(KafkaHeaders.DLT_ORIGINAL_OFFSET);
        Long originalOffset = (offsetHeader != null)
                ? ByteBuffer.wrap(offsetHeader.value()).getLong()
                : null;

        log.error("[Stage6DltConsumer] DLT 수신 - value={}, exceptionCause={}, originalOffset={}",
                record.value(), exceptionCause, originalOffset);
    }
}
