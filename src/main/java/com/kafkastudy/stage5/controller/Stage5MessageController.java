package com.kafkastudy.stage5.controller;

import com.kafkastudy.stage4.dto.OrderCreatedEvent;
import com.kafkastudy.stage4.dto.OrderRequest;
import com.kafkastudy.stage4.producer.Stage4Producer;
import com.kafkastudy.stage5.dto.Stage5MessageRequest;
import com.kafkastudy.stage5.producer.Stage5Producer;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.support.SendResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.CompletableFuture;

import static com.kafkastudy.stage5.topic.Stage5Topic.STAGE5_TOPIC_NAME;

@RestController
@RequiredArgsConstructor
public class Stage5MessageController {
    private final Stage5Producer producer;

    @PostMapping("/stage5/messages")
    public CompletableFuture<ResponseEntity<Void>> orders(@RequestBody @Valid Stage5MessageRequest request) {
        CompletableFuture<SendResult<String, String>> future = producer.send(request.key(), request.value(), request.acks());
        return future.thenApply(result -> ResponseEntity.accepted().<Void>build())
                .exceptionally(ex -> ResponseEntity.internalServerError().build());
    }
}
