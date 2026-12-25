package com.zaalima.inventory.service;

import com.zaalima.inventory.api.dto.AddStockRequest;
import com.zaalima.inventory.api.dto.UpdateStockRequest;
import com.zaalima.inventory.command.InventoryCommand;
import com.zaalima.inventory.domain.InventoryStatus;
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

    public InventoryView addStock(AddStockRequest request) {
        Instant now = Instant.now();
        InventoryCommand command = new InventoryCommand(
                request.productId(),
                request.productName(),
                request.quantity(),
                "ADD_STOCK",
                now
        );
        commandLog.add(command);

        return queryStore.compute(request.productId(), (id, existing) -> {
            int newQuantity = (existing == null ? 0 : existing.getAvailableQuantity()) + request.quantity();
            return new InventoryView(
                    id,
                    request.productName(),
                    newQuantity,
                    resolveStatus(newQuantity),
                    now
            );
        });
    }

    public Optional<InventoryView> updateStock(String productId, UpdateStockRequest request) {
        InventoryView existing = queryStore.get(productId);
        if (existing == null) {
            return Optional.empty();
        }

        Instant now = Instant.now();
        int delta = request.quantity() - existing.getAvailableQuantity();
        InventoryCommand command = new InventoryCommand(
                productId,
                existing.getProductName(),
                delta,
                "SET_STOCK",
                now
        );
        commandLog.add(command);

        InventoryView updated = new InventoryView(
                productId,
                existing.getProductName(),
                request.quantity(),
                resolveStatus(request.quantity()),
                now
        );
        queryStore.put(productId, updated);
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

    public boolean isInStock(String productId, int requiredQuantity) {
        InventoryView view = queryStore.get(productId);
        return view != null && view.getAvailableQuantity() >= requiredQuantity;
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
