package com.ghr.watchlist.service;

import com.ghr.watchlist.domain.AlertPref;
import com.ghr.watchlist.repo.AlertPrefRepository;
import com.ghr.watchlist.web.dto.AlertPrefDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AlertPrefService {

    private static final String DEFAULT_CHANNEL = "in_app";

    private final AlertPrefRepository repository;

    public AlertPrefService(AlertPrefRepository repository) {
        this.repository = repository;
    }

    /** Returns the user's preference, or the default (in-app, enabled) when none is stored yet. */
    public AlertPrefDto get(UUID userId) {
        return repository.findById(userId)
                .map(p -> new AlertPrefDto(p.getChannel(), p.isEnabled()))
                .orElse(new AlertPrefDto(DEFAULT_CHANNEL, true));
    }

    @Transactional
    public AlertPrefDto update(UUID userId, boolean enabled) {
        AlertPref pref = repository.findById(userId)
                .map(existing -> { existing.setEnabled(enabled); return existing; })
                .orElseGet(() -> new AlertPref(userId, DEFAULT_CHANNEL, enabled));
        AlertPref saved = repository.save(pref);
        return new AlertPrefDto(saved.getChannel(), saved.isEnabled());
    }
}
