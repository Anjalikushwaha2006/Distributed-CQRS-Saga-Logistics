package com.zaalima.inventory.api;

import com.zaalima.inventory.api.dto.AddStockRequest;
import com.zaalima.inventory.api.dto.StockReservationRequest;
import com.zaalima.inventory.api.dto.UpdateStockRequest;
import com.zaalima.inventory.command.InventoryCommand;
import com.zaalima.inventory.event.InventoryEvent;
import com.zaalima.inventory.query.InventoryView;
import com.zaalima.inventory.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {
    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @PostMapping
    public ResponseEntity<InventoryView> addStock(@Valid @RequestBody AddStockRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(inventoryService.addStock(request));
    }

    @PutMapping("/{productId}")
    public ResponseEntity<InventoryView> updateStock(
            @PathVariable String productId,
            @Valid @RequestBody UpdateStockRequest request
    ) {
        return inventoryService.updateStock(productId, request)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{productId}")
    public ResponseEntity<InventoryView> getStock(@PathVariable String productId) {
        return inventoryService.getStock(productId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<List<InventoryView>> getAllStock() {
        return ResponseEntity.ok(inventoryService.getAllStock());
    }

    @GetMapping("/{productId}/check")
    public ResponseEntity<Map<String, Object>> checkAvailability(
            @PathVariable String productId,
            @RequestParam(defaultValue = "1") int required
    ) {
        boolean available = inventoryService.isInStock(productId, required);
        return ResponseEntity.ok(Map.of(
                "productId", productId,
                "required", required,
                "available", available
        ));
    }

    @GetMapping("/commands")
    public ResponseEntity<List<InventoryCommand>> getCommandHistory() {
        return ResponseEntity.ok(inventoryService.getCommandHistory());
    }

    @PostMapping("/reserve")
    public ResponseEntity<Map<String, Object>> reserveStock(@Valid @RequestBody StockReservationRequest request) {
        boolean reserved = inventoryService.reserveStock(
                request.orderId(), request.productId(), request.quantity(), request.reason());
        if (!reserved) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of(
                            "status", "STOCK_RESERVATION_FAILED",
                            "orderId", request.orderId(),
                            "productId", request.productId()
                    ));
        }
        return ResponseEntity.ok(Map.of(
                "status", "STOCK_RESERVED",
                "orderId", request.orderId(),
                "productId", request.productId()
        ));
    }

    @PostMapping("/release")
    public ResponseEntity<InventoryView> releaseStock(@Valid @RequestBody StockReservationRequest request) {
        return inventoryService.releaseStock(
                        request.orderId(), request.productId(), request.quantity(), request.reason())
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/events")
    public List<InventoryEvent> getAllEvents() {
        return inventoryService.getAllEvents();
    }

    @GetMapping("/events/product/{productId}")
    public List<InventoryEvent> getEventsByProduct(@PathVariable String productId) {
        return inventoryService.getEventsByProductId(productId);
    }

    @GetMapping("/events/order/{orderId}")
    public List<InventoryEvent> getEventsByOrder(@PathVariable String orderId) {
        return inventoryService.getEventsByOrderId(orderId);
    }
}
