package com.kafkastudy.stage5.controller;

import com.kafkastudy.stage4.dto.OrderCreatedEvent;
import com.kafkastudy.stage4.dto.OrderRequest;
import com.kafkastudy.stage4.producer.Stage4Producer;
import com.kafkastudy.stage5.dto.Stage5MessageRequest;
import com.kafkastudy.stage5.producer.Stage5Producer;
import com.kafkastudy.stage5.producer.Stage5Producer2;
import com.kafkastudy.stage5.producer.Stage5Producer3;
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
    private final Stage5Producer2 producer2;
    private final Stage5Producer3 producer3;

    @PostMapping("/stage5/messages")
    public CompletableFuture<ResponseEntity<Void>> orders(@RequestBody @Valid Stage5MessageRequest request) {
        if (request.ack().equals("0")) {
            CompletableFuture<SendResult<String, String>> future = producer.send(request.key(), request.value(), request.ack());
            return future.thenApply(result -> ResponseEntity.accepted().<Void>build())
                    .exceptionally(ex -> ResponseEntity.internalServerError().build());
        } else if (request.ack().equals("1")) {
            CompletableFuture<SendResult<String, String>> future = producer2.send(request.key(), request.value(), request.ack());
            return future.thenApply(result -> ResponseEntity.accepted().<Void>build())
                    .exceptionally(ex -> ResponseEntity.internalServerError().build());
        } else {
            CompletableFuture<SendResult<String, String>> future = producer3.send(request.key(), request.value(), request.ack());
            return future.thenApply(result -> ResponseEntity.accepted().<Void>build())
                    .exceptionally(ex -> ResponseEntity.internalServerError().build());
        }
    }
}
