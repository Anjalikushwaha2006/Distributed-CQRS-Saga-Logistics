package com.zaalima.inventory.command;

import java.time.Instant;

public class InventoryCommand {
    private String productId;
    private String productName;
    private int quantityChange;
    private String commandType;
    private Instant timestamp;

    public InventoryCommand() {
    }

    public InventoryCommand(String productId, String productName, int quantityChange, String commandType, Instant timestamp) {
        this.productId = productId;
        this.productName = productName;
        this.quantityChange = quantityChange;
        this.commandType = commandType;
        this.timestamp = timestamp;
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

    public int getQuantityChange() {
        return quantityChange;
    }

    public void setQuantityChange(int quantityChange) {
        this.quantityChange = quantityChange;
    }

    public String getCommandType() {
        return commandType;
    }

    public void setCommandType(String commandType) {
        this.commandType = commandType;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
