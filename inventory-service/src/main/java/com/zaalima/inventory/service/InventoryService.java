package com.zaalima.inventory.service;

import com.zaalima.inventory.api.dto.AddStockRequest;
import com.zaalima.inventory.api.dto.UpdateStockRequest;
import com.zaalima.inventory.command.InventoryCommand;
import com.zaalima.inventory.domain.InventoryStatus;
import com.zaalima.inventory.event.InventoryEvent;
import com.zaalima.inventory.event.InventoryEventStore;
import com.zaalima.inventory.event.InventoryEventType;
import com.zaalima.inventory.kafka.InventoryEventProducer;
import com.zaalima.inventory.query.InventoryView;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class InventoryService {
    private static final int LOW_STOCK_THRESHOLD = 5;

    private final Map<String, InventoryView> queryStore = new ConcurrentHashMap<>();
    private final List<InventoryCommand> commandLog = new CopyOnWriteArrayList<>();
    private final InventoryEventStore eventStore;
    private final InventoryEventProducer eventProducer;

    public InventoryService(InventoryEventStore eventStore, InventoryEventProducer eventProducer) {
        this.eventStore = eventStore;
        this.eventProducer = eventProducer;
    }

    public InventoryView addStock(AddStockRequest request) {
        Instant now = Instant.now();
        commandLog.add(new InventoryCommand(
                request.productId(),
                request.productName(),
                request.quantity(),
                "ADD_STOCK",
                now
        ));

        InventoryView updated = queryStore.compute(request.productId(), (id, existing) -> {
            int newQuantity = (existing == null ? 0 : existing.getAvailableQuantity()) + request.quantity();
            return new InventoryView(id, request.productName(), newQuantity, resolveStatus(newQuantity), now);
        });

        recordAndPublish(InventoryEvent.create(
                null,
                request.productId(),
                request.productName(),
                request.quantity(),
                updated.getAvailableQuantity(),
                InventoryEventType.STOCK_ADDED,
                "Stock added"
        ));

        return updated;
    }

    public Optional<InventoryView> updateStock(String productId, UpdateStockRequest request) {
        InventoryView existing = queryStore.get(productId);
        if (existing == null) {
            return Optional.empty();
        }

        Instant now = Instant.now();
        int delta = request.quantity() - existing.getAvailableQuantity();
        commandLog.add(new InventoryCommand(productId, existing.getProductName(), delta, "SET_STOCK", now));

        InventoryView updated = new InventoryView(
                productId,
                existing.getProductName(),
                request.quantity(),
                resolveStatus(request.quantity()),
                now
        );
        queryStore.put(productId, updated);

        recordAndPublish(InventoryEvent.create(
                null,
                productId,
                existing.getProductName(),
                delta,
                updated.getAvailableQuantity(),
                InventoryEventType.STOCK_UPDATED,
                "Stock updated"
        ));

        return Optional.of(updated);
    }

    public boolean reserveStock(String orderId, String productId, int quantity, String reason) {
        InventoryView existing = queryStore.get(productId);
        if (existing == null || existing.getAvailableQuantity() < quantity) {
            recordAndPublish(InventoryEvent.create(
                    orderId,
                    productId,
                    existing == null ? "UNKNOWN" : existing.getProductName(),
                    0,
                    existing == null ? 0 : existing.getAvailableQuantity(),
                    InventoryEventType.STOCK_RESERVATION_FAILED,
                    existing == null ? "Product not found" : "Insufficient stock"
            ));
            return false;
        }

        Instant now = Instant.now();
        int newQuantity = existing.getAvailableQuantity() - quantity;
        commandLog.add(new InventoryCommand(productId, existing.getProductName(), -quantity, "RESERVE_STOCK", now));

        InventoryView updated = new InventoryView(
                productId,
                existing.getProductName(),
                newQuantity,
                resolveStatus(newQuantity),
                now
        );
        queryStore.put(productId, updated);

        recordAndPublish(InventoryEvent.create(
                orderId,
                productId,
                existing.getProductName(),
                -quantity,
                newQuantity,
                InventoryEventType.STOCK_RESERVED,
                reason == null ? "Stock reserved for order" : reason
        ));
        return true;
    }

    public Optional<InventoryView> releaseStock(String orderId, String productId, int quantity, String reason) {
        InventoryView existing = queryStore.get(productId);
        if (existing == null) {
            return Optional.empty();
        }

        Instant now = Instant.now();
        int newQuantity = existing.getAvailableQuantity() + quantity;
        commandLog.add(new InventoryCommand(productId, existing.getProductName(), quantity, "RELEASE_STOCK", now));

        InventoryView updated = new InventoryView(
                productId,
                existing.getProductName(),
                newQuantity,
                resolveStatus(newQuantity),
                now
        );
        queryStore.put(productId, updated);

        recordAndPublish(InventoryEvent.create(
                orderId,
                productId,
                existing.getProductName(),
                quantity,
                newQuantity,
                InventoryEventType.STOCK_RELEASED,
                reason == null ? "Stock released (compensation)" : reason
        ));
        return Optional.of(updated);
    }

    public Optional<InventoryView> getStock(String productId) {
        return Optional.ofNullable(queryStore.get(productId));
    }

    public List<InventoryView> getAllStock() {
        return new ArrayList<>(queryStore.values());
    }

    public List<InventoryCommand> getCommandHistory() {
        return new ArrayList<>(commandLog);
    }

    public List<InventoryEvent> getAllEvents() {
        return eventStore.getAllEvents();
    }

    public List<InventoryEvent> getEventsByProductId(String productId) {
        return eventStore.getEventsByProductId(productId);
    }

    public List<InventoryEvent> getEventsByOrderId(String orderId) {
        return eventStore.getEventsByOrderId(orderId);
    }

    public boolean isInStock(String productId, int requiredQuantity) {
        InventoryView view = queryStore.get(productId);
        return view != null && view.getAvailableQuantity() >= requiredQuantity;
    }

    private void recordAndPublish(InventoryEvent event) {
        eventStore.append(event);
        eventProducer.publish(event);
    }

    private InventoryStatus resolveStatus(int quantity) {
        if (quantity <= 0) {
            return InventoryStatus.OUT_OF_STOCK;
        }
        if (quantity <= LOW_STOCK_THRESHOLD) {
            return InventoryStatus.LOW_STOCK;
        }
        return InventoryStatus.IN_STOCK;
    }
}