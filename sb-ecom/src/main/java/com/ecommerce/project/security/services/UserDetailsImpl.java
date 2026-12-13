package com.ecommerce.project.security.services;

import com.ecommerce.project.model.AppRole;
import com.ecommerce.project.model.SellerStore;
import com.ecommerce.project.model.User;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@NoArgsConstructor
@Getter
public class UserDetailsImpl implements UserDetails {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String publicId;
    private String username;
    private String fullName;
    private String email;
    private boolean active;
    private String primaryRole;
    private Long storeDbId;
    private String storePublicId;
    private String storeName;

    @JsonIgnore
    private String password;

    private Collection<? extends GrantedAuthority> authorities;

    public UserDetailsImpl(Long id, String publicId, String username, String fullName, String email,
                           String password, boolean active, String primaryRole,
                           Long storeDbId, String storePublicId, String storeName,
                           Collection<? extends GrantedAuthority> authorities) {
        this.id = id;
        this.publicId = publicId;
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.password = password;
        this.active = active;
        this.primaryRole = primaryRole;
        this.storeDbId = storeDbId;
        this.storePublicId = storePublicId;
        this.storeName = storeName;
        this.authorities = authorities;
    }

    public static UserDetailsImpl build(User user) {
        List<GrantedAuthority> authorities = user.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority(role.getRoleName().name()))
                .collect(Collectors.toList());

        String primary = "CUSTOMER";
        boolean hasAdmin = user.getRoles().stream().anyMatch(r -> r.getRoleName() == AppRole.ROLE_ADMIN);
        boolean hasSeller = user.getRoles().stream().anyMatch(r -> r.getRoleName() == AppRole.ROLE_SELLER);
        if (hasAdmin) {
            primary = "ADMIN";
        } else if (hasSeller) {
            primary = "SELLER";
        }

        SellerStore store = user.getSellerStore();
        return new UserDetailsImpl(
                user.getUserId(),
                user.getPublicId(),
                user.getUserName(),
                user.getFullName(),
                user.getEmail(),
                user.getPassword(),
                user.isActive(),
                primary,
                store != null ? store.getStoreId() : null,
                store != null ? store.getPublicId() : null,
                store != null ? store.getStoreName() : null,
                authorities
        );
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return active;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UserDetailsImpl user = (UserDetailsImpl) o;
        return Objects.equals(id, user.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
