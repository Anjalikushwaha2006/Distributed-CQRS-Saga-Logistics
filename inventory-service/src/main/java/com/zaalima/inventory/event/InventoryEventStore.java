package com.zaalima.inventory.event;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class InventoryEventStore {
    private final List<InventoryEvent> events = new CopyOnWriteArrayList<>();

    public InventoryEvent append(InventoryEvent event) {
        events.add(event);
        return event;
    }

    public List<InventoryEvent> getAllEvents() {
        return List.copyOf(events);
    }

    public List<InventoryEvent> getEventsByProductId(String productId) {
        return events.stream()
                .filter(e -> productId.equals(e.productId()))
                .toList();
    }

    public List<InventoryEvent> getEventsByOrderId(String orderId) {
        return events.stream()
                .filter(e -> orderId != null && orderId.equals(e.orderId()))
                .toList();
    }
}