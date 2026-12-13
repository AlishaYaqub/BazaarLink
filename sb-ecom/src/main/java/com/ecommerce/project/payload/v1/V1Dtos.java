package com.ecommerce.project.payload.v1;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

public class V1Dtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderItemDto {
        private String itemId;
        private String productId;
        private String productName;
        private String storeId;
        private Integer quantity;
        private String unitPrice;
        private String lineTotal;
        private String fulfilmentStatus;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ShippingAddressDto {
        private String recipientName;
        private String phone;
        private String street;
        private String buildingName;
        private String city;
        private String state;
        private String country;
        private String postalCode;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentSummaryDto {
        private String method;
        private String status;
        private String amount;
        private String currency;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CustomerSummaryDto {
        private String customerId;
        private String email;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class OrderDto {
        private String orderId;
        private String status;
        private String totalAmount;
        private String currency;
        private List<OrderItemDto> items;
        private ShippingAddressDto shippingAddress;
        private PaymentSummaryDto payment;
        private CustomerSummaryDto customer;
        private String createdAt;
        private String updatedAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SellerOrderDto {
        private String orderId;
        private String status;
        private List<OrderItemDto> items;
        private String sellerSubtotal;
        private String currency;
        private ShippingAddressDto shippingAddress;
        private String createdAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PageMetaDto {
        private int page;
        private int pageSize;
        private long totalItems;
        private int totalPages;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderEnvelope {
        private Object data;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderListResponse {
        private List<Object> data;
        private PageMetaDto meta;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentDto {
        private String orderId;
        private String method;
        private String status;
        private String amount;
        private String currency;
        private String updatedAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentInitiationDto {
        private String orderId;
        private String method;
        private String status;
        private String amount;
        private String currency;
        private String clientSecret;
        private String expiresAt;
        private String updatedAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentEnvelope {
        private Object data;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EventAckDto {
        private String eventId;
        private String result;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EventAckEnvelope {
        private EventAckDto data;
    }
}
