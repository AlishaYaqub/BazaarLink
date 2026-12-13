package com.ecommerce.project;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ContractAndFailureHandlingTests extends BaseV1IntegrationTest {

    @Test
    void tc56_tc57_openApiContractValidationAndErrorEnvelopeAudit() throws Exception {
        String cust1 = signIn("cust1", "Cust1@2026");
        String sellera = signIn("sellera", "SellerA@2026");
        String admin1 = signIn("admin1", "Admin@2026");

        // Exercise every success endpoint shape (E-01..E-08) and validate strictly
        addProductToCart(cust1, "PRD-A1", 1);
        HttpResult e01 = request("POST", "/api/v1/orders", cust1,
                Map.of("Idempotency-Key", "tc56-e01"), "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"CARD\"}");
        assertEquals(201, e01.status());
        String newOrdId = e01.json().get("data").get("orderId").asText();
        V1ContractValidator.validateOrder(e01.json().get("data"), false);

        HttpResult e02Cust = request("GET", "/api/v1/orders", cust1, null, null);
        V1ContractValidator.validateOrderList(e02Cust.json(), "USER");

        HttpResult e02Seller = request("GET", "/api/v1/orders", sellera, null, null);
        V1ContractValidator.validateOrderList(e02Seller.json(), "SELLER");

        HttpResult e02Admin = request("GET", "/api/v1/orders", admin1, null, null);
        V1ContractValidator.validateOrderList(e02Admin.json(), "ADMIN");

        HttpResult e03Seller = request("GET", "/api/v1/orders/ORD-1001", sellera, null, null);
        V1ContractValidator.validateSellerOrder(e03Seller.json().get("data"));

        HttpResult e06 = request("POST", "/api/v1/orders/" + newOrdId + "/payment", cust1, null, null);
        assertEquals(201, e06.status());
        V1ContractValidator.validatePayment(e06.json().get("data"), true);

        String evt = mapper.writeValueAsString(Map.of(
                "eventId", "evt_tc56",
                "type", "payment.succeeded",
                "orderId", newOrdId,
                "amount", "2500.00",
                "currency", "PKR"
        ));
        HttpResult e08 = request("POST", "/api/v1/webhooks/payment-gateway", null,
                Map.of("X-Gateway-Signature", gatewaySignatureUtil.computeSignature(evt)), evt);
        V1ContractValidator.validateEventAck(e08.json().get("data"));

        HttpResult e07 = request("GET", "/api/v1/orders/" + newOrdId + "/payment", cust1, null, null);
        V1ContractValidator.validatePayment(e07.json().get("data"), false);

        HttpResult e05 = request("PATCH", "/api/v1/orders/ORD-1001/items/ITM-1001", sellera, null,
                "{\"fulfilmentStatus\":\"PROCESSING\"}");
        V1ContractValidator.validateSellerOrder(e05.json().get("data"));

        HttpResult e04 = request("POST", "/api/v1/orders/" + newOrdId + "/cancellation", cust1, null, null);
        V1ContractValidator.validateOrder(e04.json().get("data"), false);

        assertFalse(ALL_SUCCESS_RESPONSES.isEmpty());
        for (JsonNode root : ALL_SUCCESS_RESPONSES) {
            assertTrue(root.has("data"), "All v1 success responses must wrap inside data envelope: " + root);
        }
        recordTc("TC-56", "PASS", "Validated all v1 success envelopes, PKR money regex, UTC timestamps, and strict schemas");

        // Exercise representative negative error envelopes & validate every recorded error across tests
        assertV1Error(request("GET", "/api/v1/orders/BAD", cust1, null, null), 400, "INVALID_ORDER_ID");
        assertV1Error(request("GET", "/api/v1/orders", null, null, null), 401, "UNAUTHENTICATED");
        assertV1Error(request("POST", "/api/v1/orders", sellera, Map.of("Idempotency-Key", "k"), "{}"), 403, "FORBIDDEN");
        assertV1Error(request("GET", "/api/v1/orders/ORD-9999", cust1, null, null), 404, "ORDER_NOT_FOUND");
        assertV1Error(request("POST", "/api/v1/orders/ORD-1005/cancellation", cust1, null, null), 409, "ORDER_NOT_CANCELLABLE");

        assertFalse(ALL_ERROR_RESPONSES.isEmpty());
        for (HttpResult errRes : ALL_ERROR_RESPONSES) {
            V1ContractValidator.validateErrorResponse(errRes.contentType(), errRes.body());
        }
        recordTc("TC-57", "PASS", "Validated all collected error envelopes against {error:{code,message,requestId}}");
    }

    @Test
    void tc59_paymentGatewayUnavailableReturns502AndAllowsRetry() throws Exception {
        String cust1 = signIn("cust1", "Cust1@2026");

        gatewayService.setSimulateUnavailable(true);
        HttpResult tc59 = request("POST", "/api/v1/orders/ORD-1003/payment", cust1, null, null);
        assertV1Error(tc59, 502, "PAYMENT_GATEWAY_ERROR");
        assertEquals("PENDING_PAYMENT", orderRepository.findWithDetailsByPublicId("ORD-1003").orElseThrow().getStatus().name());
        assertEquals("PENDING", orderRepository.findWithDetailsByPublicId("ORD-1003").orElseThrow().getPayment().getStatus().name());

        // Gateway recovers before expiry -> customer can retry successfully
        gatewayService.setSimulateUnavailable(false);
        HttpResult retry = request("POST", "/api/v1/orders/ORD-1003/payment", cust1, null, null);
        assertEquals(201, retry.status());
        V1ContractValidator.validatePayment(retry.json().get("data"), true);
        recordTc("TC-59", "PASS", "502 PAYMENT_GATEWAY_ERROR without state corruption; retry after recovery returns 201");
    }
}
