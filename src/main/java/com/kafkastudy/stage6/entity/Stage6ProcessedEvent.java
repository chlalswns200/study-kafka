package com.kafkastudy.stage6.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "stage6_processed_event")
public class Stage6ProcessedEvent {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String eventId;

    public static Stage6ProcessedEvent of(String eventId) {
        Stage6ProcessedEvent stage6Payment = new Stage6ProcessedEvent();
        stage6Payment.eventId = eventId;
        return stage6Payment;
    }

}
