package com.ecommerce.project;

import com.ecommerce.project.config.AppClock;
import com.ecommerce.project.model.Product;
import com.ecommerce.project.repositories.*;
import com.ecommerce.project.service.GatewaySignatureUtil;
import com.ecommerce.project.service.SandboxPaymentGatewayService;
import com.ecommerce.project.service.SeedService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class BaseV1IntegrationTest {

    @LocalServerPort
    protected int port;

    @Autowired protected SeedService seedService;
    @Autowired protected AppClock appClock;
    @Autowired protected SandboxPaymentGatewayService gatewayService;
    @Autowired protected GatewaySignatureUtil gatewaySignatureUtil;

    @Autowired protected ProductRepository productRepository;
    @Autowired protected OrderRepository orderRepository;
    @Autowired protected OrderItemRepository orderItemRepository;
    @Autowired protected PaymentRepository paymentRepository;
    @Autowired protected CartRepository cartRepository;
    @Autowired protected CartItemRepository cartItemRepository;
    @Autowired protected AuditLogRepository auditLogRepository;
    @Autowired protected OfferRepository offerRepository;
    @Autowired protected UserRepository userRepository;

    protected final ObjectMapper mapper = new ObjectMapper();
    protected final HttpClient http = HttpClient.newHttpClient();

    protected static final List<JsonNode> ALL_SUCCESS_RESPONSES = Collections.synchronizedList(new ArrayList<>());
    protected static final List<HttpResult> ALL_ERROR_RESPONSES = Collections.synchronizedList(new ArrayList<>());
    private static final Path LEDGER_PATH = Path.of("target", "tc-execution-ledger.jsonl");

    static {
        try {
            Files.deleteIfExists(LEDGER_PATH);
        } catch (Exception ignored) {}
    }

    public record HttpResult(int status, String contentType, String body, JsonNode json) {}

    @BeforeEach
    void resetDatabaseAndClock() {
        appClock.resetSystemUtc();
        gatewayService.setSimulateUnavailable(false);
        seedService.resetToAssignmentBaseline(false);
    }

    @AfterEach
    void restoreDefaults() {
        appClock.resetSystemUtc();
        gatewayService.setSimulateUnavailable(false);
    }

    protected String baseUrl() {
        return "http://127.0.0.1:" + port;
    }

    protected HttpResult request(String method, String path, String bearerToken, Map<String, String> headers, String rawBody) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl() + path));

        if (bearerToken != null) {
            builder.header("Authorization", "Bearer " + bearerToken);
        }
        boolean hasContentType = false;
        if (headers != null) {
            for (Map.Entry<String, String> e : headers.entrySet()) {
                builder.header(e.getKey(), e.getValue());
                if ("Content-Type".equalsIgnoreCase(e.getKey())) {
                    hasContentType = true;
                }
            }
        }
        if (rawBody != null && !hasContentType) {
            builder.header("Content-Type", "application/json");
        }
        HttpRequest.BodyPublisher pub = rawBody == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(rawBody);
        builder.method(method, pub);

        HttpResponse<String> resp = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        String ct = resp.headers().firstValue("Content-Type").orElse("");
        JsonNode json = null;
        if (resp.body() != null && !resp.body().isBlank() && ct.contains("application/json")) {
            json = mapper.readTree(resp.body());
        }
        HttpResult result = new HttpResult(resp.statusCode(), ct, resp.body(), json);

        if (path.startsWith("/api/v1/")) {
            if (resp.statusCode() >= 200 && resp.statusCode() < 300 && json != null) {
                ALL_SUCCESS_RESPONSES.add(json);
            } else if (resp.statusCode() >= 400 && json != null && json.has("error")) {
                ALL_ERROR_RESPONSES.add(result);
            }
        }
        return result;
    }

    protected String signIn(String username, String password) throws Exception {
        String body = mapper.writeValueAsString(Map.of("username", username, "password", password));
        HttpResult res = request("POST", "/api/auth/signin", null, null, body);
        assertEquals(200, res.status(), "Login failed for " + username + ": " + res.body());
        return res.json().get("jwtToken").asText();
    }

    protected Product productByPublicId(String publicId) {
        return productRepository.findByPublicId(publicId).orElseThrow();
    }

    protected void addProductToCart(String token, String productPublicId, int qty) throws Exception {
        Long pid = productByPublicId(productPublicId).getProductId();
        HttpResult res = request("POST", "/api/carts/products/" + pid + "/quantity/" + qty, token, null, null);
        assertEquals(201, res.status(), "Failed to add " + productPublicId + " x" + qty + " to cart: " + res.body());
    }

    protected void assertV1Error(HttpResult res, int expectedStatus, String expectedCode) throws Exception {
        assertEquals(expectedStatus, res.status(), "Unexpected status for body: " + res.body());
        V1ContractValidator.validateErrorResponse(res.contentType(), res.body());
        assertEquals(expectedCode, res.json().get("error").get("code").asText(), "Unexpected error code in: " + res.body());
    }

    protected void recordTc(String tcId, String status, String note) throws Exception {
        Files.createDirectories(LEDGER_PATH.getParent());
        String line = mapper.writeValueAsString(Map.of(
                "tcId", tcId,
                "status", status,
                "note", note
        )) + "\n";
        Files.writeString(LEDGER_PATH, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }
}
