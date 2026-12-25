package com.zaalima.inventory.query;

import com.zaalima.inventory.domain.InventoryStatus;
import java.time.Instant;

public class InventoryView {
    private String productId;
    private String productName;
    private int availableQuantity;
    private InventoryStatus status;
    private Instant lastUpdated;

    public InventoryView() {
    }

    public InventoryView(String productId, String productName, int availableQuantity, InventoryStatus status, Instant lastUpdated) {
        this.productId = productId;
        this.productName = productName;
        this.availableQuantity = availableQuantity;
        this.status = status;
        this.lastUpdated = lastUpdated;
    }

    public String getProductId() {
        return productId;
    }

    public void setProductId(String productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public int getAvailableQuantity() {
        return availableQuantity;
    }

    public void setAvailableQuantity(int availableQuantity) {
        this.availableQuantity = availableQuantity;
    }

    public InventoryStatus getStatus() {
        return status;
    }

    public void setStatus(InventoryStatus status) {
        this.status = status;
    }

    public Instant getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(Instant lastUpdated) {
        this.lastUpdated = lastUpdated;
    }
}
