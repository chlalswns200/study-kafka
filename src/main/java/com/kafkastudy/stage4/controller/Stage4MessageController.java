package com.kafkastudy.stage4.controller;

import com.kafkastudy.stage4.dto.OrderCreatedEvent;
import com.kafkastudy.stage4.dto.OrderRequest;
import com.kafkastudy.stage4.producer.Stage4Producer;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.support.SendResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.CompletableFuture;

@RestController
@RequiredArgsConstructor
public class Stage4MessageController {
    private final Stage4Producer producer;

    @PostMapping("/orders")
    public CompletableFuture<ResponseEntity<Void>> orders(@RequestBody @Valid OrderRequest request) {
        CompletableFuture<SendResult<String, OrderCreatedEvent>> future = producer.send("stage4-orders", OrderCreatedEvent.of(request));
        return future.thenApply(result -> ResponseEntity.accepted().<Void>build())
                .exceptionally(ex -> ResponseEntity.internalServerError().build());
    }
}
