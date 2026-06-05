package com.ghr.watchlist.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.util.UUID;

/** A user's watched disease or country. Scoped by {@code userId} (Supabase JWT sub). */
@Entity
@Table(schema = "app", name = "watchlist_item")
public class WatchlistItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "target_type", nullable = false)
    private String targetType;

    @Column(name = "target_ref", nullable = false)
    private String targetRef;

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected WatchlistItem() { }

    public WatchlistItem(UUID userId, String targetType, String targetRef) {
        this.userId = userId;
        this.targetType = targetType;
        this.targetRef = targetRef;
    }

    public Long getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getTargetType() { return targetType; }
    public String getTargetRef() { return targetRef; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
