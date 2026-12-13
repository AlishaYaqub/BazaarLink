package com.ecommerce.project;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class OrderRetrievalAndIsolationTests extends BaseV1IntegrationTest {

    @Test
    void tc15_to_tc33_retrievalPaginationTenantIsolationAndRbac() throws Exception {
        String cust1 = signIn("cust1", "Cust1@2026");
        String cust2 = signIn("cust2", "Cust2@2026");
        String sellera = signIn("sellera", "SellerA@2026");
        String sellerb = signIn("sellerb", "SellerB@2026");
        String admin1 = signIn("admin1", "Admin@2026");

        // TC-15: CUST-1 default list (ORD-1003, ORD-1001, ORD-1004, ORD-1005 sorted createdAt desc; ORD-1002 absent)
        HttpResult tc15 = request("GET", "/api/v1/orders", cust1, null, null);
        assertEquals(200, tc15.status());
        V1ContractValidator.validateOrderList(tc15.json(), "USER");
        assertEquals(1, tc15.json().get("meta").get("page").asInt());
        assertEquals(20, tc15.json().get("meta").get("pageSize").asInt());
        assertEquals(4, tc15.json().get("meta").get("totalItems").asInt());
        assertEquals(1, tc15.json().get("meta").get("totalPages").asInt());
        List<String> c1Ids = new ArrayList<>();
        tc15.json().get("data").forEach(n -> c1Ids.add(n.get("orderId").asText()));
        assertEquals(List.of("ORD-1003", "ORD-1001", "ORD-1004", "ORD-1005"), c1Ids);
        recordTc("TC-15", "PASS", "CUST-1 sees own 4 orders descending; ORD-1002 excluded");

        // TC-16: status=PLACED filter
        HttpResult tc16 = request("GET", "/api/v1/orders?status=PLACED", cust1, null, null);
        assertEquals(200, tc16.status());
        V1ContractValidator.validateOrderList(tc16.json(), "USER");
        List<String> placedIds = new ArrayList<>();
        tc16.json().get("data").forEach(n -> {
            assertEquals("PLACED", n.get("status").asText());
            placedIds.add(n.get("orderId").asText());
        });
        assertEquals(List.of("ORD-1001", "ORD-1004"), placedIds);
        recordTc("TC-16", "PASS", "status=PLACED returned ORD-1001 and ORD-1004");

        // TC-17: Empty filtered list returns 200 [] + valid meta
        HttpResult tc17 = request("GET", "/api/v1/orders?status=CANCELLED", cust2, null, null);
        assertEquals(200, tc17.status());
        V1ContractValidator.validateOrderList(tc17.json(), "USER");
        assertEquals(0, tc17.json().get("data").size());
        assertEquals(0, tc17.json().get("meta").get("totalItems").asInt());
        recordTc("TC-17", "PASS", "200 empty data [] and valid meta totalItems=0");

        // TC-18: Pagination pageSize=2&page=2 then page=3
        HttpResult tc18p2 = request("GET", "/api/v1/orders?pageSize=2&page=2", cust1, null, null);
        assertEquals(200, tc18p2.status());
        assertEquals(2, tc18p2.json().get("data").size());
        assertEquals(2, tc18p2.json().get("meta").get("page").asInt());
        assertEquals(4, tc18p2.json().get("meta").get("totalItems").asInt());
        assertEquals(2, tc18p2.json().get("meta").get("totalPages").asInt());
        HttpResult tc18p3 = request("GET", "/api/v1/orders?pageSize=2&page=3", cust1, null, null);
        assertEquals(200, tc18p3.status());
        assertEquals(0, tc18p3.json().get("data").size());
        recordTc("TC-18", "PASS", "page=2 returned remaining 2 orders; page=3 returned []");

        // TC-19: pageSize=1 and pageSize=100 boundary
        HttpResult tc19Min = request("GET", "/api/v1/orders?pageSize=1", cust1, null, null);
        HttpResult tc19Max = request("GET", "/api/v1/orders?pageSize=100", cust1, null, null);
        assertEquals(200, tc19Min.status());
        assertTrue(tc19Min.json().get("data").size() <= 1);
        assertEquals(200, tc19Max.status());
        assertTrue(tc19Max.json().get("data").size() <= 100);
        recordTc("TC-19", "PASS", "pageSize boundaries 1 and 100 accepted");

        // TC-20: Invalid page & pageSize values
        for (String p : List.of("0", "-1", "abc", "1.5")) {
            assertV1Error(request("GET", "/api/v1/orders?page=" + p, cust1, null, null), 400, "INVALID_PAGE");
        }
        for (String ps : List.of("0", "101", "abc")) {
            assertV1Error(request("GET", "/api/v1/orders?pageSize=" + ps, cust1, null, null), 400, "INVALID_PAGE_SIZE");
        }
        recordTc("TC-20", "PASS", "400 INVALID_PAGE / INVALID_PAGE_SIZE for out-of-range/non-numeric paging");

        // TC-21: Invalid status, sortBy (SQLi attempt), sortOrder
        assertV1Error(request("GET", "/api/v1/orders?status=SHIPPEDX", cust1, null, null), 400, "INVALID_STATUS_FILTER");
        assertV1Error(request("GET", "/api/v1/orders?sortBy=email", cust1, null, null), 400, "INVALID_SORT_FIELD");
        assertV1Error(request("GET", "/api/v1/orders?sortBy=orderId;drop", cust1, null, null), 400, "INVALID_SORT_FIELD");
        assertV1Error(request("GET", "/api/v1/orders?sortOrder=up", cust1, null, null), 400, "INVALID_SORT_ORDER");
        recordTc("TC-21", "PASS", "400 INVALID_STATUS_FILTER/SORT_FIELD/SORT_ORDER with safe responses");

        // TC-22: CUST-1 GET ORD-1001 full order
        HttpResult tc22 = request("GET", "/api/v1/orders/ORD-1001", cust1, null, null);
        assertEquals(200, tc22.status());
        V1ContractValidator.validateOrder(tc22.json().get("data"), false);
        assertEquals(2, tc22.json().get("data").get("items").size());
        assertEquals("SUCCEEDED", tc22.json().get("data").get("payment").get("status").asText());
        recordTc("TC-22", "PASS", "200 full ORD-1001 details for CUST-1");

        // TC-23: ORD-9999 -> 404 ORDER_NOT_FOUND, XYZ -> 400 INVALID_ORDER_ID
        HttpResult tc23Absent = request("GET", "/api/v1/orders/ORD-9999", cust1, null, null);
        assertV1Error(tc23Absent, 404, "ORDER_NOT_FOUND");
        HttpResult tc23Malformed = request("GET", "/api/v1/orders/XYZ", cust1, null, null);
        assertV1Error(tc23Malformed, 400, "INVALID_ORDER_ID");
        recordTc("TC-23", "PASS", "404 ORDER_NOT_FOUND (ORD-9999); 400 INVALID_ORDER_ID (XYZ)");

        // TC-24: Cross-customer isolation returns identical 404 body (apart from requestId)
        HttpResult tc24 = request("GET", "/api/v1/orders/ORD-1002", cust1, null, null);
        assertV1Error(tc24, 404, "ORDER_NOT_FOUND");
        assertEquals(tc23Absent.json().get("error").get("message").asText(),
                tc24.json().get("error").get("message").asText());
        recordTc("TC-24", "PASS", "404 ORDER_NOT_FOUND indistinguishable from absent ORD-9999");

        // TC-25: Query/Header spoofing ignored (customerId=CUST-2, storeId=STR-B, X-Store-Id: STR-B)
        HttpResult tc25Cust = request("GET", "/api/v1/orders?customerId=CUST-2", cust1, null, null);
        assertEquals(tc15.body(), tc25Cust.body());
        HttpResult tc25SellerBaseline = request("GET", "/api/v1/orders", sellera, null, null);
        HttpResult tc25SellerSpoof = request("GET", "/api/v1/orders?storeId=STR-B", sellera,
                Map.of("X-Store-Id", "STR-B"), null);
        assertEquals(tc25SellerBaseline.body(), tc25SellerSpoof.body());
        recordTc("TC-25", "PASS", "Client customerId/storeId params & X-Store-Id header completely ignored");

        // TC-26: SELLER-A scoped list & pre-pagination count (ORD-1001, ORD-1004, ORD-1005 -> totalItems 3)
        V1ContractValidator.validateOrderList(tc25SellerBaseline.json(), "SELLER");
        List<String> saIds = new ArrayList<>();
        tc25SellerBaseline.json().get("data").forEach(n -> saIds.add(n.get("orderId").asText()));
        assertEquals(List.of("ORD-1001", "ORD-1004", "ORD-1005"), saIds);
        assertEquals(3, tc25SellerBaseline.json().get("meta").get("totalItems").asInt());
        HttpResult tc26Page2 = request("GET", "/api/v1/orders?pageSize=1&page=2", sellera, null, null);
        assertEquals(200, tc26Page2.status());
        assertEquals(3, tc26Page2.json().get("meta").get("totalItems").asInt());
        assertEquals(1, tc26Page2.json().get("data").size());
        recordTc("TC-26", "PASS", "SELLER-A sees only 3 placed/completed Store A orders; totalItems=3 before paging");

        // TC-27: SELLER-A GET ORD-1001 projection (own item ITM-1001 only, sellerSubtotal 2500.00, NO email/payment/PRD-B1/4100.00)
        HttpResult tc27 = request("GET", "/api/v1/orders/ORD-1001", sellera, null, null);
        assertEquals(200, tc27.status());
        V1ContractValidator.validateSellerOrder(tc27.json().get("data"));
        JsonNode saOrd1 = tc27.json().get("data");
        assertEquals(1, saOrd1.get("items").size());
        assertEquals("ITM-1001", saOrd1.get("items").get(0).get("itemId").asText());
        assertEquals("2500.00", saOrd1.get("sellerSubtotal").asText());
        String saBody = tc27.body();
        assertFalse(saBody.contains("PRD-B1") || saBody.contains("ayesha.khan") || saBody.contains("4100.00"));
        recordTc("TC-27", "PASS", "SELLER-A projection strictly limited to STR-A items & 2500.00 subtotal");

        // TC-28: SELLER-A blocked from ORD-1002 (STR-B only) & ORD-1003 (PENDING_PAYMENT)
        assertV1Error(request("GET", "/api/v1/orders/ORD-1002", sellera, null, null), 404, "ORDER_NOT_FOUND");
        assertV1Error(request("GET", "/api/v1/orders/ORD-1003", sellera, null, null), 404, "ORDER_NOT_FOUND");
        recordTc("TC-28", "PASS", "404 ORDER_NOT_FOUND for other-store & PENDING_PAYMENT orders");

        // TC-29: SELLER-B mirror isolation
        HttpResult tc29List = request("GET", "/api/v1/orders", sellerb, null, null);
        assertEquals(200, tc29List.status());
        V1ContractValidator.validateOrderList(tc29List.json(), "SELLER");
        List<String> sbIds = new ArrayList<>();
        tc29List.json().get("data").forEach(n -> sbIds.add(n.get("orderId").asText()));
        assertEquals(List.of("ORD-1002", "ORD-1001"), sbIds);
        HttpResult tc29Detail = request("GET", "/api/v1/orders/ORD-1001", sellerb, null, null);
        assertEquals(200, tc29Detail.status());
        V1ContractValidator.validateSellerOrder(tc29Detail.json().get("data"));
        assertEquals("1600.00", tc29Detail.json().get("data").get("sellerSubtotal").asText());
        assertEquals("ITM-1002", tc29Detail.json().get("data").get("items").get(0).get("itemId").asText());
        recordTc("TC-29", "PASS", "SELLER-B mirror isolation verified (ORD-1001 subtotal 1600.00)");

        // TC-30: SELLER-A PATCH Store B item ITM-1002 in ORD-1001 -> 404 ORDER_ITEM_NOT_FOUND
        assertV1Error(request("PATCH", "/api/v1/orders/ORD-1001/items/ITM-1002", sellera, null,
                "{\"fulfilmentStatus\":\"PROCESSING\"}"), 404, "ORDER_ITEM_NOT_FOUND");
        recordTc("TC-30", "PASS", "404 ORDER_ITEM_NOT_FOUND when SELLER-A updates Store B item");

        // TC-31: SELLER-A PATCH item ITM-1001 under wrong order ORD-1004 -> 404 ORDER_ITEM_NOT_FOUND
        assertV1Error(request("PATCH", "/api/v1/orders/ORD-1004/items/ITM-1001", sellera, null,
                "{\"fulfilmentStatus\":\"PROCESSING\"}"), 404, "ORDER_ITEM_NOT_FOUND");
        recordTc("TC-31", "PASS", "404 ORDER_ITEM_NOT_FOUND on order/item mismatch");

        // TC-32: ADMIN-1 GET /orders (all 5) & GET /orders/ORD-1001 (includes customer email + payment)
        HttpResult tc32List = request("GET", "/api/v1/orders", admin1, null, null);
        assertEquals(200, tc32List.status());
        V1ContractValidator.validateOrderList(tc32List.json(), "ADMIN");
        assertEquals(5, tc32List.json().get("meta").get("totalItems").asInt());
        HttpResult tc32Detail = request("GET", "/api/v1/orders/ORD-1001", admin1, null, null);
        assertEquals(200, tc32Detail.status());
        V1ContractValidator.validateOrder(tc32Detail.json().get("data"), true);
        assertEquals("ayesha.khan@bazaarlink.pk", tc32Detail.json().get("data").get("customer").get("email").asText());
        recordTc("TC-32", "PASS", "ADMIN-1 sees all 5 orders + customer & payment details");

        // TC-33: RBAC 403 denials (SELLER-A cancel, SELLER-A view payment, CUST-1 update item)
        assertV1Error(request("POST", "/api/v1/orders/ORD-1001/cancellation", sellera, null, "{}"), 403, "FORBIDDEN");
        assertV1Error(request("GET", "/api/v1/orders/ORD-1001/payment", sellera, null, null), 403, "FORBIDDEN");
        assertV1Error(request("PATCH", "/api/v1/orders/ORD-1001/items/ITM-1001", cust1, null,
                "{\"fulfilmentStatus\":\"PROCESSING\"}"), 403, "FORBIDDEN");
        recordTc("TC-33", "PASS", "403 FORBIDDEN on all 3 cross-role restricted actions");
    }
}
