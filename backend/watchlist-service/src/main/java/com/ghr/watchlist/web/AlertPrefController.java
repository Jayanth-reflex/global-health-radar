package com.ghr.watchlist.web;

import com.ghr.watchlist.service.AlertPrefService;
import com.ghr.watchlist.web.dto.AlertPrefDto;
import com.ghr.watchlist.web.dto.UpdateAlertPrefRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Alert-preference API, scoped to the authenticated user's JWT {@code sub}. */
@RestController
@RequestMapping("/api/v1/me/alert-prefs")
public class AlertPrefController {

    private final AlertPrefService alertPrefService;

    public AlertPrefController(AlertPrefService alertPrefService) {
        this.alertPrefService = alertPrefService;
    }

    @GetMapping
    public AlertPrefDto get(@AuthenticationPrincipal Jwt jwt) {
        return alertPrefService.get(userId(jwt));
    }

    @PutMapping
    public AlertPrefDto update(@AuthenticationPrincipal Jwt jwt,
                               @RequestBody UpdateAlertPrefRequest request) {
        return alertPrefService.update(userId(jwt), request.enabled());
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
