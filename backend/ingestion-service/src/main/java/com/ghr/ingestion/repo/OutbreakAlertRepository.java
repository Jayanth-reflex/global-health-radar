package com.ghr.ingestion.repo;

import com.ghr.ingestion.domain.OutbreakAlert;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OutbreakAlertRepository extends JpaRepository<OutbreakAlert, Long> {
    Optional<OutbreakAlert> findByDonId(String donId);
}
