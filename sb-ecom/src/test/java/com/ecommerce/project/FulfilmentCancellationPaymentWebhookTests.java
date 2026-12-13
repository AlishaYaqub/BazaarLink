package com.ecommerce.project;

import com.ecommerce.project.model.PaymentStatus;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class FulfilmentCancellationPaymentWebhookTests extends BaseV1IntegrationTest {

    private String webhookBody(String eventId, String type, String orderId, String amount, String currency) throws Exception {
        return mapper.writeValueAsString(Map.of(
                "eventId", eventId,
                "type", type,
                "orderId", orderId,
                "amount", amount,
                "currency", currency
        ));
    }

    @Test
    void tc34_to_tc40_fulfilmentTransitionsAndDerivedOrderStatus() throws Exception {
        String sellera = signIn("sellera", "SellerA@2026");
        String sellerb = signIn("sellerb", "SellerB@2026");
        String admin1 = signIn("admin1", "Admin@2026");

        // TC-34: SELLER-A moves ITM-1001 PENDING -> PROCESSING; order stays PLACED
        HttpResult tc34 = request("PATCH", "/api/v1/orders/ORD-1001/items/ITM-1001", sellera, null,
                "{\"fulfilmentStatus\":\"PROCESSING\"}");
        assertEquals(200, tc34.status());
        V1ContractValidator.validateSellerOrder(tc34.json().get("data"));
        assertEquals("PROCESSING", tc34.json().get("data").get("items").get(0).get("fulfilmentStatus").asText());
        assertEquals("PLACED", tc34.json().get("data").get("status").asText());
        recordTc("TC-34", "PASS", "ITM-1001 transitioned PENDING -> PROCESSING; ORD-1001 stays PLACED");

        // TC-35: Skipped step (ITM-1002 is PENDING, SELLER-B requests SHIPPED -> 409 INVALID_STATUS_TRANSITION)
        assertV1Error(request("PATCH", "/api/v1/orders/ORD-1001/items/ITM-1002", sellerb, null,
                "{\"fulfilmentStatus\":\"SHIPPED\"}"), 409, "INVALID_STATUS_TRANSITION");
        recordTc("TC-35", "PASS", "409 INVALID_STATUS_TRANSITION on PENDING -> SHIPPED skip");

        // TC-36: Backward step (ITM-1005 in ORD-1004 is SHIPPED, SELLER-A requests PROCESSING -> 409)
        assertV1Error(request("PATCH", "/api/v1/orders/ORD-1004/items/ITM-1005", sellera, null,
                "{\"fulfilmentStatus\":\"PROCESSING\"}"), 409, "INVALID_STATUS_TRANSITION");
        recordTc("TC-36", "PASS", "409 INVALID_STATUS_TRANSITION on SHIPPED -> PROCESSING reversal");

        // TC-37: Invalid enum strings CANCELLED / DONE / "" -> 400 INVALID_FULFILMENT_STATUS
        for (String bad : List.of("CANCELLED", "DONE", "")) {
            assertV1Error(request("PATCH", "/api/v1/orders/ORD-1001/items/ITM-1001", sellera, null,
                    "{\"fulfilmentStatus\":\"" + bad + "\"}"), 400, "INVALID_FULFILMENT_STATUS");
        }
        recordTc("TC-37", "PASS", "400 INVALID_FULFILMENT_STATUS for CANCELLED/DONE/empty");

        // TC-38: ADMIN-1 tries PROCESSING on ORD-1003 (PENDING_PAYMENT) -> 409 INVALID_STATUS_TRANSITION
        assertV1Error(request("PATCH", "/api/v1/orders/ORD-1003/items/ITM-1004", admin1, null,
                "{\"fulfilmentStatus\":\"PROCESSING\"}"), 409, "INVALID_STATUS_TRANSITION");
        recordTc("TC-38", "PASS", "409 INVALID_STATUS_TRANSITION for PENDING_PAYMENT order");

        // TC-39: Client attempts to set order status directly -> 400 INVALID_REQUEST_BODY
        assertV1Error(request("PATCH", "/api/v1/orders/ORD-1001/items/ITM-1001", sellera, null,
                "{\"fulfilmentStatus\":\"SHIPPED\",\"status\":\"COMPLETED\"}"), 400, "INVALID_REQUEST_BODY");
        recordTc("TC-39", "PASS", "400 INVALID_REQUEST_BODY when client attempts setting order status");

        // TC-40: Advance ITM-1001 (PROCESSING -> SHIPPED) and ITM-1002 (PENDING -> PROCESSING -> SHIPPED),
        // then DELIVERED sequentially -> PLACED after 1st, COMPLETED after 2nd
        assertEquals(200, request("PATCH", "/api/v1/orders/ORD-1001/items/ITM-1001", sellera, null,
                "{\"fulfilmentStatus\":\"SHIPPED\"}").status());
        assertEquals(200, request("PATCH", "/api/v1/orders/ORD-1001/items/ITM-1002", sellerb, null,
                "{\"fulfilmentStatus\":\"PROCESSING\"}").status());
        assertEquals(200, request("PATCH", "/api/v1/orders/ORD-1001/items/ITM-1002", sellerb, null,
                "{\"fulfilmentStatus\":\"SHIPPED\"}").status());

        HttpResult del1 = request("PATCH", "/api/v1/orders/ORD-1001/items/ITM-1001", sellera, null,
                "{\"fulfilmentStatus\":\"DELIVERED\"}");
        assertEquals(200, del1.status());
        assertEquals("PLACED", del1.json().get("data").get("status").asText());

        HttpResult del2 = request("PATCH", "/api/v1/orders/ORD-1001/items/ITM-1002", sellerb, null,
                "{\"fulfilmentStatus\":\"DELIVERED\"}");
        assertEquals(200, del2.status());
        assertEquals("COMPLETED", del2.json().get("data").get("status").asText());
        recordTc("TC-40", "PASS", "ORD-1001 stayed PLACED after first item DELIVERED, derived COMPLETED after all delivered");
    }

    @Test
    void tc41_to_tc45_cancellationRestorationAndClockExpiry() throws Exception {
        String cust1 = signIn("cust1", "Cust1@2026");
        String cust2 = signIn("cust2", "Cust2@2026");

        // TC-41: CUST-1 cancels ORD-1003 (PENDING_PAYMENT, PRD-A1 x1)
        int stockA1Before = productByPublicId("PRD-A1").getQuantity();
        HttpResult tc41 = request("POST", "/api/v1/orders/ORD-1003/cancellation", cust1, null, null);
        assertEquals(200, tc41.status());
        V1ContractValidator.validateOrder(tc41.json().get("data"), false);
        assertEquals("CANCELLED", tc41.json().get("data").get("status").asText());
        assertEquals("FAILED", tc41.json().get("data").get("payment").get("status").asText());
        assertEquals("CANCELLED", tc41.json().get("data").get("items").get(0).get("fulfilmentStatus").asText());
        assertEquals(stockA1Before + 1, productByPublicId("PRD-A1").getQuantity());
        recordTc("TC-41", "PASS", "ORD-1003 CANCELLED, payment FAILED, PRD-A1 stock restored +1");

        // TC-42: CUST-1 cancels paid ORD-1001 while items PENDING -> stock restored for both, REFUND_PENDING
        seedService.resetToAssignmentBaseline(false);
        int prdA1 = productByPublicId("PRD-A1").getQuantity();
        int prdB1 = productByPublicId("PRD-B1").getQuantity();
        HttpResult tc42 = request("POST", "/api/v1/orders/ORD-1001/cancellation", cust1, null, "{\"reason\":\"Changed mind\"}");
        assertEquals(200, tc42.status());
        V1ContractValidator.validateOrder(tc42.json().get("data"), false);
        assertEquals("CANCELLED", tc42.json().get("data").get("status").asText());
        assertEquals("REFUND_PENDING", tc42.json().get("data").get("payment").get("status").asText());
        assertEquals(prdA1 + 1, productByPublicId("PRD-A1").getQuantity());
        assertEquals(prdB1 + 2, productByPublicId("PRD-B1").getQuantity());
        recordTc("TC-42", "PASS", "Paid ORD-1001 CANCELLED, payment REFUND_PENDING, PRD-A1 (+1) & PRD-B1 (+2) restored");

        // TC-43: Cancelling SHIPPED (ORD-1004), COMPLETED (ORD-1005), and already CANCELLED (ORD-1001) -> 409 ORDER_NOT_CANCELLABLE
        assertV1Error(request("POST", "/api/v1/orders/ORD-1004/cancellation", cust1, null, null), 409, "ORDER_NOT_CANCELLABLE");
        assertV1Error(request("POST", "/api/v1/orders/ORD-1005/cancellation", cust1, null, null), 409, "ORDER_NOT_CANCELLABLE");
        assertV1Error(request("POST", "/api/v1/orders/ORD-1001/cancellation", cust1, null, null), 409, "ORDER_NOT_CANCELLABLE");
        recordTc("TC-43", "PASS", "409 ORDER_NOT_CANCELLABLE on shipped/completed/already-cancelled");

        // TC-44: CUST-2 cancels CUST-1's ORD-1001 (reset first) -> 404 ORDER_NOT_FOUND
        seedService.resetToAssignmentBaseline(false);
        assertV1Error(request("POST", "/api/v1/orders/ORD-1001/cancellation", cust2, null, null), 404, "ORDER_NOT_FOUND");
        assertEquals("PLACED", orderRepository.findWithDetailsByPublicId("ORD-1001").orElseThrow().getStatus().name());
        recordTc("TC-44", "PASS", "404 ORDER_NOT_FOUND when CUST-2 attempts cancelling ORD-1001");

        // TC-45: Controllable clock 30-min expiry boundary (T+29:59 -> 201, T+30:01 -> 409 ORDER_NOT_PAYABLE & stock restored)
        seedService.resetToAssignmentBaseline(false);
        Instant t0 = Instant.parse("2026-11-01T10:00:00Z");
        appClock.setFixed(t0);

        addProductToCart(cust1, "PRD-A1", 1);
        HttpResult cardA = request("POST", "/api/v1/orders", cust1, Map.of("Idempotency-Key", "tc45-a"),
                "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"CARD\"}");
        assertEquals(201, cardA.status());
        String orderA = cardA.json().get("data").get("orderId").asText();

        addProductToCart(cust1, "PRD-A1", 1);
        HttpResult cardB = request("POST", "/api/v1/orders", cust1, Map.of("Idempotency-Key", "tc45-b"),
                "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"CARD\"}");
        assertEquals(201, cardB.status());
        String orderB = cardB.json().get("data").get("orderId").asText();
        assertEquals(8, productByPublicId("PRD-A1").getQuantity());

        // T + 29m 59s: orderA is still inside 30-minute window
        appClock.setFixed(t0.plus(29, ChronoUnit.MINUTES).plusSeconds(59));
        HttpResult beforeExpiry = request("POST", "/api/v1/orders/" + orderA + "/payment", cust1, null, null);
        assertEquals(201, beforeExpiry.status());
        V1ContractValidator.validatePayment(beforeExpiry.json().get("data"), true);

        // T + 30m 01s: both unpaid orders expire -> orderB rejects with 409 ORDER_NOT_PAYABLE & stock restored (+2)
        appClock.setFixed(t0.plus(30, ChronoUnit.MINUTES).plusSeconds(1));
        HttpResult afterExpiry = request("POST", "/api/v1/orders/" + orderB + "/payment", cust1, null, null);
        assertV1Error(afterExpiry, 409, "ORDER_NOT_PAYABLE");
        assertEquals("CANCELLED", orderRepository.findWithDetailsByPublicId(orderB).orElseThrow().getStatus().name());
        assertEquals(10, productByPublicId("PRD-A1").getQuantity());
        recordTc("TC-45", "PASS", "Clock boundary T+29:59 -> 201; T+30:01 -> auto-CANCELLED, stock restored, 409 ORDER_NOT_PAYABLE");
    }

    @Test
    void tc46_to_tc55_paymentInitiationWebhooksAndPaymentRbac() throws Exception {
        String cust1 = signIn("cust1", "Cust1@2026");
        String cust2 = signIn("cust2", "Cust2@2026");
        String sellera = signIn("sellera", "SellerA@2026");

        // TC-46: E-06 with no body on ORD-1003
        HttpResult tc46 = request("POST", "/api/v1/orders/ORD-1003/payment", cust1, null, null);
        assertEquals(201, tc46.status());
        V1ContractValidator.validatePayment(tc46.json().get("data"), true);
        assertEquals("2500.00", tc46.json().get("data").get("amount").asText());
        assertEquals("PENDING", tc46.json().get("data").get("status").asText());
        recordTc("TC-46", "PASS", "201 E-06 returns clientSecret & server-stored 2500.00 PKR amount");

        // TC-47: Client sends amount 1.00 -> 400 INVALID_REQUEST_BODY
        assertV1Error(request("POST", "/api/v1/orders/ORD-1003/payment", cust1, null, "{\"amount\":\"1.00\"}"),
                400, "INVALID_REQUEST_BODY");
        recordTc("TC-47", "PASS", "400 INVALID_REQUEST_BODY when E-06 receives client body/amount");

        // TC-48: COD order -> 409 PAYMENT_NOT_APPLICABLE; already paid -> 409 PAYMENT_ALREADY_COMPLETED
        assertV1Error(request("POST", "/api/v1/orders/ORD-1002/payment", cust2, null, null),
                409, "PAYMENT_NOT_APPLICABLE");
        assertV1Error(request("POST", "/api/v1/orders/ORD-1001/payment", cust1, null, null),
                409, "PAYMENT_ALREADY_COMPLETED");
        recordTc("TC-48", "PASS", "409 PAYMENT_NOT_APPLICABLE (COD) and PAYMENT_ALREADY_COMPLETED (paid)");

        // TC-50: Missing sig, invalid sig, bearer token without sig -> 401 INVALID_SIGNATURE
        String validSuccessPayload = webhookBody("evt_tc50", "payment.succeeded", "ORD-1003", "2500.00", "PKR");
        assertV1Error(request("POST", "/api/v1/webhooks/payment-gateway", null, null, validSuccessPayload),
                401, "INVALID_SIGNATURE");
        assertV1Error(request("POST", "/api/v1/webhooks/payment-gateway", null,
                Map.of("X-Gateway-Signature", "deadbeef"), validSuccessPayload),
                401, "INVALID_SIGNATURE");
        assertV1Error(request("POST", "/api/v1/webhooks/payment-gateway", cust1, null, validSuccessPayload),
                401, "INVALID_SIGNATURE");
        assertEquals("PENDING_PAYMENT", orderRepository.findWithDetailsByPublicId("ORD-1003").orElseThrow().getStatus().name());
        recordTc("TC-50", "PASS", "401 INVALID_SIGNATURE for missing/bad/JWT-only webhook attempts");

        // TC-51: Signed webhook with amount mismatch ("1.00" vs "2500.00") -> 400 AMOUNT_MISMATCH + audit log written
        String mismatchPayload = webhookBody("evt_tc51_mismatch", "payment.succeeded", "ORD-1003", "1.00", "PKR");
        String mismatchSig = gatewaySignatureUtil.computeSignature(mismatchPayload);
        long auditsBefore = auditLogRepository.count();
        assertV1Error(request("POST", "/api/v1/webhooks/payment-gateway", null,
                Map.of("X-Gateway-Signature", mismatchSig), mismatchPayload), 400, "AMOUNT_MISMATCH");
        assertEquals("PENDING_PAYMENT", orderRepository.findWithDetailsByPublicId("ORD-1003").orElseThrow().getStatus().name());
        assertTrue(auditLogRepository.count() > auditsBefore);
        recordTc("TC-51", "PASS", "400 AMOUNT_MISMATCH; order stayed PENDING_PAYMENT; audit review record persisted");

        // TC-49: Valid signed payment.succeeded for ORD-1003 -> 200 RECORDED; payment SUCCEEDED; order PLACED; seller now sees ORD-1003
        String okPayload = webhookBody("evt_tc49_ok", "payment.succeeded", "ORD-1003", "2500.00", "PKR");
        String okSig = gatewaySignatureUtil.computeSignature(okPayload);
        HttpResult tc49 = request("POST", "/api/v1/webhooks/payment-gateway", null,
                Map.of("X-Gateway-Signature", okSig), okPayload);
        assertEquals(200, tc49.status());
        V1ContractValidator.validateEventAck(tc49.json().get("data"));
        assertEquals("RECORDED", tc49.json().get("data").get("result").asText());
        assertEquals("PLACED", orderRepository.findWithDetailsByPublicId("ORD-1003").orElseThrow().getStatus().name());
        assertEquals(PaymentStatus.SUCCEEDED, orderRepository.findWithDetailsByPublicId("ORD-1003").orElseThrow().getPayment().getStatus());
        assertEquals(200, request("GET", "/api/v1/orders/ORD-1003", sellera, null, null).status());
        recordTc("TC-49", "PASS", "Webhook SUCCEEDED transitioned ORD-1003 -> PLACED; now visible to SELLER-A");

        // TC-52: Deliver same eventId 3 times (including once already recorded) -> 200 DUPLICATE with no duplicate state change
        long auditsNow = auditLogRepository.count();
        HttpResult dup2 = request("POST", "/api/v1/webhooks/payment-gateway", null,
                Map.of("X-Gateway-Signature", okSig), okPayload);
        HttpResult dup3 = request("POST", "/api/v1/webhooks/payment-gateway", null,
                Map.of("X-Gateway-Signature", okSig), okPayload);
        assertEquals(200, dup2.status());
        assertEquals(200, dup3.status());
        assertEquals("DUPLICATE", dup2.json().get("data").get("result").asText());
        assertEquals("DUPLICATE", dup3.json().get("data").get("result").asText());
        assertEquals(auditsNow, auditLogRepository.count());
        recordTc("TC-52", "PASS", "3x webhook delivery returned DUPLICATE with single state change & single audit record");

        // TC-53: Late payment.succeeded after expiry cancellation -> REFUND_PENDING; payment.failed after SUCCEEDED -> IGNORED
        seedService.resetToAssignmentBaseline(false);
        assertEquals(200, request("POST", "/api/v1/orders/ORD-1003/cancellation", cust1, null, null).status());
        String lateOkPayload = webhookBody("evt_tc53_late", "payment.succeeded", "ORD-1003", "2500.00", "PKR");
        HttpResult lateRes = request("POST", "/api/v1/webhooks/payment-gateway", null,
                Map.of("X-Gateway-Signature", gatewaySignatureUtil.computeSignature(lateOkPayload)), lateOkPayload);
        assertEquals(200, lateRes.status());
        assertEquals("RECORDED", lateRes.json().get("data").get("result").asText());
        assertEquals("CANCELLED", orderRepository.findWithDetailsByPublicId("ORD-1003").orElseThrow().getStatus().name());
        assertEquals(PaymentStatus.REFUND_PENDING, orderRepository.findWithDetailsByPublicId("ORD-1003").orElseThrow().getPayment().getStatus());

        String lateFailOnPaid = webhookBody("evt_tc53_fail_paid", "payment.failed", "ORD-1001", "4100.00", "PKR");
        HttpResult failIgnored = request("POST", "/api/v1/webhooks/payment-gateway", null,
                Map.of("X-Gateway-Signature", gatewaySignatureUtil.computeSignature(lateFailOnPaid)), lateFailOnPaid);
        assertEquals(200, failIgnored.status());
        assertEquals("IGNORED", failIgnored.json().get("data").get("result").asText());
        assertEquals(PaymentStatus.SUCCEEDED, orderRepository.findWithDetailsByPublicId("ORD-1001").orElseThrow().getPayment().getStatus());
        recordTc("TC-53", "PASS", "Late success -> REFUND_PENDING (stays CANCELLED); late fail on paid -> IGNORED (stays SUCCEEDED)");

        // TC-54: payment.failed keeps order PENDING_PAYMENT, then retry E-06 returns 201 and resets payment to PENDING
        seedService.resetToAssignmentBaseline(false);
        String failPayload = webhookBody("evt_tc54_fail", "payment.failed", "ORD-1003", "2500.00", "PKR");
        HttpResult failRes = request("POST", "/api/v1/webhooks/payment-gateway", null,
                Map.of("X-Gateway-Signature", gatewaySignatureUtil.computeSignature(failPayload)), failPayload);
        assertEquals(200, failRes.status());
        assertEquals("PENDING_PAYMENT", orderRepository.findWithDetailsByPublicId("ORD-1003").orElseThrow().getStatus().name());
        assertEquals(PaymentStatus.FAILED, orderRepository.findWithDetailsByPublicId("ORD-1003").orElseThrow().getPayment().getStatus());

        HttpResult retryPay = request("POST", "/api/v1/orders/ORD-1003/payment", cust1, null, null);
        assertEquals(201, retryPay.status());
        V1ContractValidator.validatePayment(retryPay.json().get("data"), true);
        assertEquals("PENDING", retryPay.json().get("data").get("status").asText());
        recordTc("TC-54", "PASS", "Failed card payment stays PENDING_PAYMENT; retry E-06 returns 201 and resets PENDING");

        // TC-55: E-07 payment status visibility (CUST-1 200, CUST-2 404, SELLER-A 403)
        HttpResult pCust1 = request("GET", "/api/v1/orders/ORD-1001/payment", cust1, null, null);
        assertEquals(200, pCust1.status());
        V1ContractValidator.validatePayment(pCust1.json().get("data"), false);
        assertEquals("SUCCEEDED", pCust1.json().get("data").get("status").asText());
        assertV1Error(request("GET", "/api/v1/orders/ORD-1001/payment", cust2, null, null), 404, "ORDER_NOT_FOUND");
        assertV1Error(request("GET", "/api/v1/orders/ORD-1001/payment", sellera, null, null), 403, "FORBIDDEN");
        recordTc("TC-55", "PASS", "E-07: CUST-1 200 SUCCEEDED; CUST-2 404; SELLER-A 403");
    }
}
