package com.kafkastudy.stage6.repository;

import com.kafkastudy.stage6.entity.Stage6ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface Stage6ProcessedRepository extends JpaRepository<Stage6ProcessedEvent, Long> {
    Stage6ProcessedEvent findByEventId(String eventId);
}
