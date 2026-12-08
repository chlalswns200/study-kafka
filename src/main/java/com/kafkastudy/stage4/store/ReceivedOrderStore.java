package com.kafkastudy.stage4.store;

import com.kafkastudy.stage4.dto.OrderCreatedEvent;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class ReceivedOrderStore {

    private final CopyOnWriteArrayList<OrderCreatedEvent> orderStore = new CopyOnWriteArrayList<>();

    public void add(OrderCreatedEvent event) {
        orderStore.add(event);
    }

    public List<OrderCreatedEvent> getAll() {
        return List.copyOf(orderStore);
    }

    public int count() {
        return orderStore.size();
    }

    public void clear() {
        orderStore.clear();
    }
}
