package com.kafkastudy.stage6.service;

import com.kafkastudy.stage6.entity.Stage6Payment;
import com.kafkastudy.stage6.entity.Stage6ProcessedEvent;
import com.kafkastudy.stage6.repository.Stage6PaymentRepository;
import com.kafkastudy.stage6.repository.Stage6ProcessedRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class Stage6Service {
    private final Stage6PaymentRepository stage6PaymentRepository;
    private final Stage6ProcessedRepository stage6ProcessedRepository;

    @Transactional
    public Stage6Payment savePaymentEvent(String eventId, String orderId, Integer quantity) {
        stage6ProcessedRepository.save(Stage6ProcessedEvent.of(eventId));
        return stage6PaymentRepository.save(Stage6Payment.of(eventId, orderId, quantity));
    }
}
