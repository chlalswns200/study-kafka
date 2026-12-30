package com.kafkastudy.stage6.repository;

import com.kafkastudy.stage6.entity.Stage6Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface Stage6PaymentRepository extends JpaRepository<Stage6Payment, Long> {
    Optional<Stage6Payment> findByEventId(String eventId);
}
