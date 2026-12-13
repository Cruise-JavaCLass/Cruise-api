package com.cruise.gateway.controller;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Map;

/**
 * Proxies downstream service OpenAPI JSON specs so the gateway /docs UI
 * can display all microservice contracts from a single Swagger dropdown.
 */
@Hidden
@RestController
public class OpenApiAggregationController {

    private final RestClient restClient;
    private final Map<String, String> serviceBaseUrls;

    @Autowired
    public OpenApiAggregationController(
            @Value("${cruise.services.auth-url:http://localhost:8081}") String authUrl,
            @Value("${cruise.services.itinerary-url:http://localhost:8082}") String itineraryUrl,
            @Value("${cruise.services.activity-url:http://localhost:8083}") String activityUrl,
            @Value("${cruise.services.pos-url:http://localhost:8084}") String posUrl) {
        this(buildRestClient(), Map.of(
                "auth", authUrl,
                "itinerary", itineraryUrl,
                "activity", activityUrl,
                "pos", posUrl));
    }

    OpenApiAggregationController(RestClient restClient, Map<String, String> serviceBaseUrls) {
        this.restClient = restClient;
        this.serviceBaseUrls = Map.copyOf(serviceBaseUrls);
    }

    private static RestClient buildRestClient() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(1));
        requestFactory.setReadTimeout(Duration.ofSeconds(3));
        return RestClient.builder().requestFactory(requestFactory).build();
    }

    @GetMapping(value = "/v3/api-docs/service/{serviceName}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> getServiceOpenApiSpec(@PathVariable String serviceName) {
        String baseUrl = serviceBaseUrls.get(serviceName.toLowerCase());
        if (baseUrl == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body("{\"error\":\"Unknown service: " + serviceName + "\"}");
        }

        String normalizedBase = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        try {
            String specJson = restClient.get()
                    .uri(normalizedBase + "/v3/api-docs")
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(String.class);

            if (specJson == null || specJson.isBlank()) {
                return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":\"Empty OpenAPI spec from " + serviceName + "\"}");
            }
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(specJson);
        } catch (RestClientException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body("{\"error\":\"Service unavailable: " + serviceName + "\"}");
        }
    }
}
