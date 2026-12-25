# Shipping Service

Part of the Distributed CQRS & Saga Logistics Ecosystem developed as part of the Zaalima internship project.

## Overview

The Shipping Service manages shipment creation, shipment tracking, and delivery status updates.

## Technologies

- Java 21
- Spring Boot 4.1.4
- Maven
- Spring Web MVC
- Jakarta Validation

## Features

- Create shipments
- Retrieve shipment details by ID
- Retrieve all shipments
- Update delivery status
- Separate Command and Query models
- Request validation

## API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/shipments` | Create shipment |
| GET | `/api/shipments/{id}` | Get shipment |
| GET | `/api/shipments` | Get all shipments |
| PATCH | `/api/shipments/{id}/status` | Update status |

## Shipment Statuses

- CREATED
- SHIPPED
- IN_TRANSIT
- DELIVERED
- CANCELLED

## Run Locally

```bash
cd shipping-service
./mvnw spring-boot:run
```

On Windows, use:

```powershell
.\mvnw.cmd spring-boot:run
```

**Note:** The current implementation uses in-memory storage. Data resets when the application restarts. Database persistence and Kafka integration are planned for subsequent project stages.