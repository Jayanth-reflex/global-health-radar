package com.ghr.ingestion.source.flunet;

import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

/** Declarative HTTP client for the WHO FluNet CSV export. */
@HttpExchange
public interface FluNetClient {

    @GetExchange(accept = "text/csv")
    String fetchFluNet();
}
