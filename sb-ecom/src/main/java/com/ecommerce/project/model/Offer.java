package com.ecommerce.project.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "c2c_offers",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = "public_id")
        },
        indexes = {
                @Index(name = "idx_offers_buyer", columnList = "buyer_user_id"),
                @Index(name = "idx_offers_store", columnList = "store_id"),
                @Index(name = "idx_offers_product", columnList = "product_id")
        })
@Getter
@Setter
@NoArgsConstructor
public class Offer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, length = 32)
    private String publicId;

    @ToString.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ToString.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false)
    private SellerStore store;

    @ToString.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "buyer_user_id", nullable = false)
    private User buyer;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "listed_unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal listedUnitPrice;

    @Column(name = "offered_unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal offeredUnitPrice;

    @Column(name = "counter_unit_price", precision = 12, scale = 2)
    private BigDecimal counterUnitPrice;

    @Column(name = "buyer_message", length = 300)
    private String buyerMessage;

    @Column(name = "seller_note", length = 300)
    private String sellerNote;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private OfferStatus status = OfferStatus.PENDING;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
