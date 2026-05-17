package com.nutriplan.foodsearch.client;

import com.nutriplan.foodsearch.model.UsdaSearchResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.Map;

/**
 * HTTP client for the USDA FoodData Central API.
 *
 * <p>Accepts {@code RestClient.Builder} rather than a fully-built {@code RestClient}.
 * Spring Boot auto-configures a {@code RestClient.Builder} bean in every context,
 * including the {@code @RestClientTest} slice, and {@code MockRestServiceServer}
 * binds to that builder automatically — so no extra config class is needed in
 * production or in tests.
 */
@Slf4j
@Component
public class UsdaApiClient {

    @Value("${usda.api.base-url}")
    private String baseUrl;

    @Value("${usda.api.key}")
    private String apiKey;

    @Value("${usda.api.page-size}")
    private int pageSize;

    private final RestClient restClient;

    public UsdaApiClient(RestClient.Builder restClientBuilder,
                         @Value("${usda.api.base-url}") String baseUrl,
                         @Value("${usda.api.key}")      String apiKey,
                         @Value("${usda.api.page-size}") int pageSize) {
        this.baseUrl    = baseUrl;
        this.apiKey     = apiKey;
        this.pageSize   = pageSize;
        this.restClient = restClientBuilder.build();
        log.info("UsdaApiClient baseUrl='{}'", baseUrl);  // ← add this
    }

    public UsdaSearchResponse search(String query) {
        log.debug("Calling USDA API for query: {}", query);

        return restClient.post()
                .uri(UriComponentsBuilder
                        .fromUriString(baseUrl + "/foods/search")
                        .queryParam("api_key", apiKey)
                        .toUriString())
                .header("Content-Type", "application/json")
                .body(Map.of(
                        "query",     query,
                        "dataType",  List.of("SR Legacy", "Foundation"),
                        "pageSize",  pageSize,
                        "sortBy",    "dataType.keyword",
                        "sortOrder", "asc"
                ))
                .retrieve()
                .body(UsdaSearchResponse.class);
    }
}