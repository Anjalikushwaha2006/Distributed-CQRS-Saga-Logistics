# Inventory Service

Microservice for stock checking and inventory updates in the Distributed CQRS and Saga Logistics system (Spring Boot 4.1.4).

## Overview
- Port: 8082
- Base URL: http://localhost:8082/api/inventory
- Base Package: com.zaalima.inventory
- Branch: heena-inventory-service

## CQRS Structure
- Command Model (InventoryCommand): Append-only commandLog for ADD_STOCK and SET_STOCK.
- Query Model (InventoryView): Read-optimized queryStore for current stock.
- Domain (InventoryStatus): IN_STOCK, LOW_STOCK (5 or fewer), OUT_OF_STOCK (0 or fewer).

## REST API Endpoints
- POST /api/inventory - Add stock
- PUT /api/inventory/{productId} - Update stock
- GET /api/inventory/{productId} - Get stock view
- GET /api/inventory - List all stock views
- GET /api/inventory/{productId}/check?required=N - Check availability
- GET /api/inventory/commands - View command history

## Run Locally (Java 21)
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run

## Run Locally (Java 22)
.\mvnw.cmd test -Dmaven.compiler.release=22
.\mvnw.cmd spring-boot:run -Dmaven.compiler.release=22
