package com.ghr.ingestion.source.owid;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

/** Declarative HTTP client for Our World in Data grapher CSV endpoints. */
@HttpExchange
public interface OwidClient {

    @GetExchange("/grapher/{slug}.csv")
    String fetchCsv(@PathVariable("slug") String slug);
}
