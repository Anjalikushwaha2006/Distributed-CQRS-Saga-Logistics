package com.logistics.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logistics.payment.command.domain.PaymentRepository;
import com.logistics.payment.event.OutboxRepository;

@SpringBootTest
@AutoConfigureMockMvc
class PaymentApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired PaymentRepository writeRepo;
    @Autowired OutboxRepository outbox;

    private static String newOrderId() {
        return "ORD-" + UUID.randomUUID();
    }

    private String body(String orderId, String amount, String token) {
        return """
                {"orderId":"%s","customerId":"CUST-1","amount":%s,"currency":"INR",
                 "paymentMethod":"CARD","paymentToken":%s,"sagaId":"saga-1"}
                """.formatted(orderId, amount, token == null ? "null" : "\"" + token + "\"");
    }

    private String process(String orderId, String amount, String token, int expectedStatus) throws Exception {
        MvcResult r = mvc.perform(post("/api/payments").contentType(MediaType.APPLICATION_JSON)
                        .content(body(orderId, amount, token)))
                .andExpect(status().is(expectedStatus))
                .andReturn();
        return json.readTree(r.getResponse().getContentAsString()).get("paymentId").asText();
    }

    @Test
    void processPayment_completes_andIsVisibleThroughQueryApi() throws Exception {
        String orderId = newOrderId();

        MvcResult created = mvc.perform(post("/api/payments").contentType(MediaType.APPLICATION_JSON)
                        .content(body(orderId, "1250.50", null)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("/api/payments/")))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.orderId").value(orderId))
                .andReturn();
        String paymentId = json.readTree(created.getResponse().getContentAsString()).get("paymentId").asText();

        mvc.perform(get("/api/payments/{id}", paymentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.amount").value(1250.50))
                .andExpect(jsonPath("$.currency").value("INR"))
                .andExpect(jsonPath("$.paymentMethod").value("CARD"))
                .andExpect(jsonPath("$.gatewayReference").isNotEmpty());

        mvc.perform(get("/api/payments/{id}/status", paymentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mvc.perform(get("/api/payments/by-order/{orderId}", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentId").value(paymentId));

        mvc.perform(get("/api/payments/by-order/{orderId}/status", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void declinedPayment_isRecordedAsFailedWithReason() throws Exception {
        String orderId = newOrderId();
        String paymentId = process(orderId, "99.00", "tok_decline", 201);

        mvc.perform(get("/api/payments/{id}", paymentId))
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.reason").value("Card declined"))
                .andExpect(jsonPath("$.gatewayReference").doesNotExist());
    }

    @Test
    void amountOverGatewayLimit_isDeclined() throws Exception {
        String paymentId = process(newOrderId(), "100000.01", null, 201);

        mvc.perform(get("/api/payments/{id}/status", paymentId))
                .andExpect(jsonPath("$.status").value("FAILED"));
    }

    @Test
    void processPayment_isIdempotentPerOrder() throws Exception {
        String orderId = newOrderId();
        String first = process(orderId, "500.00", null, 201);
        String second = process(orderId, "500.00", null, 200);

        assertThat(second).isEqualTo(first);
        assertThat(writeRepo.findByOrderId(orderId)).isPresent();
        // exactly one event was recorded for this order
        assertThat(outbox.findAll().stream().filter(e -> e.getMessageKey().equals(orderId))).hasSize(1);
    }

    @Test
    void refund_movesCompletedPaymentToRefunded_andIsIdempotent() throws Exception {
        String orderId = newOrderId();
        String paymentId = process(orderId, "300.00", null, 201);

        mvc.perform(post("/api/payments/{id}/refund", paymentId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Order cancelled\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUNDED"));

        mvc.perform(get("/api/payments/{id}", paymentId))
                .andExpect(jsonPath("$.status").value("REFUNDED"))
                .andExpect(jsonPath("$.reason").value("Order cancelled"));

        // second refund: still 200, no extra event
        mvc.perform(post("/api/payments/{id}/refund", paymentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUNDED"));
        assertThat(outbox.findAll().stream().filter(e -> e.getMessageKey().equals(orderId))).hasSize(2);
    }

    @Test
    void refund_ofFailedPayment_isConflict() throws Exception {
        String paymentId = process(newOrderId(), "10.00", "tok_decline", 201);

        mvc.perform(post("/api/payments/{id}/refund", paymentId))
                .andExpect(status().isConflict());
    }

    @Test
    void refund_ofUnknownPayment_isNotFound() throws Exception {
        mvc.perform(post("/api/payments/{id}/refund", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownPayment_isNotFound() throws Exception {
        mvc.perform(get("/api/payments/{id}", UUID.randomUUID())).andExpect(status().isNotFound());
        mvc.perform(get("/api/payments/by-order/{o}", "nope")).andExpect(status().isNotFound());
    }

    @Test
    void invalidRequest_returns400WithFieldErrors() throws Exception {
        mvc.perform(post("/api/payments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":\"\",\"amount\":-5,\"currency\":\"rupees\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.orderId").exists())
                .andExpect(jsonPath("$.errors.customerId").exists())
                .andExpect(jsonPath("$.errors.amount").exists())
                .andExpect(jsonPath("$.errors.currency").exists())
                .andExpect(jsonPath("$.errors.paymentMethod").exists());
    }

    @Test
    void list_filtersByStatusAndCustomer() throws Exception {
        String customer = "CUST-" + UUID.randomUUID();
        for (String token : new String[]{null, "tok_decline"}) {
            mvc.perform(post("/api/payments").contentType(MediaType.APPLICATION_JSON)
                            .content(body(newOrderId(), "20.00", token).replace("CUST-1", customer)))
                    .andExpect(status().isCreated());
        }

        mvc.perform(get("/api/payments").param("customerId", customer))
                .andExpect(jsonPath("$.totalElements").value(2));
        mvc.perform(get("/api/payments").param("customerId", customer).param("status", "FAILED"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].status").value("FAILED"));
        mvc.perform(get("/api/payments").param("status", "NOT_A_STATUS"))
                .andExpect(status().isBadRequest());
    }
}
