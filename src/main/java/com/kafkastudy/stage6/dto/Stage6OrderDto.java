package com.kafkastudy.stage6.dto;

import com.kafkastudy.stage6.event.Stage6OrderEvent;
import lombok.NoArgsConstructor;

public record Stage6OrderDto(String eventId, String orderId, Integer quantity) {
}
