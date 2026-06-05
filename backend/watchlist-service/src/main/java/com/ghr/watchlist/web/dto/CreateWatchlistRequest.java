package com.ghr.watchlist.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Request to add a watchlist entry. {@code targetType} is a hard enum; {@code targetRef} is a
 *  disease slug or ISO3 code. */
public record CreateWatchlistRequest(
        @NotBlank @Pattern(regexp = "disease|country") String targetType,
        @NotBlank String targetRef) { }
