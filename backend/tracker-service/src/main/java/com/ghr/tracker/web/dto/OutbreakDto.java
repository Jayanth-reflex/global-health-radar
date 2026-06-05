package com.ghr.tracker.web.dto;

import java.time.OffsetDateTime;

/** Public outbreak-alert representation (WHO Disease Outbreak News). */
public record OutbreakDto(Long id, String donId, String title, String summary,
                          String diseaseSlug, String whoRegion, String url,
                          OffsetDateTime publishedAt) { }
