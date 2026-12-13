package com.ecommerce.project.controller;

import com.ecommerce.project.config.AppClock;
import com.ecommerce.project.config.AppConstants;
import com.ecommerce.project.exceptions.V1ApiException;
import com.ecommerce.project.model.Order;
import com.ecommerce.project.model.Payment;
import com.ecommerce.project.payload.v1.V1Dtos.EventAckDto;
import com.ecommerce.project.repositories.OrderRepository;
import com.ecommerce.project.service.GatewaySignatureUtil;
import com.ecommerce.project.service.OrderV1Service;
import com.ecommerce.project.util.AuthUtil;
import com.ecommerce.project.util.StrictJsonParser;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Sandbox-only interactive gateway simulator used by the React Checkout UI.
 * Signs and dispatches an authentic E-08 webhook payload on the server side so
 * webhook secrets never leave the backend.
 */
@RestController
@RequestMapping("/api/v1/sandbox")
public class SandboxGatewayController {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private AuthUtil authUtil;

    @Autowired
    private GatewaySignatureUtil gatewaySignatureUtil;

    @Autowired
    private OrderV1Service orderV1Service;

    @Autowired
    private AppClock appClock;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @PostMapping("/simulate-payment")
    public ResponseEntity<Map<String, Object>> simulateSandboxPayment(@RequestBody Map<String, String> body) throws Exception {
        if (!authUtil.isCustomerOnly()) {
            throw new V1ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only customers can run sandbox card payment confirmation.");
        }

        String orderId = body.get("orderId");
        String clientSecret = body.get("clientSecret");
        String outcome = body.getOrDefault("outcome", "SUCCEEDED");
        if (orderId == null || clientSecret == null) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "orderId and clientSecret are required.");
        }

        Order order = orderRepository.findWithDetailsByPublicId(orderId)
                .orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found."));

        if (!order.getCustomer().getUserId().equals(authUtil.loggedInUserId())) {
            throw new V1ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found.");
        }

        Payment payment = order.getPayment();
        if (payment == null || payment.getClientSecret() == null || !payment.getClientSecret().equals(clientSecret)) {
            throw new V1ApiException(HttpStatus.CONFLICT, "ORDER_NOT_PAYABLE", "Invalid or expired sandbox payment session.");
        }

        String eventType = "FAILED".equalsIgnoreCase(outcome) ? "payment.failed" : "payment.succeeded";
        String eventId = "evt_sbx_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        Map<String, Object> eventPayload = new LinkedHashMap<>();
        eventPayload.put("eventId", eventId);
        eventPayload.put("type", eventType);
        eventPayload.put("orderId", order.getPublicId());
        eventPayload.put("amount", StrictJsonParser.moneyString(order.getTotalAmount()));
        eventPayload.put("currency", AppConstants.CURRENCY_PKR);
        eventPayload.put("occurredAt", StrictJsonParser.utcIso(appClock.now()));

        String rawPayload = objectMapper.writeValueAsString(eventPayload);
        String signature = gatewaySignatureUtil.computeSignature(rawPayload);

        EventAckDto ack = orderV1Service.processGatewayWebhook(signature, rawPayload);
        return ResponseEntity.ok(Map.of(
                "data", Map.of(
                        "sandboxMode", true,
                        "eventId", ack.getEventId(),
                        "eventType", eventType,
                        "result", ack.getResult(),
                        "orderId", order.getPublicId()
                )
        ));
    }
}
