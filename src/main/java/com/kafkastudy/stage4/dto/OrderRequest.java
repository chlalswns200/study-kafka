package com.kafkastudy.stage4.dto;

public record OrderRequest(String orderId, String productName, Integer quantity, Long price) {
}
