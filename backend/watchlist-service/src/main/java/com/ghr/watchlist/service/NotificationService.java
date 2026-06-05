package com.ghr.watchlist.service;

import com.ghr.common.error.ResourceNotFoundException;
import com.ghr.watchlist.domain.Notification;
import com.ghr.watchlist.repo.NotificationRepository;
import com.ghr.watchlist.web.dto.NotificationDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {

    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    public List<NotificationDto> list(UUID userId) {
        return repository.findByUserIdOrderByCreatedAtDesc(userId).stream().map(NotificationService::toDto).toList();
    }

    /** Scoped mark-as-read: 404 (no leak) when the notification is missing or another user's. */
    @Transactional
    public void markRead(UUID userId, Long id) {
        if (repository.markRead(id, userId) == 0) {
            throw new ResourceNotFoundException("Notification not found: " + id);
        }
    }

    private static NotificationDto toDto(Notification n) {
        return new NotificationDto(n.getId(), n.getType(), n.getTitle(), n.getBody(),
                n.getLink(), n.isRead(), n.getCreatedAt());
    }
}
