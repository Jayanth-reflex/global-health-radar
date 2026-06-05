package com.ghr.tracker.repo;

import com.ghr.tracker.domain.Disease;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DiseaseRepository extends JpaRepository<Disease, Long> {
    Optional<Disease> findBySlug(String slug);
}
