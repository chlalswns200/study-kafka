package com.kafkastudy.stage4.dto;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

public record OrderCreatedEvent(String eventId, String orderId, String productName
                              , Integer quantity, Long price, Instant occurredAt) {
    public static OrderCreatedEvent of(OrderRequest request) {
        return new OrderCreatedEvent(
                UUID.randomUUID().toString(),
                request.orderId(),
                request.productName(),
                request.quantity(),
                request.price(),
                Instant.now()
        );
    }
}
