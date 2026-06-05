package com.ghr.ingestion.source.flunet;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
class FluNetClientConfig {

    // The full FluNet CSV export URL is configured per environment (the WHO GISRS/xMart export link).
    @Bean
    FluNetClient fluNetClient(@Value("${ghr.flunet.url:https://www.who.int/teams/global-influenza-programme/flunet/flunet.csv}") String url) {
        RestClient restClient = RestClient.builder().baseUrl(url).build();
        HttpServiceProxyFactory factory =
                HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient)).build();
        return factory.createClient(FluNetClient.class);
    }
}
