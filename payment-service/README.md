# Payment Service

Payment microservice for the Distributed Logistics Management System (Spring Boot, Kafka, CQRS, Saga).

> **Status:** written but **not yet compiled or run**. It was authored in a sandbox that could not reach Maven Central,
> so `mvn verify` has never been executed. Run it once on your machine (steps below) and fix anything it reports.

## What it does

- **Processes payments** for an order through a payment gateway (a simulated one by default).
- **Exposes status APIs** to read a payment by id, by order, or as a filtered list.
- **Takes part in the order saga**: consumes `PROCESS_PAYMENT` / `REFUND_PAYMENT` commands from Kafka and publishes
  `PAYMENT_COMPLETED` / `PAYMENT_FAILED` / `PAYMENT_REFUNDED` events.

## CQRS design

| | Command side (write) | Query side (read) |
|---|---|---|
| Model | `command/domain/Payment` (aggregate, table `payments`) | `query/model/PaymentView` (table `payment_view`) |
| Entry points | `PaymentCommandController`, `PaymentSagaListener` | `PaymentQueryController` |
| Logic | `PaymentCommandHandler` (rules, idempotency, gateway call) | `PaymentQueryService` (reads only) |
| DTOs | `ProcessPaymentRequest`, `RefundPaymentRequest`, `PaymentCommandResponse` | `PaymentResponse`, `PaymentStatusResponse`, `PageResponse` |

How a change flows:

1. The command handler changes the `Payment` aggregate and, **in the same transaction**, writes a `PaymentEvent` to the
   `payment_outbox` table (transactional outbox).
2. After commit, `PaymentProjector` updates `PaymentView` from that event. It ignores stale or duplicate events using a
   per-payment `sequence`. The query side never reads the write model, and the write side never reads the view.
3. If Kafka is enabled, `OutboxRelay` publishes outbox rows to `payment.events` (at-least-once, in order, keyed by `orderId`).

The projector runs right after commit, so a `GET` straight after a `POST` normally sees the new state. This is eventually
consistent by design: if the projection ever fails, the write is still committed.

## REST API (port 8084)

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/payments` | Process a payment. `201` new (status `COMPLETED` or `FAILED`), `200` if the order already has a payment |
| POST | `/api/payments/{paymentId}/refund` | Refund a `COMPLETED` payment. `409` if not refundable, `404` if unknown, idempotent |
| GET | `/api/payments/{paymentId}` | Full payment |
| GET | `/api/payments/{paymentId}/status` | Status only |
| GET | `/api/payments/by-order/{orderId}` | Payment for an order |
| GET | `/api/payments/by-order/{orderId}/status` | Status for an order |
| GET | `/api/payments?status=&customerId=&page=&size=` | Paged list, newest first |

Swagger UI: http://localhost:8084/swagger-ui.html  ·  H2 console: http://localhost:8084/h2-console (JDBC URL `jdbc:h2:mem:paymentdb`)

```bash
curl -X POST localhost:8084/api/payments -H 'Content-Type: application/json' -d '{
  "orderId": "ORD-1001", "customerId": "CUST-1", "amount": 1250.50, "currency": "INR",
  "paymentMethod": "CARD"
}'
curl localhost:8084/api/payments/by-order/ORD-1001/status
curl -X POST localhost:8084/api/payments/<paymentId>/refund -H 'Content-Type: application/json' -d '{"reason":"Order cancelled"}'
```

Simulated gateway: a `paymentToken` of `tok_decline` or `tok_insufficient_funds` is declined, and so is any amount above
100000 (`payment.gateway.max-amount`). Everything else is approved. A decline is a normal outcome: the payment is stored
with status `FAILED` and a `reason`.

Validation errors return `400` with `errors` per field; all errors use RFC 7807 problem JSON.

## Kafka contracts (for the Order / Saga teammates)

**Command topic `payment.commands`** (key = `orderId`, value = JSON):

```json
{"type":"PROCESS_PAYMENT","sagaId":"saga-1","orderId":"ORD-1001","customerId":"CUST-1",
 "amount":1250.50,"currency":"INR","paymentMethod":"CARD","paymentToken":"tok_x"}

{"type":"REFUND_PAYMENT","sagaId":"saga-1","orderId":"ORD-1001","reason":"Shipment failed"}
```

`REFUND_PAYMENT` is the saga's compensating action. Both commands are idempotent per `orderId`.

**Event topic `payment.events`** (key = `orderId`, value = JSON):

```json
{"eventId":"…","eventType":"PAYMENT_COMPLETED","paymentId":"…","orderId":"ORD-1001","customerId":"CUST-1",
 "amount":1250.50,"currency":"INR","paymentMethod":"CARD","status":"COMPLETED","reason":null,
 "gatewayReference":"SIM-AB12CD34","sagaId":"saga-1","sequence":1,"occurredAt":"2026-12-22T06:00:00Z"}
```

`eventType` is one of `PAYMENT_COMPLETED`, `PAYMENT_FAILED`, `PAYMENT_REFUNDED`. Delivery is at-least-once, so consumers
should de-duplicate on `eventId`. The saga orchestrator should treat `PAYMENT_FAILED` as "stop and compensate earlier steps".

Malformed commands, unknown orders and wrong-state refunds are logged and skipped so they cannot block the partition.
Infrastructure errors are rethrown so Kafka retries them.

## Run it

Requires JDK 17+ and Maven.

```bash
cd payment-service
mvn verify                    # builds and runs the tests (no Kafka needed)
mvn spring-boot:run           # standalone: REST + H2, Kafka off

docker compose up -d          # optional: local Kafka
PAYMENT_KAFKA_ENABLED=true mvn spring-boot:run
```

Kafka is off by default (`payment.kafka.enabled=false`), so the REST APIs work without a broker. The Kafka wiring
(`PaymentSagaListener`, `OutboxRelay`) is covered by tests that bypass a real broker, so try it against the compose Kafka
before relying on it.

## Tests

- `PaymentApiIntegrationTest`: REST flow end to end (process, decline, idempotency, refund, validation, filters, 404/409).
- `PaymentSagaAndProjectionTest`: saga command handling, redelivery, compensation, bad messages, projector ordering.
- `OutboxRelayTest`: publishing, marking as sent, stopping on a broker failure.

## Known limits and next steps

- H2 in-memory data is lost on restart. Switch `spring.datasource.*` to Postgres/MySQL for real use.
- The gateway call happens inside the database transaction. Fine for the simulated gateway; with a real provider, move the charge out
  of the transaction and add a `PENDING` stage.
- Two concurrent requests for the same new `orderId` are protected by a unique constraint and the loser gets `409`; a retry then returns `200`.
- No authentication yet.
