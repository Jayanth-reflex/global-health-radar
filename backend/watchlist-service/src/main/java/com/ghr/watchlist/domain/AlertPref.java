package com.ghr.watchlist.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/** Per-user alert preference. v1 supports the in-app channel only. */
@Entity
@Table(schema = "app", name = "alert_pref")
public class AlertPref {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(nullable = false)
    private String channel;

    @Column(nullable = false)
    private boolean enabled;

    protected AlertPref() { }

    public AlertPref(UUID userId, String channel, boolean enabled) {
        this.userId = userId;
        this.channel = channel;
        this.enabled = enabled;
    }

    public UUID getUserId() { return userId; }
    public String getChannel() { return channel; }
    public boolean isEnabled() { return enabled; }

    public void setEnabled(boolean enabled) { this.enabled = enabled; }
}
