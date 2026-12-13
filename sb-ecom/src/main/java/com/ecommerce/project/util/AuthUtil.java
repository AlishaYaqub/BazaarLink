package com.ecommerce.project.util;

import com.ecommerce.project.model.AppRole;
import com.ecommerce.project.model.User;
import com.ecommerce.project.repositories.UserRepository;
import com.ecommerce.project.security.services.UserDetailsImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

@Component
public class AuthUtil {

    @Autowired
    UserRepository userRepository;

    public UserDetailsImpl currentPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserDetailsImpl principal)) {
            throw new UsernameNotFoundException("No authenticated user found");
        }
        return principal;
    }

    public String loggedInEmail() {
        return currentPrincipal().getEmail();
    }

    public Long loggedInUserId() {
        return currentPrincipal().getId();
    }

    public String loggedInUserPublicId() {
        return currentPrincipal().getPublicId();
    }

    public Long loggedInStoreDbId() {
        return currentPrincipal().getStoreDbId();
    }

    public String loggedInStorePublicId() {
        return currentPrincipal().getStorePublicId();
    }

    public User loggedInUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return userRepository.findByUserName(authentication.getName())
                .orElseThrow(() -> new UsernameNotFoundException("User Not Found with username: " + authentication.getName()));
    }

    public boolean hasRole(AppRole role) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getAuthorities() == null) {
            return false;
        }
        String required = role.name();
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            if (required.equals(authority.getAuthority())) {
                return true;
            }
        }
        return false;
    }

    public boolean isAdmin() {
        return hasRole(AppRole.ROLE_ADMIN);
    }

    public boolean isSeller() {
        return hasRole(AppRole.ROLE_SELLER);
    }

    public boolean isCustomerOnly() {
        return hasRole(AppRole.ROLE_USER) && !hasRole(AppRole.ROLE_ADMIN) && !hasRole(AppRole.ROLE_SELLER);
    }
}
