package com.kafkastudy.stage6.controller;

import com.kafkastudy.stage6.dto.Stage6OrderDto;
import com.kafkastudy.stage6.event.Stage6OrderEvent;
import com.kafkastudy.stage6.producer.Stage6Producer;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.support.SendResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.CompletableFuture;

import static com.kafkastudy.stage6.config.Stage6Topic.STAGE_6_ORDER_TOPIC;

@RestController
@RequiredArgsConstructor
public class Stage6OrderController {

    private final Stage6Producer producer;

    @PostMapping("/stage6/orders")
    public CompletableFuture<ResponseEntity<Void>> orders(@RequestBody Stage6OrderDto request) {
        CompletableFuture<SendResult<String, Stage6OrderEvent>> future = producer.send(STAGE_6_ORDER_TOPIC, Stage6OrderEvent.from(request));
        return future.thenApply(result -> ResponseEntity.accepted().<Void>build())
                .exceptionally(ex -> ResponseEntity.internalServerError().build());
    }
}
