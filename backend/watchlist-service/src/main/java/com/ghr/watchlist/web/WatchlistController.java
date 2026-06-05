package com.ghr.watchlist.web;

import com.ghr.watchlist.service.WatchlistService;
import com.ghr.watchlist.web.dto.CreateWatchlistRequest;
import com.ghr.watchlist.web.dto.WatchlistItemDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** User watchlist API. Every operation is scoped to the authenticated user's JWT {@code sub}. */
@RestController
@RequestMapping("/api/v1/me/watchlist")
public class WatchlistController {

    private final WatchlistService watchlistService;

    public WatchlistController(WatchlistService watchlistService) {
        this.watchlistService = watchlistService;
    }

    @GetMapping
    public List<WatchlistItemDto> list(@AuthenticationPrincipal Jwt jwt) {
        return watchlistService.list(userId(jwt));
    }

    @PostMapping
    public WatchlistItemDto add(@AuthenticationPrincipal Jwt jwt,
                                @Valid @RequestBody CreateWatchlistRequest request) {
        return watchlistService.add(userId(jwt), request.targetType(), request.targetRef());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        watchlistService.delete(userId(jwt), id);
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
