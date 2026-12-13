package com.ecommerce.project.controller;

import com.ecommerce.project.config.AppClock;
import com.ecommerce.project.util.StrictJsonParser;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class HealthV1Controller {

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private AppClock appClock;

    @Value("${app.gateway.mode:SANDBOX}")
    private String gatewayMode;

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        try {
            entityManager.createNativeQuery("SELECT 1").getSingleResult();
            body.put("status", "UP");
            body.put("database", "UP");
            body.put("paymentMode", gatewayMode);
            body.put("currency", "PKR");
            body.put("timestamp", StrictJsonParser.utcIso(appClock.now()));
            return ResponseEntity.ok(body);
        } catch (Exception e) {
            body.put("status", "DOWN");
            body.put("database", "UNAVAILABLE");
            body.put("timestamp", StrictJsonParser.utcIso(appClock.now()));
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(body);
        }
    }
}
