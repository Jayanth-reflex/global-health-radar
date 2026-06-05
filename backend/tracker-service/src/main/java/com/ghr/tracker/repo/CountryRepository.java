package com.ghr.tracker.repo;

import com.ghr.tracker.domain.Country;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CountryRepository extends JpaRepository<Country, Long> { }
