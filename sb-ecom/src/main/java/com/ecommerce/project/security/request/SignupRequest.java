package com.ecommerce.project.security.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.Set;

@Data
public class SignupRequest {
    @NotBlank
    @Size(min = 3, max = 30)
    private String username;

    @NotBlank
    @Size(max = 80)
    @Email
    private String email;

    @Size(max = 100)
    private String fullName;

    @Size(max = 25)
    private String phone;

    private Set<String> role;

    @NotBlank
    @Size(min = 6, max = 60)
    private String password;

    // Optional store fields when registering as a seller
    @Size(max = 100)
    private String storeName;

    @Size(max = 80)
    private String city;

    @Size(max = 80)
    private String province;
}
