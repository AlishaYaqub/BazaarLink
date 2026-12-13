package com.ecommerce.project.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class GatewaySignatureUtil {

    @Value("${app.gateway.webhook-secret}")
    private String webhookSecret;

    public String computeSignature(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec keySpec = new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(keySpec);
            byte[] raw = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(raw.length * 2);
            for (byte b : raw) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Unable to compute HMAC-SHA256 signature", e);
        }
    }

    public boolean verifySignature(String rawPayload, String providedHeader) {
        if (rawPayload == null || providedHeader == null || providedHeader.isBlank()) {
            return false;
        }
        String candidate = providedHeader.trim();
        if (candidate.startsWith("sha256=")) {
            candidate = candidate.substring(7).trim();
        }
        String expected = computeSignature(rawPayload);
        return MessageDigest.isEqual(
                expected.toLowerCase().getBytes(StandardCharsets.UTF_8),
                candidate.toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }
}
