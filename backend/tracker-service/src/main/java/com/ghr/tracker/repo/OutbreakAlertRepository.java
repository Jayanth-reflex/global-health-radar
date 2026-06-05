package com.ghr.tracker.repo;

import com.ghr.tracker.domain.OutbreakAlert;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutbreakAlertRepository extends JpaRepository<OutbreakAlert, Long> { }
