package com.ghr.watchlist.service;

import com.ghr.common.error.ResourceNotFoundException;
import com.ghr.watchlist.domain.WatchlistItem;
import com.ghr.watchlist.repo.WatchlistItemRepository;
import com.ghr.watchlist.web.dto.WatchlistItemDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class WatchlistService {

    private final WatchlistItemRepository repository;

    public WatchlistService(WatchlistItemRepository repository) {
        this.repository = repository;
    }

    public List<WatchlistItemDto> list(UUID userId) {
        return repository.findByUserIdOrderByCreatedAtDesc(userId).stream().map(WatchlistService::toDto).toList();
    }

    /** Idempotent add: returns the existing entry if the user already watches this target. */
    @Transactional
    public WatchlistItemDto add(UUID userId, String targetType, String targetRef) {
        WatchlistItem item = repository
                .findByUserIdAndTargetTypeAndTargetRef(userId, targetType, targetRef)
                .orElseGet(() -> repository.save(new WatchlistItem(userId, targetType, targetRef)));
        return toDto(item);
    }

    /** Scoped delete: a 404 (not a leak) when the item is missing or belongs to another user. */
    @Transactional
    public void delete(UUID userId, Long id) {
        if (repository.deleteByIdAndUserId(id, userId) == 0) {
            throw new ResourceNotFoundException("Watchlist item not found: " + id);
        }
    }

    private static WatchlistItemDto toDto(WatchlistItem item) {
        return new WatchlistItemDto(item.getId(), item.getTargetType(), item.getTargetRef());
    }
}
