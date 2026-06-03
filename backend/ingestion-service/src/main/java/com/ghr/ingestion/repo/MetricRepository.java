package com.ghr.ingestion.repo;

import com.ghr.ingestion.domain.Metric;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

public interface MetricRepository extends JpaRepository<Metric, Long> {

    /**
     * Idempotent upsert keyed on the natural key (uq_metric, NULLS NOT DISTINCT so global
     * rows with a null country_id also dedupe). Re-running ingestion never duplicates.
     */
    @Transactional
    @Modifying
    @Query(value = """
            insert into epi.metric
                (disease_id, country_id, metric_date, metric_type, value, per_capita, source)
            values
                (:diseaseId, :countryId, :metricDate, :metricType, :value, :perCapita, :source)
            on conflict on constraint uq_metric
            do update set value = excluded.value,
                          per_capita = excluded.per_capita,
                          ingested_at = now()
            """, nativeQuery = true)
    void upsert(@Param("diseaseId") Long diseaseId,
                @Param("countryId") Long countryId,
                @Param("metricDate") LocalDate metricDate,
                @Param("metricType") String metricType,
                @Param("value") Double value,
                @Param("perCapita") Double perCapita,
                @Param("source") String source);
}
