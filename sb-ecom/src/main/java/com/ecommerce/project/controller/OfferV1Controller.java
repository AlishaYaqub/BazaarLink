package com.ecommerce.project.controller;

import com.ecommerce.project.service.OfferService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class OfferV1Controller {

    @Autowired
    private OfferService offerService;

    @PostMapping("/products/{productId}/offers")
    public ResponseEntity<Map<String, Object>> createOffer(
            @PathVariable Long productId,
            @RequestBody Map<String, Object> body) {
        BigDecimal offeredPrice = body.get("offeredUnitPrice") != null
                ? new BigDecimal(String.valueOf(body.get("offeredUnitPrice")))
                : null;
        Integer quantity = body.get("quantity") != null
                ? Integer.parseInt(String.valueOf(body.get("quantity")))
                : 1;
        String message = body.get("buyerMessage") instanceof String s ? s : null;
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("data", offerService.createOffer(productId, offeredPrice, quantity, message)));
    }

    @GetMapping("/offers/buyer")
    public ResponseEntity<Map<String, Object>> getBuyerOffers() {
        return ResponseEntity.ok(Map.of("data", offerService.listMyBuyerOffers()));
    }

    @GetMapping("/offers/seller")
    public ResponseEntity<Map<String, Object>> getSellerOffers() {
        return ResponseEntity.ok(Map.of("data", offerService.listMySellerOffers()));
    }

    @PatchMapping("/offers/{offerId}")
    public ResponseEntity<Map<String, Object>> respondOffer(
            @PathVariable String offerId,
            @RequestBody Map<String, Object> body) {
        String action = body.get("action") instanceof String s ? s : "";
        BigDecimal counterPrice = body.get("counterUnitPrice") != null
                ? new BigDecimal(String.valueOf(body.get("counterUnitPrice")))
                : null;
        String note = body.get("sellerNote") instanceof String s ? s : null;
        return ResponseEntity.ok(Map.of("data", offerService.respondToOffer(offerId, action, counterPrice, note)));
    }
}
