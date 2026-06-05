package com.ghr.tracker.repo;

import com.ghr.tracker.web.dto.MapCellDto;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Read access to {@code epi.metric} / {@code epi.metric_latest} via {@link JdbcClient}.
 * The metric tables are aggregate read models, not JPA entities, so map/trend queries use
 * explicit SQL with constructor row mapping into DTOs.
 */
@Repository
public class MetricReadRepository {

    private static final String MAP_SQL = """
            select c.iso3, c.name as country, ml.value, ml.per_capita
            from epi.metric_latest ml
            join epi.disease d on d.id = ml.disease_id
            join epi.country c on c.id = ml.country_id
            where d.slug = :slug and ml.metric_type = :metric
            order by c.iso3
            """;

    private final JdbcClient jdbc;

    public MetricReadRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Latest value of {@code metric} per country for {@code diseaseSlug} (global rows excluded). */
    public List<MapCellDto> findMapCells(String diseaseSlug, String metric) {
        return jdbc.sql(MAP_SQL)
                .param("slug", diseaseSlug)
                .param("metric", metric)
                .query((rs, n) -> new MapCellDto(
                        rs.getString("iso3"),
                        rs.getString("country"),
                        (Double) rs.getObject("value"),
                        (Double) rs.getObject("per_capita")))
                .list();
    }
}
