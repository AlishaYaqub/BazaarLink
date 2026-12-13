package com.ecommerce.project.security.response;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class UserInfoResponse {
    private Long id;
    private String publicId;
    private String jwtToken;
    private String username;
    private String fullName;
    private String email;
    private String phone;
    private List<String> roles;
    private String storeId;
    private String storeName;

    public UserInfoResponse(Long id, String publicId, String username, String fullName,
                            List<String> roles, String email, String phone,
                            String jwtToken, String storeId, String storeName) {
        this.id = id;
        this.publicId = publicId;
        this.username = username;
        this.fullName = fullName;
        this.roles = roles;
        this.email = email;
        this.phone = phone;
        this.jwtToken = jwtToken;
        this.storeId = storeId;
        this.storeName = storeName;
    }

    public UserInfoResponse(Long id, String username, List<String> roles) {
        this.id = id;
        this.username = username;
        this.roles = roles;
    }
}
