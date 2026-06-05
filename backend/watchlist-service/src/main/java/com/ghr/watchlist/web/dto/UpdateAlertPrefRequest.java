package com.ghr.watchlist.web.dto;

/** Update a user's alert preference (v1: toggle the in-app channel). */
public record UpdateAlertPrefRequest(boolean enabled) { }
