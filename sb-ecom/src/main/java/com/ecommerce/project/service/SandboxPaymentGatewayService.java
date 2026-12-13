package com.ecommerce.project.service;

import com.ecommerce.project.exceptions.V1ApiException;
import com.ecommerce.project.model.Order;
import com.ecommerce.project.model.Payment;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class SandboxPaymentGatewayService {

    @Value("${app.gateway.mode:SANDBOX}")
    private String gatewayMode;

    @Value("${app.gateway.simulate-unavailable:false}")
    private boolean simulateUnavailable;

    public record GatewaySessionResult(String providerName, String gatewayReference, String clientSecret) {}

    public GatewaySessionResult initiateCardSession(Order order, Payment payment) {
        if (simulateUnavailable) {
            throw new V1ApiException(
                    HttpStatus.BAD_GATEWAY,
                    "PAYMENT_GATEWAY_ERROR",
                    "The payment gateway is temporarily unavailable. You may retry before the order expires."
            );
        }
        String token = UUID.randomUUID().toString().replace("-", "").substring(0, 18);
        String ref = "gw_ref_" + order.getPublicId().toLowerCase() + "_" + token.substring(0, 8);
        String clientSecret = "blk_sandbox_secret_" + order.getPublicId() + "_" + token;
        String provider = "BAZAARLINK_" + (gatewayMode != null ? gatewayMode.toUpperCase() : "SANDBOX");
        return new GatewaySessionResult(provider, ref, clientSecret);
    }

    public boolean isSimulateUnavailable() {
        return simulateUnavailable;
    }

    public void setSimulateUnavailable(boolean unavailable) {
        this.simulateUnavailable = unavailable;
    }
}
