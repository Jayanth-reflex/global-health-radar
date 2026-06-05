package com.ghr.ingestion.repo;

import com.ghr.ingestion.domain.JobRun;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobRunRepository extends JpaRepository<JobRun, Long> {
}
