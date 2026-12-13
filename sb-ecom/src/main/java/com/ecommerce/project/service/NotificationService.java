package com.ecommerce.project.service;

import com.ecommerce.project.config.AppClock;
import com.ecommerce.project.exceptions.V1ApiException;
import com.ecommerce.project.model.Notification;
import com.ecommerce.project.repositories.NotificationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private AppClock appClock;

    public void notifyUser(Long userId, String title, String message, String type, String referenceId) {
        if (userId == null) return;
        Notification n = new Notification();
        n.setRecipientUserId(userId);
        n.setTitle(title);
        n.setMessage(message);
        n.setType(type);
        n.setReferenceId(referenceId);
        n.setReadFlag(false);
        n.setCreatedAt(appClock.now());
        notificationRepository.save(n);
    }

    @Transactional(readOnly = true)
    public List<Notification> getUserNotifications(Long userId) {
        return notificationRepository.findTop30ByRecipientUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByRecipientUserIdAndReadFlagFalse(userId);
    }

    @Transactional
    public void markAsRead(Long notificationId, Long userId) {
        Notification n = notificationRepository.findByIdAndRecipientUserId(notificationId, userId)
                .orElseThrow(() -> new V1ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Notification not found."));
        n.setReadFlag(true);
        notificationRepository.save(n);
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> list = notificationRepository.findTop30ByRecipientUserIdOrderByCreatedAtDesc(userId);
        list.forEach(n -> n.setReadFlag(true));
        notificationRepository.saveAll(list);
    }
}
