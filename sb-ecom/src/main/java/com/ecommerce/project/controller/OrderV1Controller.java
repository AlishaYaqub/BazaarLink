package com.ecommerce.project.controller;

import com.ecommerce.project.payload.v1.V1Dtos.*;
import com.ecommerce.project.service.OrderV1Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderV1Controller {

    @Autowired
    private OrderV1Service orderV1Service;

    // E-01
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<OrderEnvelope> placeOrder(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody(required = false) String rawBody) {
        OrderV1Service.PlaceOrderResult result = orderV1Service.placeOrder(idempotencyKey, rawBody);
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(new OrderEnvelope(result.order()));
    }

    // E-02
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<OrderListResponse> listOrders(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", required = false) String page,
            @RequestParam(value = "pageSize", required = false) String pageSize,
            @RequestParam(value = "sortBy", required = false) String sortBy,
            @RequestParam(value = "sortOrder", required = false) String sortOrder) {
        return ResponseEntity.ok(orderV1Service.listOrders(status, page, pageSize, sortBy, sortOrder));
    }

    // E-03
    @GetMapping(value = "/{orderId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<OrderEnvelope> getOrder(@PathVariable String orderId) {
        return ResponseEntity.ok(new OrderEnvelope(orderV1Service.getOrder(orderId)));
    }

    // E-04
    @PostMapping(value = "/{orderId}/cancellation", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<OrderEnvelope> cancelOrder(
            @PathVariable String orderId,
            @RequestBody(required = false) String rawBody) {
        return ResponseEntity.ok(new OrderEnvelope(orderV1Service.cancelOrder(orderId, rawBody)));
    }

    // E-05
    @PatchMapping(value = "/{orderId}/items/{itemId}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<OrderEnvelope> updateItemFulfilment(
            @PathVariable String orderId,
            @PathVariable String itemId,
            @RequestBody(required = false) String rawBody) {
        return ResponseEntity.ok(new OrderEnvelope(orderV1Service.updateItemFulfilment(orderId, itemId, rawBody)));
    }

    // E-06
    @PostMapping(value = "/{orderId}/payment", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PaymentEnvelope> initiatePayment(
            @PathVariable String orderId,
            @RequestBody(required = false) String rawBody) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new PaymentEnvelope(orderV1Service.initiatePayment(orderId, rawBody)));
    }

    // E-07
    @GetMapping(value = "/{orderId}/payment", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PaymentEnvelope> getPayment(@PathVariable String orderId) {
        return ResponseEntity.ok(new PaymentEnvelope(orderV1Service.getPaymentStatus(orderId)));
    }
}
