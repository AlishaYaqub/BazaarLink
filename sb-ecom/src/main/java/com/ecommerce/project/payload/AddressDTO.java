package com.ecommerce.project.payload;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AddressDTO {
    private Long addressId;
    private String publicId;

    @NotBlank(message = "Recipient name is required")
    @Size(min = 2, max = 100)
    private String recipientName;

    @NotBlank(message = "Phone number is required")
    @Size(min = 7, max = 25)
    private String phone;

    @NotBlank(message = "Street address is required")
    @Size(min = 5, max = 200)
    private String street;

    @Size(max = 120)
    private String buildingName;

    @NotBlank(message = "City is required")
    @Size(min = 2, max = 80)
    private String city;

    @NotBlank(message = "Province/State is required")
    @Size(min = 2, max = 80)
    private String state;

    @NotBlank(message = "Country is required")
    @Size(min = 2, max = 80)
    private String country;

    @NotBlank(message = "Postal code is required")
    @Size(min = 4, max = 20)
    private String postalCode;
}
