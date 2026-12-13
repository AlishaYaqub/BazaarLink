package com.ecommerce.project.payload;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserDTO {
    private Long userId;
    private String publicId;
    private String username;
    private String fullName;
    private String email;
    private String phone;
    private boolean active;
    private List<String> roles;
    private String storeId;
    private String storeName;
    private String storeCity;
}
