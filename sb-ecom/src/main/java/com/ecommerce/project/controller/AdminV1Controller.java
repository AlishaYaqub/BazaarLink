package com.ecommerce.project.controller;

import com.ecommerce.project.exceptions.V1ApiException;
import com.ecommerce.project.model.AuditLog;
import com.ecommerce.project.model.Payment;
import com.ecommerce.project.model.User;
import com.ecommerce.project.payload.UserDTO;
import com.ecommerce.project.repositories.PaymentRepository;
import com.ecommerce.project.repositories.UserRepository;
import com.ecommerce.project.security.request.SignupRequest;
import com.ecommerce.project.service.AuditService;
import com.ecommerce.project.service.AuthService;
import com.ecommerce.project.util.AuthUtil;
import com.ecommerce.project.util.StrictJsonParser;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminV1Controller {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private AuditService auditService;

    @Autowired
    private AuthService authService;

    @Autowired
    private AuthUtil authUtil;

    @GetMapping("/users")
    public ResponseEntity<Map<String, Object>> listUsers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "25") int pageSize) {
        Page<User> users = userRepository.findAll(PageRequest.of(
                Math.max(0, page - 1),
                Math.min(100, Math.max(1, pageSize)),
                Sort.by("userId").descending()));

        List<UserDTO> data = users.getContent().stream().map(u -> new UserDTO(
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
        )).toList();

        return ResponseEntity.ok(Map.of(
                "data", data,
                "meta", Map.of(
                        "page", page,
                        "pageSize", users.getSize(),
                        "totalItems", users.getTotalElements(),
                        "totalPages", users.getTotalPages()
                )
        ));
    }

    @PatchMapping("/users/{userId}/status")
    public ResponseEntity<Map<String, Object>> toggleUserStatus(
            @PathVariable Long userId,
            @RequestBody Map<String, Object> body) {
        if (authUtil.loggedInUserId().equals(userId)) {
            throw new V1ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "Administrators cannot deactivate their own account.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));
        boolean active = body.get("active") instanceof Boolean b ? b : !user.isActive();
        user.setActive(active);
        if (user.getSellerStore() != null) {
            user.getSellerStore().setActive(active);
        }
        userRepository.save(user);
        auditService.record("ADMIN_USER_STATUS_CHANGED", "USER", user.getPublicId(), "SUCCESS", "active=" + active);
        return ResponseEntity.ok(Map.of("data", Map.of("userId", userId, "publicId", user.getPublicId(), "active", active)));
    }

    @PostMapping("/sellers")
    public ResponseEntity<?> createSellerByAdmin(@Valid @RequestBody SignupRequest request) {
        request.setRole(Set.of("seller"));
        return authService.register(request);
    }

    @GetMapping("/payments")
    public ResponseEntity<Map<String, Object>> listPayments() {
        List<Map<String, Object>> list = paymentRepository.findAll(Sort.by("paymentId").descending())
                .stream()
                .map(p -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("paymentId", p.getPaymentId());
                    m.put("orderId", p.getOrder().getPublicId());
                    m.put("customerId", p.getOrder().getCustomerPublicId());
                    m.put("method", p.getMethod().name());
                    m.put("status", p.getStatus().name());
                    m.put("amount", StrictJsonParser.moneyString(p.getAmount()));
                    m.put("currency", p.getCurrency());
                    m.put("provider", p.getProvider());
                    m.put("gatewayReference", p.getGatewayReference());
                    m.put("updatedAt", StrictJsonParser.utcIso(p.getUpdatedAt()));
                    return m;
                }).toList();
        return ResponseEntity.ok(Map.of("data", list));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<Map<String, Object>> listAuditLogs(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int pageSize) {
        Page<AuditLog> logs = auditService.listLogs(PageRequest.of(
                Math.max(0, page - 1),
                Math.min(100, Math.max(1, pageSize))
        ));
        List<Map<String, Object>> items = logs.getContent().stream().map(a -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("requestId", a.getRequestId());
            m.put("actorUsername", a.getActorUsername());
            m.put("actorRole", a.getActorRole());
            m.put("action", a.getAction());
            m.put("targetType", a.getTargetType());
            m.put("targetId", a.getTargetId());
            m.put("outcome", a.getOutcome());
            m.put("details", a.getDetails());
            m.put("createdAt", StrictJsonParser.utcIso(a.getCreatedAt()));
            return m;
        }).toList();
        return ResponseEntity.ok(Map.of(
                "data", items,
                "meta", Map.of(
                        "page", page,
                        "pageSize", logs.getSize(),
                        "totalItems", logs.getTotalElements(),
                        "totalPages", logs.getTotalPages()
                )
        ));
    }
}
