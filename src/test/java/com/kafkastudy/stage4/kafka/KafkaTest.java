package com.kafkastudy.stage4.kafka;

import com.kafkastudy.stage4.dto.OrderCreatedEvent;
import com.kafkastudy.stage4.dto.OrderRequest;
import com.kafkastudy.stage4.producer.Stage4Producer;
import com.kafkastudy.stage4.store.ReceivedOrderStore;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.test.context.EmbeddedKafka;

import java.time.Duration;
import java.time.Instant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}")
@EmbeddedKafka(partitions = 3, topics = "stage4-orders")
class KafkaTest {

        // Stage4Producer, ReceivedOrderStore 주입
        @Autowired
        private Stage4Producer producer;
        @Autowired
        private ReceivedOrderStore orderStore;

        private static final String ORDER_TOPIC = "stage4-orders";


        @Test
        void produceSuccessTest() {
                // given: 이벤트 하나 만들기
                OrderCreatedEvent event = new OrderCreatedEvent("eventId1", "orderId3", "pn-123", 1, 5000L, Instant.now());

                // when: producer로 발행
                producer.send(ORDER_TOPIC, event);

                // then: Awaitility로 "Store에 이 eventId가 들어올 때까지" 기다리며 확인
                Awaitility.await()
                        .atMost(Duration.ofSeconds(5))
                        .pollInterval(Duration.ofMillis(100))
                        .untilAsserted(()-> {
                                assertThat(orderStore.count()).isEqualTo(1);
                                OrderCreatedEvent savedEvent = orderStore.getAll().get(0);
                                assertThat(savedEvent.eventId()).isEqualTo("eventId1");
                        });
        }
}
