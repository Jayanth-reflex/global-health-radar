package com.ghr.tracker.repo;

import com.ghr.tracker.web.dto.MapCellDto;
import com.ghr.tracker.web.dto.TrendPointDto;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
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

    // country = the given ISO3, or the global series (null country_id) when :iso3 is null.
    private static final String TRENDS_SQL = """
            select m.metric_date, m.value, m.per_capita
            from epi.metric m
            join epi.disease d on d.id = m.disease_id
            left join epi.country c on c.id = m.country_id
            where d.slug = :slug
              and m.metric_type = :metric
              and m.metric_date between :from and :to
              and ( ((:iso3)::text is null and m.country_id is null) or c.iso3 = :iso3 )
            order by m.metric_date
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

    /**
     * Time-series of {@code metric} for {@code diseaseSlug} between {@code from} and {@code to}
     * (inclusive), ordered by date. When {@code iso3} is null the global series is returned.
     */
    public List<TrendPointDto> findTrends(String diseaseSlug, String metric, String iso3,
                                          LocalDate from, LocalDate to) {
        return jdbc.sql(TRENDS_SQL)
                .param("slug", diseaseSlug)
                .param("metric", metric)
                .param("iso3", iso3)
                .param("from", from)
                .param("to", to)
                .query((rs, n) -> new TrendPointDto(
                        rs.getObject("metric_date", LocalDate.class),
                        (Double) rs.getObject("value"),
                        (Double) rs.getObject("per_capita")))
                .list();
    }
}
