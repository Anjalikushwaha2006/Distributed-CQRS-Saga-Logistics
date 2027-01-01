# Order Service

Order microservice and Saga coordinator for the **Distributed CQRS Saga Logistics** project (Zaalima Development internship, Project 2).

## Responsibilities

- Create and manage orders, with separate **Command (write)** and **Query (read)** models (CQRS)
- Orchestrate the order **saga** across the Inventory, Payment and Shipping services using Kafka
- Trigger **compensating actions** (rollback) when a downstream step fails
- Store every change as an **immutable, append-only event** and rebuild state from it on startup

## Tech stack

- Java 21, Spring Boot 4.1.4 (Spring Web MVC, Validation, Actuator)
- Spring for Apache Kafka (`spring-boot-starter-kafka`)
- JUnit 5, Maven wrapper (`./mvnw`)

## Architecture

### CQRS

| Side | Class | Description |
|------|-------|-------------|
| Command (write) | `OrderCommand` | Immutable record; every create / status change is a new command |
| Query (read) | `OrderView` | Latest state of each order, built from the commands (projection) |

### Saga flow (orchestration)

The Order Service is the saga coordinator (`SagaCoordinator`). It listens to the responses of the other services and decides the next step.

```text
POST /api/orders            status: CREATED
  -> publish ReserveStock
StockReserved               status: STOCK_RESERVED
  -> publish ProcessPayment
PaymentSuccessful           status: PAYMENT_COMPLETED
  -> publish CreateShipment
ShipmentCreated             status: CONFIRMED
```

### Compensation (rollback)

| Incoming event | Action | Final status |
|----------------|--------|--------------|
| `StockReservationFailed` | Nothing was reserved, so no rollback needed | `CANCELLED` |
| `PaymentFailed` | Publish `ReleaseStock` | `CANCELLED` |
| `ShipmentFailed` | Publish `RefundPayment` and `ReleaseStock` | `CANCELLED` |

Order statuses: `CREATED`, `STOCK_RESERVED`, `PAYMENT_COMPLETED`, `CONFIRMED`, `CANCELLED`.

## Kafka contract

- Broker: `localhost:9092`, consumer group: `order-service`
- Message format (JSON): `{ eventId, eventType, orderId, timestamp, payload }`
- The Kafka message key is the `orderId`, so all messages of one order stay in order.

**Published by the Order Service** to `order-events` (services filter by `eventType`):

| eventType | Payload |
|-----------|---------|
| `ReserveStock` | `productId`, `quantity` |
| `ProcessPayment` | `customerName`, `productId`, `quantity` |
| `CreateShipment` | `customerName`, `productId`, `quantity` |
| `ReleaseStock` | `reason`, `productId`, `quantity` |
| `RefundPayment` | `reason`, `productId`, `quantity` |

**Consumed by the Order Service:**

| Topic | eventTypes |
|-------|------------|
| `inventory-events` | `StockReserved`, `StockReservationFailed` |
| `payment-events` | `PaymentSuccessful`, `PaymentFailed` |
| `shipping-events` | `ShipmentCreated`, `ShipmentFailed` |

Failure events should include a `reason` in the payload.

## REST API (port 8081)

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/orders` | Create an order (starts the saga). Returns `201` |
| GET | `/api/orders/{id}` | Get one order (`404` if not found) |
| GET | `/api/orders` | List all orders |
| PUT | `/api/orders/{id}/status` | Update the status manually |
| GET | `/api/orders/commands` | List the command log (write side) |

Create order request:

```json
{ "customerName": "Asha", "productId": "P1", "quantity": 2 }
```

Validation: `customerName` and `productId` must not be blank, `quantity` must be at least 1.

## Event store

Every order command is appended as one JSON line to `data/order-events.jsonl` (append-only, never modified). On startup the file is replayed to rebuild the in-memory state, so orders survive a restart. The location can be changed with `order.event-store.path`.

## Configuration

`src/main/resources/application.properties`:

```properties
spring.application.name=order-service
server.port=8081
spring.kafka.bootstrap-servers=localhost:9092
spring.kafka.consumer.group-id=order-service
spring.kafka.consumer.auto-offset-reset=earliest
spring.kafka.producer.properties.max.block.ms=10000
order.event-store.path=data/order-events.jsonl
```

## Run

1. Start a Kafka broker on `localhost:9092` (for example the single-node `docker-compose.yml` in the `payment-service` folder: `docker compose up -d`).
2. Start the service:

```bash
cd order-service
./mvnw spring-boot:run
```

## Tests

```bash
cd order-service
./mvnw test
```

- `SagaFlowTest`: success flow and the three failure / compensation flows (no Kafka needed)
- `EventStoreTest`: orders survive a restart
- `OrderServiceApplicationTests`: the application context starts

The service was also verified against a real single-node Kafka broker: creating an order publishes `ReserveStock`, and simulated responses from the other services drive the order to `CONFIRMED`.

## Project structure

```text
src/main/java/com/zaalima/order
  api/        REST controller and request DTOs
  command/    OrderCommand (write model)
  query/      OrderView (read model)
  domain/     OrderStatus
  event/      EventTypes, SagaMessage
  kafka/      SagaPublisher, SagaCoordinator
  service/    OrderService
  store/      EventStore (append-only file)
```

## Known limitations

- If Kafka is unavailable when an order is created, the order is stored but stays in `CREATED` (the command is not retried; an outbox pattern would solve this).
- The read model is kept in memory and rebuilt from the event store at startup.
