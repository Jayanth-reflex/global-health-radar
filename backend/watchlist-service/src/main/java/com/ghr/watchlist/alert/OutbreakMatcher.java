package com.ghr.watchlist.alert;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Array;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Matches an outbreak alert to watchlists and writes per-user notifications. Reads the durable
 * {@code outbreaks.outbreak_alert} row (read-only) by don_id, finds users watching the alert's
 * disease or any affected country, and inserts notifications idempotently (unique on
 * {@code user_id, outbreak_alert_id}, so re-processing the same event never duplicates).
 */
@Component
public class OutbreakMatcher {

    private final JdbcClient jdbc;

    public OutbreakMatcher(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** @return number of notifications newly created. */
    @Transactional
    public int match(String donId) {
        Optional<Alert> found = jdbc.sql(
                        "select id, disease_slug, country_codes, title from outbreaks.outbreak_alert where don_id = :d")
                .param("d", donId)
                .query((rs, n) -> new Alert(
                        rs.getLong("id"),
                        rs.getString("disease_slug"),
                        toList(rs.getArray("country_codes")),
                        rs.getString("title")))
                .optional();
        if (found.isEmpty()) {
            return 0;
        }
        Alert alert = found.get();

        Set<UUID> users = new LinkedHashSet<>();
        if (alert.diseaseSlug() != null) {
            users.addAll(findUsers("disease", List.of(alert.diseaseSlug())));
        }
        if (!alert.countryCodes().isEmpty()) {
            users.addAll(findUsers("country", alert.countryCodes()));
        }

        int created = 0;
        for (UUID user : users) {
            created += jdbc.sql("""
                    insert into app.notification(user_id, type, title, body, link, outbreak_alert_id, read)
                    values (:u, 'outbreak.matched', :t, :b, null, :a, false)
                    on conflict (user_id, outbreak_alert_id) do nothing
                    """)
                    .param("u", user)
                    .param("t", alert.title())
                    .param("b", "New outbreak alert: " + alert.title())
                    .param("a", alert.id())
                    .update();
        }
        return created;
    }

    private List<UUID> findUsers(String targetType, List<String> refs) {
        return jdbc.sql("select user_id from app.watchlist_item "
                        + "where target_type = :type and target_ref in (:refs)")
                .param("type", targetType)
                .param("refs", refs)
                .query(String.class)
                .list()
                .stream().map(UUID::fromString).toList();
    }

    private static List<String> toList(Array array) throws SQLException {
        if (array == null) {
            return List.of();
        }
        return Arrays.asList((String[]) array.getArray());
    }

    private record Alert(long id, String diseaseSlug, List<String> countryCodes, String title) { }
}
