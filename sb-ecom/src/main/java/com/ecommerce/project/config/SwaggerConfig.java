package com.ecommerce.project.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        SecurityScheme bearerScheme = new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description("JWT Bearer Token");

        SecurityScheme gatewaySigScheme = new SecurityScheme()
                .type(SecurityScheme.Type.APIKEY)
                .in(SecurityScheme.In.HEADER)
                .name("X-Gateway-Signature")
                .description("HMAC-SHA256 gateway callback signature");

        return new OpenAPI()
                .info(new Info()
                        .title("BazaarLink C2C Marketplace & Order/Payment API")
                        .version("1.0.0")
                        .description("Pakistani C2C Marketplace API implementing Order and Payment Management (E-01 to E-08), Offer/Acceptance negotiation, and multi-tenant isolation.")
                        .license(new License().name("MIT License"))
                        .contact(new Contact().name("BazaarLink Team - UET Taxila")))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", bearerScheme)
                        .addSecuritySchemes("gatewaySignature", gatewaySigScheme))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
