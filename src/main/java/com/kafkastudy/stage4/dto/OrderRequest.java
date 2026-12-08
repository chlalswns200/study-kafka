package com.kafkastudy.stage4.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record OrderRequest(
        @NotBlank
        String orderId,
        @NotBlank
        String productName,
        @NotNull
        @Min(value = 1)
        Integer quantity,
        @NotNull
        @Positive
        Long price) {
}
