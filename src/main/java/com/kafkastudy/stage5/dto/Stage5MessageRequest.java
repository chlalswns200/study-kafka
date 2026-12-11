package com.kafkastudy.stage5.dto;

import jakarta.validation.constraints.NotBlank;

public record Stage5MessageRequest(
        @NotBlank
        String key,
        @NotBlank
        String value,
        @NotBlank
        String ack) {
}
