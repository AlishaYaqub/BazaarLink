package com.ecommerce.project;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Validates HTTP JSON responses against Assignment 01 Appendix A OpenAPI 3.0.3 schemas (TC-56, TC-57).
 */
public final class V1ContractValidator {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Pattern MONEY_PATTERN = Pattern.compile("^[0-9]+\\.[0-9]{2}$");
    private static final Pattern ORDER_ID_PATTERN = Pattern.compile("^ORD-[0-9]+$");
    private static final Pattern ITEM_ID_PATTERN = Pattern.compile("^ITM-[0-9]+$");

    private static final Set<String> ORDER_STATUSES = Set.of("PENDING_PAYMENT", "PLACED", "COMPLETED", "CANCELLED");
    private static final Set<String> FULFILMENT_STATUSES = Set.of("PENDING", "PROCESSING", "SHIPPED", "DELIVERED", "CANCELLED");
    private static final Set<String> PAYMENT_METHODS = Set.of("COD", "CARD");
    private static final Set<String> PAYMENT_STATUSES = Set.of("PENDING", "SUCCEEDED", "FAILED", "REFUND_PENDING");
    private static final Set<String> EVENT_RESULTS = Set.of("RECORDED", "DUPLICATE", "IGNORED");

    private static final Set<String> ORDER_KEYS = Set.of(
            "orderId", "status", "totalAmount", "currency", "items",
            "shippingAddress", "payment", "customer", "createdAt", "updatedAt"
    );
    private static final Set<String> SELLER_ORDER_KEYS = Set.of(
            "orderId", "status", "items", "sellerSubtotal", "currency", "shippingAddress", "createdAt"
    );
    private static final Set<String> ITEM_KEYS = Set.of(
            "itemId", "productId", "productName", "storeId", "quantity", "unitPrice", "lineTotal", "fulfilmentStatus"
    );
    private static final Set<String> SHIPPING_KEYS = Set.of(
            "recipientName", "phone", "street", "buildingName", "city", "state", "country", "postalCode"
    );
    private static final Set<String> PAYMENT_SUMMARY_KEYS = Set.of("method", "status", "amount", "currency");
    private static final Set<String> PAYMENT_KEYS = Set.of("orderId", "method", "status", "amount", "currency", "updatedAt");
    private static final Set<String> PAYMENT_INIT_KEYS = Set.of(
            "orderId", "method", "status", "amount", "currency", "clientSecret", "expiresAt", "updatedAt"
    );

    private static final Set<String> DOCUMENTED_ERROR_CODES = Set.of(
            "INVALID_REQUEST_BODY", "INVALID_ADDRESS", "INVALID_PAYMENT_METHOD", "MISSING_IDEMPOTENCY_KEY",
            "INVALID_PAGE", "INVALID_PAGE_SIZE", "INVALID_STATUS_FILTER", "INVALID_SORT_FIELD",
            "INVALID_SORT_ORDER", "INVALID_ORDER_ID", "INVALID_FULFILMENT_STATUS", "AMOUNT_MISMATCH",
            "UNAUTHENTICATED", "INVALID_SIGNATURE", "FORBIDDEN",
            "ORDER_NOT_FOUND", "ORDER_ITEM_NOT_FOUND", "PAYMENT_NOT_FOUND",
            "EMPTY_CART", "INSUFFICIENT_STOCK", "IDEMPOTENCY_KEY_CONFLICT", "ORDER_NOT_CANCELLABLE",
            "INVALID_STATUS_TRANSITION", "ORDER_NOT_PAYABLE", "PAYMENT_NOT_APPLICABLE",
            "PAYMENT_ALREADY_COMPLETED", "INTERNAL_ERROR", "PAYMENT_GATEWAY_ERROR"
    );

    private V1ContractValidator() {}

    public static JsonNode parseAndValidateEnvelope(String contentType, String body) throws Exception {
        assertNotNull(contentType, "Content-Type missing");
        assertTrue(contentType.contains("application/json"), "Expected application/json, got: " + contentType);
        JsonNode root = MAPPER.readTree(body);
        assertTrue(root.isObject(), "Response root must be JSON object");
        return root;
    }

    public static void assertMoney(JsonNode node, String fieldName) {
        assertNotNull(node, "Missing money field " + fieldName);
        assertTrue(node.isTextual(), "Money field " + fieldName + " must be a JSON string, got: " + node);
        assertTrue(MONEY_PATTERN.matcher(node.asText()).matches(),
                "Money field " + fieldName + " must match ^[0-9]+\\.[0-9]{2}$, got: " + node.asText());
    }

    public static void assertUtcIso(JsonNode node, String fieldName) {
        assertNotNull(node, "Missing timestamp field " + fieldName);
        assertTrue(node.isTextual(), "Timestamp " + fieldName + " must be string");
        String text = node.asText();
        assertTrue(text.endsWith("Z"), "Timestamp " + fieldName + " must be UTC ending with Z, got: " + text);
        Instant.parse(text);
    }

    private static void assertExactAllowedKeys(JsonNode obj, Set<String> allowed, String context) {
        Iterator<String> it = obj.fieldNames();
        while (it.hasNext()) {
            String k = it.next();
            assertTrue(allowed.contains(k), "Undocumented field '" + k + "' in " + context);
        }
    }

    public static void validateOrder(JsonNode data, boolean expectCustomerObject) {
        assertExactAllowedKeys(data, ORDER_KEYS, "Order");
        for (String req : Set.of("orderId", "status", "totalAmount", "currency", "items", "shippingAddress", "payment", "createdAt", "updatedAt")) {
            assertTrue(data.hasNonNull(req), "Order missing required field: " + req);
        }
        assertTrue(ORDER_ID_PATTERN.matcher(data.get("orderId").asText()).matches());
        assertTrue(ORDER_STATUSES.contains(data.get("status").asText()));
        assertMoney(data.get("totalAmount"), "totalAmount");
        assertEquals("PKR", data.get("currency").asText());
        assertUtcIso(data.get("createdAt"), "createdAt");
        assertUtcIso(data.get("updatedAt"), "updatedAt");

        assertTrue(data.get("items").isArray() && !data.get("items").isEmpty());
        for (JsonNode item : data.get("items")) {
            validateOrderItem(item);
        }
        validateShippingAddress(data.get("shippingAddress"));

        JsonNode payment = data.get("payment");
        assertExactAllowedKeys(payment, PAYMENT_SUMMARY_KEYS, "PaymentSummary");
        assertTrue(PAYMENT_METHODS.contains(payment.get("method").asText()));
        assertTrue(PAYMENT_STATUSES.contains(payment.get("status").asText()));
        assertMoney(payment.get("amount"), "payment.amount");
        assertEquals("PKR", payment.get("currency").asText());

        if (expectCustomerObject) {
            assertTrue(data.hasNonNull("customer"), "Admin Order view must include customer object");
            assertTrue(data.get("customer").hasNonNull("customerId"));
            assertTrue(data.get("customer").hasNonNull("email"));
        } else {
            assertFalse(data.has("customer"), "Customer Order view must omit admin-only customer object");
        }
    }

    public static void validateSellerOrder(JsonNode data) {
        assertExactAllowedKeys(data, SELLER_ORDER_KEYS, "SellerOrder");
        for (String req : SELLER_ORDER_KEYS) {
            assertTrue(data.hasNonNull(req), "SellerOrder missing required field: " + req);
        }
        assertTrue(ORDER_ID_PATTERN.matcher(data.get("orderId").asText()).matches());
        assertTrue(ORDER_STATUSES.contains(data.get("status").asText()));
        assertNotEquals("PENDING_PAYMENT", data.get("status").asText(), "Seller must never see PENDING_PAYMENT orders");
        assertMoney(data.get("sellerSubtotal"), "sellerSubtotal");
        assertEquals("PKR", data.get("currency").asText());
        assertUtcIso(data.get("createdAt"), "createdAt");
        assertFalse(data.has("totalAmount"), "SellerOrder must not contain totalAmount");
        assertFalse(data.has("payment"), "SellerOrder must not contain payment");
        assertFalse(data.has("customer"), "SellerOrder must not contain customer");
        assertTrue(data.get("items").isArray() && !data.get("items").isEmpty());
        for (JsonNode item : data.get("items")) {
            validateOrderItem(item);
        }
        validateShippingAddress(data.get("shippingAddress"));
    }

    public static void validateOrderItem(JsonNode item) {
        assertExactAllowedKeys(item, ITEM_KEYS, "OrderItem");
        for (String req : ITEM_KEYS) {
            assertTrue(item.hasNonNull(req), "OrderItem missing field: " + req);
        }
        assertTrue(ITEM_ID_PATTERN.matcher(item.get("itemId").asText()).matches());
        assertTrue(item.get("quantity").isInt() && item.get("quantity").asInt() >= 1);
        assertMoney(item.get("unitPrice"), "item.unitPrice");
        assertMoney(item.get("lineTotal"), "item.lineTotal");
        assertTrue(FULFILMENT_STATUSES.contains(item.get("fulfilmentStatus").asText()));
    }

    public static void validateShippingAddress(JsonNode addr) {
        assertExactAllowedKeys(addr, SHIPPING_KEYS, "ShippingAddress");
        for (String req : Set.of("recipientName", "phone", "street", "city", "state", "country", "postalCode")) {
            assertTrue(addr.hasNonNull(req), "ShippingAddress missing field: " + req);
        }
    }

    public static void validateOrderList(JsonNode root, String callerRole) {
        assertExactAllowedKeys(root, Set.of("data", "meta"), "OrderListResponse");
        assertTrue(root.hasNonNull("data") && root.get("data").isArray());
        assertTrue(root.hasNonNull("meta") && root.get("meta").isObject());
        JsonNode meta = root.get("meta");
        assertExactAllowedKeys(meta, Set.of("page", "pageSize", "totalItems", "totalPages"), "PageMeta");
        assertTrue(meta.get("page").asInt() >= 1);
        assertTrue(meta.get("pageSize").asInt() >= 1 && meta.get("pageSize").asInt() <= 100);
        assertTrue(meta.get("totalItems").asLong() >= 0);
        assertTrue(meta.get("totalPages").asInt() >= 0);
        for (JsonNode item : root.get("data")) {
            if ("SELLER".equals(callerRole)) {
                validateSellerOrder(item);
            } else {
                validateOrder(item, "ADMIN".equals(callerRole));
            }
        }
    }

    public static void validatePayment(JsonNode data, boolean isInitiation) {
        assertExactAllowedKeys(data, isInitiation ? PAYMENT_INIT_KEYS : PAYMENT_KEYS, isInitiation ? "PaymentInitiation" : "Payment");
        for (String req : (isInitiation ? PAYMENT_INIT_KEYS : PAYMENT_KEYS)) {
            assertTrue(data.hasNonNull(req), "Payment missing required field: " + req);
        }
        assertTrue(ORDER_ID_PATTERN.matcher(data.get("orderId").asText()).matches());
        assertTrue(PAYMENT_METHODS.contains(data.get("method").asText()));
        assertTrue(PAYMENT_STATUSES.contains(data.get("status").asText()));
        assertMoney(data.get("amount"), "payment.amount");
        assertEquals("PKR", data.get("currency").asText());
        assertUtcIso(data.get("updatedAt"), "payment.updatedAt");
        if (isInitiation) {
            assertUtcIso(data.get("expiresAt"), "payment.expiresAt");
            assertFalse(data.get("clientSecret").asText().isBlank());
        }
    }

    public static void validateEventAck(JsonNode data) {
        assertExactAllowedKeys(data, Set.of("eventId", "result"), "EventAck");
        assertTrue(data.hasNonNull("eventId"));
        assertTrue(EVENT_RESULTS.contains(data.get("result").asText()));
    }

    public static void validateErrorResponse(String contentType, String body) throws Exception {
        JsonNode root = parseAndValidateEnvelope(contentType, body);
        assertExactAllowedKeys(root, Set.of("error"), "ErrorEnvelope");
        JsonNode err = root.get("error");
        assertNotNull(err);
        assertExactAllowedKeys(err, Set.of("code", "message", "requestId"), "ErrorObject");
        assertTrue(err.hasNonNull("code") && !err.get("code").asText().isBlank());
        assertTrue(err.hasNonNull("message") && !err.get("message").asText().isBlank());
        assertTrue(err.hasNonNull("requestId") && !err.get("requestId").asText().isBlank());
        String code = err.get("code").asText();
        assertTrue(DOCUMENTED_ERROR_CODES.contains(code), "Undocumented error code: " + code);

        String lower = body.toLowerCase();
        assertFalse(lower.contains("select ") || lower.contains("org.hibernate") || lower.contains("postgresql")
                || lower.contains("exception") || lower.contains("stacktrace"),
                "Error response leaked internal details: " + body);
    }

    public static Set<String> jsonFieldNames(JsonNode node) {
        Set<String> set = new HashSet<>();
        node.fieldNames().forEachRemaining(set::add);
        return set;
    }
}
