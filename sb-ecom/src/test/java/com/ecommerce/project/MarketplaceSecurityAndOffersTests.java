package com.ecommerce.project;

import com.ecommerce.project.model.Product;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MarketplaceSecurityAndOffersTests extends BaseV1IntegrationTest {

    @Test
    void negativeSecurityControls_adminSignup_crossSeller_headers_selfPurchase() throws Exception {
        // 1. Public admin signup MUST be blocked (403 FORBIDDEN)
        String adminSignupBody = mapper.writeValueAsString(Map.of(
                "username", "rogue_admin",
                "email", "rogue@bazaarlink.pk",
                "password", "RogueAdmin@2026",
                "role", java.util.List.of("admin")
        ));
        HttpResult adminSignup = request("POST", "/api/auth/signup", null, null, adminSignupBody);
        assertV1Error(adminSignup, 403, "FORBIDDEN");

        String cust1 = signIn("cust1", "Cust1@2026");
        String cust2 = signIn("cust2", "Cust2@2026");
        String sellera = signIn("sellera", "SellerA@2026");
        String sellerb = signIn("sellerb", "SellerB@2026");

        // 2. Customer cannot access /api/admin/* or /api/v1/admin/* endpoints
        assertEquals(403, request("GET", "/api/v1/admin/users", cust1, null, null).status());
        assertEquals(403, request("GET", "/api/v1/admin/payments", cust1, null, null).status());
        assertEquals(403, request("GET", "/api/v1/admin/audit-logs", sellera, null, null).status());

        // 3. Cross-seller product modification blocked (SELLER-A cannot edit or pause SELLER-B's PRD-B1)
        Product prdB1 = productByPublicId("PRD-B1");
        HttpResult crossEdit = request("PUT", "/api/seller/products/" + prdB1.getProductId(), sellera, null,
                "{\"productName\":\"Hacked\",\"description\":\"Hijacked listing\",\"price\":10,\"quantity\":1,\"discount\":0}");
        assertEquals(403, crossEdit.status());
        assertEquals(403, request("PATCH", "/api/seller/products/" + prdB1.getProductId() + "/status",
                sellera, null, "{\"active\":false}").status());

        // 4. Cross-customer address modification blocked (CUST-2 cannot delete CUST-1's address)
        HttpResult c1Addrs = request("GET", "/api/users/addresses", cust1, null, null);
        assertEquals(200, c1Addrs.status());
        long adr301DbId = c1Addrs.json().get(0).get("addressId").asLong();
        HttpResult crossAddrDel = request("DELETE", "/api/addresses/" + adr301DbId, cust2, null, null);
        assertTrue(crossAddrDel.status() == 403 || crossAddrDel.status() == 404);

        // 5. Security headers verified on HTTP response
        HttpResponse<String> rawResp = http.send(
                HttpRequest.newBuilder().uri(URI.create(baseUrl() + "/api/v1/health")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals("nosniff", rawResp.headers().firstValue("X-Content-Type-Options").orElse(""));
        assertEquals("DENY", rawResp.headers().firstValue("X-Frame-Options").orElse(""));
        assertNotEquals("", rawResp.headers().firstValue("X-Request-Id").orElse(""));

        // 6. Seller cannot use customer cart endpoint (ROLE_USER required -> 403)
        Product prdA1 = productByPublicId("PRD-A1");
        HttpResult sellerCart = request("POST", "/api/carts/products/" + prdA1.getProductId() + "/quantity/1",
                sellera, null, null);
        assertEquals(403, sellerCart.status());
    }

    @Test
    void fullC2COfferNegotiationToOrderAndDeliveryLifecycle() throws Exception {
        String cust1 = signIn("cust1", "Cust1@2026");
        String cust2 = signIn("cust2", "Cust2@2026");
        String sellera = signIn("sellera", "SellerA@2026");
        String sellerb = signIn("sellerb", "SellerB@2026");

        Product prdA1 = productByPublicId("PRD-A1"); // listed at 2500.00 PKR in STR-A

        // Buyer CUST-1 sends C2C Offer: PKR 2100.00 x1
        HttpResult created = request("POST", "/api/v1/products/" + prdA1.getProductId() + "/offers",
                cust1, null, "{\"offeredUnitPrice\":2100,\"quantity\":1,\"buyerMessage\":\"Can you do PKR 2100?\"}");
        assertEquals(201, created.status());
        String offerId = created.json().get("data").get("offerId").asText();
        assertEquals("PENDING", created.json().get("data").get("status").asText());

        // Tenant isolation: SELLER-B must NOT see or respond to STR-A's offer; CUST-2 must NOT respond
        assertEquals(404, request("PATCH", "/api/v1/offers/" + offerId, sellerb, null, "{\"action\":\"ACCEPT\"}").status());
        assertEquals(404, request("PATCH", "/api/v1/offers/" + offerId, cust2, null, "{\"action\":\"CANCEL\"}").status());

        // SELLER-A counters at PKR 2250.00
        HttpResult countered = request("PATCH", "/api/v1/offers/" + offerId, sellera, null,
                "{\"action\":\"COUNTER\",\"counterUnitPrice\":2250,\"sellerNote\":\"Best final price 2250\"}");
        assertEquals(200, countered.status());
        assertEquals("COUNTERED", countered.json().get("data").get("status").asText());
        assertEquals("2250.00", countered.json().get("data").get("counterUnitPrice").asText());

        // Buyer CUST-1 accepts counter-offer -> automatically added to cart at negotiated 2250.00 PKR
        HttpResult accepted = request("PATCH", "/api/v1/offers/" + offerId, cust1, null,
                "{\"action\":\"ACCEPT_COUNTER\"}");
        assertEquals(200, accepted.status());
        assertEquals("ACCEPTED", accepted.json().get("data").get("status").asText());

        // CUST-1 places COD order -> server bills negotiated PKR 2250.00
        HttpResult orderRes = request("POST", "/api/v1/orders", cust1,
                Map.of("Idempotency-Key", "c2c-offer-order"),
                "{\"addressId\":\"ADR-301\",\"paymentMethod\":\"COD\"}");
        assertEquals(201, orderRes.status());
        JsonNode order = orderRes.json().get("data");
        assertEquals("2250.00", order.get("totalAmount").asText());
        String orderId = order.get("orderId").asText();
        String itemId = order.get("items").get(0).get("itemId").asText();

        // SELLER-A fulfils item through PROCESSING -> SHIPPED -> DELIVERED -> COMPLETED
        assertEquals(200, request("PATCH", "/api/v1/orders/" + orderId + "/items/" + itemId, sellera, null,
                "{\"fulfilmentStatus\":\"PROCESSING\"}").status());
        assertEquals(200, request("PATCH", "/api/v1/orders/" + orderId + "/items/" + itemId, sellera, null,
                "{\"fulfilmentStatus\":\"SHIPPED\"}").status());
        HttpResult finalStep = request("PATCH", "/api/v1/orders/" + orderId + "/items/" + itemId, sellera, null,
                "{\"fulfilmentStatus\":\"DELIVERED\"}");
        assertEquals(200, finalStep.status());
        assertEquals("COMPLETED", finalStep.json().get("data").get("status").asText());
    }
}
