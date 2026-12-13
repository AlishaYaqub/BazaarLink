package com.ecommerce.project;

import com.ecommerce.project.model.Product;
import com.fasterxml.jackson.databind.JsonNode;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class OrderPlacementV1Tests extends BaseV1IntegrationTest {

    @Value("${spring.app.jwtSecret}")
    private String jwtSecret;

    @Test
    void tc01_to_tc14_orderPlacementContractsAndBoundaries() throws Exception {
        String cust1 = signIn("cust1", "Cust1@2026");
        String cust2 = signIn("cust2", "Cust2@2026");
        String sellera = signIn("sellera", "SellerA@2026");
        String admin1 = signIn("admin1", "Admin@2026");

        // TC-01: Valid COD multi-store order (PRD-A1 x1 + PRD-B1 x2 = 2500 + 1600 = 4100.00 PKR)
        addProductToCart(cust1, "PRD-A1", 1);
        addProductToCart(cust1, "PRD-B1", 2);
        HttpResult tc01 = request("POST", "/api/v1/orders", cust1,
                Map.of("Idempotency-Key", "tc01-cod-key"),
                "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"COD\"}");
        assertEquals(201, tc01.status());
        V1ContractValidator.validateOrder(tc01.json().get("data"), false);
        JsonNode ord1 = tc01.json().get("data");
        assertEquals("PLACED", ord1.get("status").asText());
        assertEquals("4100.00", ord1.get("totalAmount").asText());
        assertEquals(2, ord1.get("items").size());
        assertEquals(9, productByPublicId("PRD-A1").getQuantity());
        assertEquals(3, productByPublicId("PRD-B1").getQuantity());
        HttpResult cartAfter = request("GET", "/api/carts/users/cart", cust1, null, null);
        assertEquals(200, cartAfter.status());
        assertEquals(0, cartAfter.json().get("products").size());
        recordTc("TC-01", "PASS", "201 PLACED COD multi-store order 4100.00 PKR; cart emptied; stock reduced");

        // Reset baseline cleanly between tests
        seedService.resetToAssignmentBaseline(false);

        // TC-02: Valid CARD order
        addProductToCart(cust1, "PRD-A1", 1);
        HttpResult tc02 = request("POST", "/api/v1/orders", cust1,
                Map.of("Idempotency-Key", "tc02-card-key"),
                "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"CARD\"}");
        assertEquals(201, tc02.status());
        V1ContractValidator.validateOrder(tc02.json().get("data"), false);
        assertEquals("PENDING_PAYMENT", tc02.json().get("data").get("status").asText());
        assertEquals("PENDING", tc02.json().get("data").get("payment").get("status").asText());
        assertFalse(tc02.json().get("data").has("clientSecret"));
        assertEquals(9, productByPublicId("PRD-A1").getQuantity());
        recordTc("TC-02", "PASS", "201 PENDING_PAYMENT CARD order; stock reserved; no clientSecret in E-01");

        seedService.resetToAssignmentBaseline(false);

        // TC-03: Price tampering & customerId spoofing in E-01 body -> 400 INVALID_REQUEST_BODY
        addProductToCart(cust1, "PRD-A1", 1);
        long orderCountBefore = orderRepository.count();
        HttpResult tc03 = request("POST", "/api/v1/orders", cust1,
                Map.of("Idempotency-Key", "tc03-tamper"),
                "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"COD\",\"totalAmount\":\"1.00\",\"unitPrice\":\"1.00\",\"customerId\":\"CUST-2\"}");
        assertV1Error(tc03, 400, "INVALID_REQUEST_BODY");
        assertEquals(orderCountBefore, orderRepository.count());
        assertEquals(10, productByPublicId("PRD-A1").getQuantity());
        recordTc("TC-03", "PASS", "400 INVALID_REQUEST_BODY; no order created; stock unchanged");

        // TC-04: paymentStatus & gatewayPaymentId in E-01 body -> 400 INVALID_REQUEST_BODY
        HttpResult tc04 = request("POST", "/api/v1/orders", cust1,
                Map.of("Idempotency-Key", "tc04-spoof"),
                "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"CARD\",\"paymentStatus\":\"SUCCEEDED\",\"gatewayPaymentId\":\"fake_1\"}");
        assertV1Error(tc04, 400, "INVALID_REQUEST_BODY");
        assertEquals(orderCountBefore, orderRepository.count());
        recordTc("TC-04", "PASS", "400 INVALID_REQUEST_BODY on client paymentStatus/gatewayPaymentId");

        // TC-05: Empty cart (CUST-2 has empty cart) -> 409 EMPTY_CART
        HttpResult tc05 = request("POST", "/api/v1/orders", cust2,
                Map.of("Idempotency-Key", "tc05-empty"),
                "{\"addressId\":\"ADR-302\",\"paymentMethod\":\"COD\"}");
        assertV1Error(tc05, 409, "EMPTY_CART");
        assertEquals(orderCountBefore, orderRepository.count());
        recordTc("TC-05", "PASS", "409 EMPTY_CART for CUST-2");

        // TC-06: Foreign address ADR-302 and non-existent address ADR-999 -> identical 400 INVALID_ADDRESS message
        HttpResult tc06Foreign = request("POST", "/api/v1/orders", cust1,
                Map.of("Idempotency-Key", "tc06-a"),
                "{\"addressId\":\"ADR-302\",\"paymentMethod\":\"COD\"}");
        HttpResult tc06Missing = request("POST", "/api/v1/orders", cust1,
                Map.of("Idempotency-Key", "tc06-b"),
                "{\"addressId\":\"ADR-999\",\"paymentMethod\":\"COD\"}");
        assertV1Error(tc06Foreign, 400, "INVALID_ADDRESS");
        assertV1Error(tc06Missing, 400, "INVALID_ADDRESS");
        assertEquals(tc06Foreign.json().get("error").get("message").asText(),
                tc06Missing.json().get("error").get("message").asText());
        recordTc("TC-06", "PASS", "400 INVALID_ADDRESS with identical message for foreign and absent address");

        // TC-07: Invalid paymentMethod variants
        for (String body : List.of(
                "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"cash\"}",
                "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"card\"}",
                "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"\"}",
                "{\"addressId\":\"ADR-301\",\"paymentMethod\":null}"
        )) {
            HttpResult r = request("POST", "/api/v1/orders", cust1, Map.of("Idempotency-Key", "tc07-" + body.hashCode()), body);
            assertV1Error(r, 400, "INVALID_PAYMENT_METHOD");
        }
        recordTc("TC-07", "PASS", "400 INVALID_PAYMENT_METHOD for cash/card/empty/null");

        // TC-08: Missing Idempotency-Key header -> 400 MISSING_IDEMPOTENCY_KEY
        HttpResult tc08 = request("POST", "/api/v1/orders", cust1, null,
                "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"COD\"}");
        assertV1Error(tc08, 400, "MISSING_IDEMPOTENCY_KEY");
        recordTc("TC-08", "PASS", "400 MISSING_IDEMPOTENCY_KEY");

        // TC-09: Safe idempotency replay (201 then 200 with same orderId, stock reduced once)
        HttpResult tc09First = request("POST", "/api/v1/orders", cust1,
                Map.of("Idempotency-Key", "tc09-replay"),
                "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"COD\"}");
        assertEquals(201, tc09First.status());
        String firstOrderId = tc09First.json().get("data").get("orderId").asText();

        HttpResult tc09Second = request("POST", "/api/v1/orders", cust1,
                Map.of("Idempotency-Key", "tc09-replay"),
                "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"COD\"}");
        assertEquals(200, tc09Second.status());
        V1ContractValidator.validateOrder(tc09Second.json().get("data"), false);
        assertEquals(firstOrderId, tc09Second.json().get("data").get("orderId").asText());
        assertEquals(9, productByPublicId("PRD-A1").getQuantity());
        recordTc("TC-09", "PASS", "First 201, replay 200 with same orderId " + firstOrderId + "; stock reduced once");

        // TC-10: Idempotency key conflict (reused key with different paymentMethod/addressId) -> 409 IDEMPOTENCY_KEY_CONFLICT
        HttpResult tc10 = request("POST", "/api/v1/orders", cust1,
                Map.of("Idempotency-Key", "tc09-replay"),
                "{\"addressId\":\"ADR-302\",\"paymentMethod\":\"COD\"}");
        assertV1Error(tc10, 409, "IDEMPOTENCY_KEY_CONFLICT");
        recordTc("TC-10", "PASS", "409 IDEMPOTENCY_KEY_CONFLICT");

        // TC-11: Stock boundary exact (PRD-A2 stock=2, order x2 -> stock becomes 0)
        seedService.resetToAssignmentBaseline(false);
        addProductToCart(cust1, "PRD-A2", 2);
        HttpResult tc11 = request("POST", "/api/v1/orders", cust1,
                Map.of("Idempotency-Key", "tc11-exact"),
                "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"COD\"}");
        assertEquals(201, tc11.status());
        assertEquals(0, productByPublicId("PRD-A2").getQuantity());
        recordTc("TC-11", "PASS", "201 exact stock boundary PRD-A2 x2 -> stock 0");

        // TC-12: Atomic multi-item rejection (PRD-A1 x1 valid + PRD-A2 x3 when stock=2 -> 409 INSUFFICIENT_STOCK; PRD-A1 stock stays 10)
        seedService.resetToAssignmentBaseline(false);
        Product prdA2 = productByPublicId("PRD-A2");
        prdA2.setQuantity(3);
        productRepository.save(prdA2);
        addProductToCart(cust1, "PRD-A1", 1);
        addProductToCart(cust1, "PRD-A2", 3);
        prdA2.setQuantity(2); // stock drops after cart add
        productRepository.save(prdA2);
        long ordersBefore12 = orderRepository.count();

        HttpResult tc12 = request("POST", "/api/v1/orders", cust1,
                Map.of("Idempotency-Key", "tc12-atomic"),
                "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"COD\"}");
        assertV1Error(tc12, 409, "INSUFFICIENT_STOCK");
        assertEquals(ordersBefore12, orderRepository.count());
        assertEquals(10, productByPublicId("PRD-A1").getQuantity());
        recordTc("TC-12", "PASS", "409 INSUFFICIENT_STOCK with atomic rollback; PRD-A1 stock unchanged at 10");

        // TC-13: Concurrent race (PRD-A2 stock=1, CUST-1 and CUST-2 submit simultaneously)
        seedService.resetToAssignmentBaseline(false);
        Product raceProduct = productByPublicId("PRD-A2");
        raceProduct.setQuantity(1);
        productRepository.save(raceProduct);
        addProductToCart(cust1, "PRD-A2", 1);
        addProductToCart(cust2, "PRD-A2", 1);

        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch goLatch = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        Callable<HttpResult> call1 = () -> {
            readyLatch.countDown();
            goLatch.await();
            return request("POST", "/api/v1/orders", cust1,
                    Map.of("Idempotency-Key", "tc13-c1"),
                    "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"COD\"}");
        };
        Callable<HttpResult> call2 = () -> {
            readyLatch.countDown();
            goLatch.await();
            return request("POST", "/api/v1/orders", cust2,
                    Map.of("Idempotency-Key", "tc13-c2"),
                    "{\"addressId\":\"ADR-302\",\"paymentMethod\":\"COD\"}");
        };
        Future<HttpResult> f1 = pool.submit(call1);
        Future<HttpResult> f2 = pool.submit(call2);
        assertTrue(readyLatch.await(5, TimeUnit.SECONDS));
        goLatch.countDown();
        HttpResult r1 = f1.get(15, TimeUnit.SECONDS);
        HttpResult r2 = f2.get(15, TimeUnit.SECONDS);
        pool.shutdownNow();

        List<Integer> statuses = List.of(r1.status(), r2.status());
        assertTrue(statuses.contains(201) && statuses.contains(409), "Expected [201, 409], got " + statuses);
        HttpResult failedRace = r1.status() == 409 ? r1 : r2;
        assertV1Error(failedRace, 409, "INSUFFICIENT_STOCK");
        assertEquals(0, productByPublicId("PRD-A2").getQuantity());
        recordTc("TC-13", "PASS", "Concurrent race -> 1x 201 and 1x 409 INSUFFICIENT_STOCK; final stock 0");

        // TC-14: Auth & RBAC on E-01 (no token, expired/altered token, SELLER-A, ADMIN-1)
        HttpResult tc14NoAuth = request("POST", "/api/v1/orders", null,
                Map.of("Idempotency-Key", "tc14-no"),
                "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"COD\"}");
        assertV1Error(tc14NoAuth, 401, "UNAUTHENTICATED");

        String altered = cust1.substring(0, cust1.length() - 2) + (cust1.endsWith("aa") ? "bb" : "aa");
        HttpResult tc14Altered = request("POST", "/api/v1/orders", altered,
                Map.of("Idempotency-Key", "tc14-alt"),
                "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"COD\"}");
        assertV1Error(tc14Altered, 401, "UNAUTHENTICATED");

        byte[] keyBytes = MessageDigest.getInstance("SHA-256").digest(jwtSecret.getBytes(StandardCharsets.UTF_8));
        SecretKey hmacKey = Keys.hmacShaKeyFor(keyBytes);
        String expiredJwt = Jwts.builder()
                .subject("cust1")
                .claim("userId", 1L)
                .claim("role", "ROLE_USER")
                .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(hmacKey)
                .compact();
        HttpResult tc14Expired = request("POST", "/api/v1/orders", expiredJwt,
                Map.of("Idempotency-Key", "tc14-exp"),
                "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"COD\"}");
        assertV1Error(tc14Expired, 401, "UNAUTHENTICATED");

        HttpResult tc14Seller = request("POST", "/api/v1/orders", sellera,
                Map.of("Idempotency-Key", "tc14-sel"),
                "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"COD\"}");
        assertV1Error(tc14Seller, 403, "FORBIDDEN");

        HttpResult tc14Admin = request("POST", "/api/v1/orders", admin1,
                Map.of("Idempotency-Key", "tc14-adm"),
                "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"COD\"}");
        assertV1Error(tc14Admin, 403, "FORBIDDEN");
        recordTc("TC-14", "PASS", "401 UNAUTHENTICATED (no/altered/expired token); 403 FORBIDDEN (SELLER/ADMIN)");
    }
}
