package com.ecommerce.project.controller;

import com.ecommerce.project.model.Notification;
import com.ecommerce.project.service.NotificationService;
import com.ecommerce.project.util.AuthUtil;
import com.ecommerce.project.util.StrictJsonParser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationV1Controller {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private AuthUtil authUtil;

    @GetMapping
    public ResponseEntity<Map<String, Object>> listMyNotifications() {
        Long userId = authUtil.loggedInUserId();
        List<Map<String, Object>> items = notificationService.getUserNotifications(userId).stream()
                .map(this::toDto)
                .toList();
        long unread = notificationService.getUnreadCount(userId);
        return ResponseEntity.ok(Map.of(
                "data", items,
                "meta", Map.of("unreadCount", unread)
        ));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<Map<String, Object>> markRead(@PathVariable Long id) {
        notificationService.markAsRead(id, authUtil.loggedInUserId());
        return ResponseEntity.ok(Map.of("data", Map.of("id", id, "read", true)));
    }

    @PostMapping("/read-all")
    public ResponseEntity<Map<String, Object>> markAllRead() {
        notificationService.markAllAsRead(authUtil.loggedInUserId());
        return ResponseEntity.ok(Map.of("data", Map.of("readAll", true)));
    }

    private Map<String, Object> toDto(Notification n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.getId());
        m.put("title", n.getTitle());
        m.put("message", n.getMessage());
        m.put("type", n.getType());
        m.put("referenceId", n.getReferenceId());
        m.put("read", n.isReadFlag());
        m.put("createdAt", StrictJsonParser.utcIso(n.getCreatedAt()));
        return m;
    }
}
