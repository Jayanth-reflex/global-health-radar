package com.ghr.watchlist.web.dto;

import java.time.OffsetDateTime;

/** A user's in-app notification. */
public record NotificationDto(Long id, String type, String title, String body, String link,
                              boolean read, OffsetDateTime createdAt) { }
