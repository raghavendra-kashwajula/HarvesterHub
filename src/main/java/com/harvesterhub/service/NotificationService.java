package com.harvesterhub.service;

import com.harvesterhub.entity.Notification;
import com.harvesterhub.entity.User;
import com.harvesterhub.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void send(User recipient, Long businessId, String category, String title, String message, String linkUrl) {
        if (recipient == null) return;
        Notification n = new Notification();
        n.setRecipientUser(recipient);
        n.setBusinessId(businessId);
        n.setCategory(category);
        n.setTitle(title);
        n.setMessage(message);
        n.setLinkUrl(linkUrl);
        n.setRead(false);
        notificationRepository.save(n);
    }

    public List<Notification> listForUser(Long userId) {
        return notificationRepository.findTop50ByRecipientUserIdOrderByCreatedAtDesc(userId);
    }

    public long unreadCount(Long userId) {
        return notificationRepository.countByRecipientUserIdAndReadFalse(userId);
    }

    @Transactional
    public void markRead(Long notificationId, Long userId) {
        notificationRepository.findByIdAndRecipientUserId(notificationId, userId).ifPresent(n -> {
            n.setRead(true);
            notificationRepository.save(n);
        });
    }

    @Transactional
    public void markAllRead(Long userId) {
        List<Notification> items = notificationRepository.findTop50ByRecipientUserIdOrderByCreatedAtDesc(userId);
        for (Notification n : items) {
            if (!n.isRead()) {
                n.setRead(true);
                notificationRepository.save(n);
            }
        }
    }
}
