package com.kafkastudy.stage6.event;

import com.kafkastudy.stage6.dto.Stage6OrderDto;

import java.util.UUID;

public record Stage6OrderEvent(String eventId, String orderId, Integer quantity) {
    public static Stage6OrderEvent from(Stage6OrderDto dto) {
        String eventId = UUID.randomUUID().toString();
        return new Stage6OrderEvent(eventId, dto.orderId(), dto.quantity());
    }
}
