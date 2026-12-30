package com.kafkastudy.stage6.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "stage6_payment")
public class Stage6Payment {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String eventId;
    private String orderId;
    private Integer quantity;

    public static Stage6Payment of(String eventId, String orderId, Integer quantity) {
        Stage6Payment stage6Payment = new Stage6Payment();
        stage6Payment.eventId = eventId;
        stage6Payment.orderId = orderId;
        stage6Payment.quantity = quantity;
        return stage6Payment;
    }

}
