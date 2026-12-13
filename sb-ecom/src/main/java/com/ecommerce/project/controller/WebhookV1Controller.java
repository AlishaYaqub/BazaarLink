package com.ecommerce.project.controller;

import com.ecommerce.project.payload.v1.V1Dtos.*;
import com.ecommerce.project.service.OrderV1Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/webhooks")
public class WebhookV1Controller {

    @Autowired
    private OrderV1Service orderV1Service;

    // E-08
    @PostMapping(value = "/payment-gateway", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<EventAckEnvelope> receiveGatewayEvent(
            @RequestHeader(value = "X-Gateway-Signature", required = false) String signature,
            @RequestBody(required = false) String rawBody) {
        EventAckDto ack = orderV1Service.processGatewayWebhook(signature, rawBody);
        return ResponseEntity.ok(new EventAckEnvelope(ack));
    }
}
