package com.ghr.ingestion.repo;

import com.ghr.ingestion.domain.Country;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CountryRepository extends JpaRepository<Country, Long> {
    Optional<Country> findByIso3(String iso3);
}
