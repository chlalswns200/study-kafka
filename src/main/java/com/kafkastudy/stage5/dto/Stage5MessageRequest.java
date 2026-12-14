package com.kafkastudy.stage5.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record Stage5MessageRequest(
        @NotBlank
        String key,
        @NotBlank
        String value,
        @NotBlank
        @Pattern(regexp = "^(0|1|all)$", message = "0,1,all 중 하나만 입력 가능합니다.")
        String acks) {
}
