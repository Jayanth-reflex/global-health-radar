package com.ghr.ingestion.source.whodon;

import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/** Parses the WHO DON OData/JSON payload into normalized alert DTOs. */
@Component
public class WhoDonMapper {

    private final ObjectMapper objectMapper;

    public WhoDonMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public record AlertDto(String donId, String title, String summary, String url, OffsetDateTime publishedAt) { }

    public List<AlertDto> parse(String json) {
        List<AlertDto> out = new ArrayList<>();
        if (json == null || json.isBlank()) {
            return out;
        }
        JsonNode root = objectMapper.readTree(json);
        JsonNode items = root.has("value") ? root.get("value") : root;
        if (items == null || !items.isArray()) {
            return out;
        }
        for (JsonNode n : items) {
            String donId = firstText(n, "DonId", "Id", "UrlName");
            if (donId == null || donId.isBlank()) {
                continue;
            }
            String title = firstText(n, "Title");
            out.add(new AlertDto(
                    donId,
                    title != null ? title : "(untitled)",
                    firstText(n, "Summary"),
                    firstText(n, "UrlName"),
                    parseDate(firstText(n, "PublicationDate"))));
        }
        return out;
    }

    private static String firstText(JsonNode node, String... fields) {
        for (String f : fields) {
            JsonNode v = node.get(f);
            if (v != null && !v.isNull()) {
                return v.asText();
            }
        }
        return null;
    }

    private static OffsetDateTime parseDate(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(s);
        } catch (RuntimeException e) {
            try {
                return Instant.parse(s).atOffset(ZoneOffset.UTC);
            } catch (RuntimeException e2) {
                return null;
            }
        }
    }
}
