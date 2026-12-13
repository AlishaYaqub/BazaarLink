package com.ecommerce.project.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "gateway_events",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_gateway_event_id", columnNames = "event_id")
        },
        indexes = {
                @Index(name = "idx_gateway_events_order", columnList = "order_public_id")
        })
@Getter
@Setter
@NoArgsConstructor
public class GatewayEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, unique = true, length = 100)
    private String eventId;

    @Column(name = "event_type", nullable = false, length = 40)
    private String eventType;

    @Column(name = "order_public_id", nullable = false, length = 32)
    private String orderPublicId;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "occurred_at")
    private Instant occurredAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "processing_result", nullable = false, length = 32)
    private GatewayProcessingResult processingResult;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt = Instant.now();
}
