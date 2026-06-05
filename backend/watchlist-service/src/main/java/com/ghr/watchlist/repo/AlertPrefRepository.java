package com.ghr.watchlist.repo;

import com.ghr.watchlist.domain.AlertPref;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AlertPrefRepository extends JpaRepository<AlertPref, UUID> { }
