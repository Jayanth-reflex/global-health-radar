package com.ghr.watchlist.web.dto;

/** A watchlist entry as returned to the owning user. */
public record WatchlistItemDto(Long id, String targetType, String targetRef) { }
