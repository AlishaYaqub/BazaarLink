package com.ecommerce.project.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "addresses",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = "public_id")
        },
        indexes = {
                @Index(name = "idx_addresses_user", columnList = "user_id")
        })
@Getter
@Setter
@NoArgsConstructor
public class Address {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long addressId;

    @Column(name = "public_id", nullable = false, unique = true, length = 32)
    private String publicId;

    @NotBlank
    @Size(min = 2, max = 100, message = "Recipient name is required")
    @Column(nullable = false)
    private String recipientName;

    @NotBlank
    @Size(min = 7, max = 25, message = "Phone number is required")
    @Column(nullable = false)
    private String phone;

    @NotBlank
    @Size(min = 5, max = 200, message = "Street address must be at least 5 characters")
    @Column(nullable = false)
    private String street;

    @Size(max = 120)
    private String buildingName;

    @NotBlank
    @Size(min = 2, max = 80, message = "City name is required")
    @Column(nullable = false)
    private String city;

    @NotBlank
    @Size(min = 2, max = 80, message = "Province/State name is required")
    @Column(nullable = false)
    private String state;

    @NotBlank
    @Size(min = 2, max = 80, message = "Country name is required")
    @Column(nullable = false)
    private String country = "Pakistan";

    @NotBlank
    @Size(min = 4, max = 20, message = "Postal code is required")
    @Column(name = "postal_code", nullable = false)
    private String postalCode;

    @ToString.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
}
