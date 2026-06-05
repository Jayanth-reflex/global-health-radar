package com.ghr.ingestion.source.whodon;

import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

/** Declarative HTTP client for the WHO Disease Outbreak News OData/JSON feed. */
@HttpExchange
public interface WhoDonClient {

    @GetExchange("/api/news/diseaseoutbreaknews")
    String fetchDiseaseOutbreakNews();
}
