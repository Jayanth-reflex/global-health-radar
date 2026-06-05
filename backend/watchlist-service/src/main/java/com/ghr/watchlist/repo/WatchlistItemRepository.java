package com.ghr.watchlist.repo;

import com.ghr.watchlist.domain.WatchlistItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WatchlistItemRepository extends JpaRepository<WatchlistItem, Long> {

    List<WatchlistItem> findByUserIdOrderByCreatedAtDesc(UUID userId);

    Optional<WatchlistItem> findByUserIdAndTargetTypeAndTargetRef(UUID userId, String targetType, String targetRef);

    /** Scoped delete — returns the number of rows removed (0 if the item is not the caller's). */
    long deleteByIdAndUserId(Long id, UUID userId);
}
