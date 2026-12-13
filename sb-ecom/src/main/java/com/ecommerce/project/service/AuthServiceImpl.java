package com.ecommerce.project.service;

import com.ecommerce.project.config.AppClock;
import com.ecommerce.project.exceptions.V1ApiException;
import com.ecommerce.project.model.AppRole;
import com.ecommerce.project.model.Role;
import com.ecommerce.project.model.SellerStore;
import com.ecommerce.project.model.User;
import com.ecommerce.project.payload.AuthenticationResult;
import com.ecommerce.project.payload.UserDTO;
import com.ecommerce.project.payload.UserResponse;
import com.ecommerce.project.repositories.RoleRepository;
import com.ecommerce.project.repositories.SellerStoreRepository;
import com.ecommerce.project.repositories.UserRepository;
import com.ecommerce.project.security.jwt.JwtUtils;
import com.ecommerce.project.security.request.LoginRequest;
import com.ecommerce.project.security.request.SignupRequest;
import com.ecommerce.project.security.response.MessageResponse;
import com.ecommerce.project.security.response.UserInfoResponse;
import com.ecommerce.project.security.services.UserDetailsImpl;
import com.ecommerce.project.util.AuthUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
@Transactional
public class AuthServiceImpl implements AuthService {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private SellerStoreRepository sellerStoreRepository;

    @Autowired
    private PasswordEncoder encoder;

    @Autowired
    private IdGeneratorService idGeneratorService;

    @Autowired
    private AuditService auditService;

    @Autowired
    private AppClock appClock;

    @Autowired
    private AuthUtil authUtil;

    @Override
    public AuthenticationResult login(LoginRequest loginRequest) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequest.getUsername(), loginRequest.getPassword())
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);
        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

        String jwtToken = jwtUtils.generateTokenFromUser(userDetails);
        ResponseCookie jwtCookie = jwtUtils.generateJwtCookie(userDetails);

        List<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        UserInfoResponse response = new UserInfoResponse(
                userDetails.getId(),
                userDetails.getPublicId(),
                userDetails.getUsername(),
                userDetails.getFullName(),
                roles,
                userDetails.getEmail(),
                null,
                jwtToken,
                userDetails.getStorePublicId(),
                userDetails.getStoreName()
        );

        userRepository.findById(userDetails.getId()).ifPresent(u -> response.setPhone(u.getPhone()));
        auditService.record("AUTH_LOGIN", "USER", userDetails.getPublicId(), "SUCCESS", "User signed in");

        return new AuthenticationResult(response, jwtCookie);
    }

    @Override
    public ResponseEntity<MessageResponse> register(SignupRequest signUpRequest) {
        if (userRepository.existsByUserName(signUpRequest.getUsername())) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "USERNAME_TAKEN", "Username is already taken.");
        }

        if (userRepository.existsByEmail(signUpRequest.getEmail())) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "EMAIL_IN_USE", "Email is already in use.");
        }

        Set<String> strRoles = signUpRequest.getRole();
        boolean registerSeller = false;

        if (strRoles != null && !strRoles.isEmpty()) {
            for (String role : strRoles) {
                String normalized = role == null ? "" : role.trim().toLowerCase(Locale.ROOT);
                if ("admin".equals(normalized) || "role_admin".equals(normalized)) {
                    auditService.recordNewTx("AUTH_ADMIN_SIGNUP_BLOCKED", "USER", signUpRequest.getUsername(), "DENIED", "Attempted public admin registration");
                    throw new V1ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Administrator accounts cannot be self-registered.");
                }
                if ("seller".equals(normalized) || "role_seller".equals(normalized)) {
                    registerSeller = true;
                } else if (!"user".equals(normalized) && !"customer".equals(normalized) && !"role_user".equals(normalized)) {
                    throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "Unsupported account role: " + role);
                }
            }
        }

        User user = new User(
                signUpRequest.getUsername().trim(),
                signUpRequest.getEmail().trim().toLowerCase(Locale.ROOT),
                encoder.encode(signUpRequest.getPassword())
        );
        user.setPublicId(idGeneratorService.nextUserId());
        user.setFullName(signUpRequest.getFullName() != null && !signUpRequest.getFullName().isBlank()
                ? signUpRequest.getFullName().trim()
                : signUpRequest.getUsername().trim());
        user.setPhone(signUpRequest.getPhone() != null ? signUpRequest.getPhone().trim() : null);
        user.setActive(true);
        user.setCreatedAt(appClock.now());

        Set<Role> roles = new HashSet<>();
        AppRole targetRole = registerSeller ? AppRole.ROLE_SELLER : AppRole.ROLE_USER;
        Role roleEntity = roleRepository.findByRoleName(targetRole)
                .orElseThrow(() -> new IllegalStateException("Role not initialized: " + targetRole));
        roles.add(roleEntity);
        user.setRoles(roles);

        User savedUser = userRepository.save(user);

        if (registerSeller) {
            SellerStore store = new SellerStore();
            store.setPublicId(idGeneratorService.nextStoreId());
            store.setStoreName(signUpRequest.getStoreName() != null && !signUpRequest.getStoreName().isBlank()
                    ? signUpRequest.getStoreName().trim()
                    : savedUser.getUserName() + " Store");
            store.setCity(signUpRequest.getCity() != null && !signUpRequest.getCity().isBlank()
                    ? signUpRequest.getCity().trim() : "Lahore");
            store.setProvince(signUpRequest.getProvince() != null && !signUpRequest.getProvince().isBlank()
                    ? signUpRequest.getProvince().trim() : "Punjab");
            store.setContactPhone(savedUser.getPhone());
            store.setDescription("Verified individual C2C seller on BazaarLink Pakistan.");
            store.setActive(true);
            store.setCreatedAt(appClock.now());
            store.setOwner(savedUser);
            sellerStoreRepository.save(store);
        }

        auditService.record("AUTH_REGISTER", "USER", savedUser.getPublicId(), "SUCCESS",
                registerSeller ? "Registered seller account" : "Registered customer account");

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new MessageResponse(registerSeller
                        ? "Seller account and store registered successfully!"
                        : "User registered successfully!"));
    }

    @Override
    @Transactional(readOnly = true)
    public UserInfoResponse getCurrentUserDetails(Authentication authentication) {
        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
        User user = userRepository.findById(userDetails.getId())
                .orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));

        List<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        return new UserInfoResponse(
                user.getUserId(),
                user.getPublicId(),
                user.getUserName(),
                user.getFullName(),
                roles,
                user.getEmail(),
                user.getPhone(),
                null,
                user.getSellerStore() != null ? user.getSellerStore().getPublicId() : null,
                user.getSellerStore() != null ? user.getSellerStore().getStoreName() : null
        );
    }

    @Override
    public UserInfoResponse updateProfile(Map<String, String> payload) {
        User user = authUtil.loggedInUser();
        if (payload.containsKey("fullName") && payload.get("fullName") != null && !payload.get("fullName").isBlank()) {
            user.setFullName(payload.get("fullName").trim());
        }
        if (payload.containsKey("phone")) {
            user.setPhone(payload.get("phone") != null ? payload.get("phone").trim() : null);
        }
        userRepository.save(user);

        if (user.getSellerStore() != null) {
            SellerStore store = user.getSellerStore();
            if (payload.containsKey("storeName") && payload.get("storeName") != null && !payload.get("storeName").isBlank()) {
                store.setStoreName(payload.get("storeName").trim());
            }
            if (payload.containsKey("city") && payload.get("city") != null && !payload.get("city").isBlank()) {
                store.setCity(payload.get("city").trim());
            }
            if (payload.containsKey("province") && payload.get("province") != null && !payload.get("province").isBlank()) {
                store.setProvince(payload.get("province").trim());
            }
            if (payload.containsKey("description")) {
                store.setDescription(payload.get("description"));
            }
            sellerStoreRepository.save(store);
        }

        auditService.record("PROFILE_UPDATED", "USER", user.getPublicId(), "SUCCESS", "Updated profile settings");

        List<String> roles = user.getRoles().stream().map(r -> r.getRoleName().name()).toList();
        return new UserInfoResponse(
                user.getUserId(),
                user.getPublicId(),
                user.getUserName(),
                user.getFullName(),
                roles,
                user.getEmail(),
                user.getPhone(),
                null,
                user.getSellerStore() != null ? user.getSellerStore().getPublicId() : null,
                user.getSellerStore() != null ? user.getSellerStore().getStoreName() : null
        );
    }

    @Override
    public ResponseCookie logoutUser() {
        return jwtUtils.getCleanJwtCookie();
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getAllSellers(Pageable pageable) {
        Page<User> allUsers = userRepository.findByRoleName(AppRole.ROLE_SELLER, pageable);
        List<UserDTO> userDtos = allUsers.getContent()
                .stream()
                .map(u -> new UserDTO(
                        u.getUserId(),
                        u.getPublicId(),
                        u.getUserName(),
                        u.getFullName(),
                        u.getEmail(),
                        u.getPhone(),
                        u.isActive(),
                        u.getRoles().stream().map(r -> r.getRoleName().name()).toList(),
                        u.getSellerStore() != null ? u.getSellerStore().getPublicId() : null,
                        u.getSellerStore() != null ? u.getSellerStore().getStoreName() : null,
                        u.getSellerStore() != null ? u.getSellerStore().getCity() : null
                ))
                .toList();

        UserResponse response = new UserResponse();
        response.setContent(userDtos);
        response.setPageNumber(allUsers.getNumber());
        response.setPageSize(allUsers.getSize());
        response.setTotalElements(allUsers.getTotalElements());
        response.setTotalPages(allUsers.getTotalPages());
        response.setLastPage(allUsers.isLast());
        return response;
    }
}
