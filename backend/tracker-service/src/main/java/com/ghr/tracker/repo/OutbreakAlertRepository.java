package com.ghr.tracker.repo;

import com.ghr.tracker.domain.OutbreakAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Outbreak feed access. Optional filters are applied as JPA {@link org.springframework.data.jpa.domain.Specification}
 * predicates (only for non-null filters) — this avoids Postgres "could not determine data type of
 * parameter" failures that arise from {@code :p is null} JPQL with untyped null binds.
 */
public interface OutbreakAlertRepository
        extends JpaRepository<OutbreakAlert, Long>, JpaSpecificationExecutor<OutbreakAlert> { }
