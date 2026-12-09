package com.cruise.gateway.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClient;

import java.util.Map;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("OpenApiAggregationController Tests")
class OpenApiAggregationControllerTest {

    @Test
    @DisplayName("GET /v3/api-docs/service/auth proxies downstream OpenAPI JSON")
    void proxiesDownstreamSpec() throws Exception {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://auth.local:8081/v3/api-docs"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"openapi\":\"3.1.0\",\"info\":{\"title\":\"cruise-auth-service\"}}", MediaType.APPLICATION_JSON));

        OpenApiAggregationController controller = new OpenApiAggregationController(
                builder.build(),
                Map.of("auth", "http://auth.local:8081"));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(get("/v3/api-docs/service/auth"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.info.title").value("cruise-auth-service"));

        server.verify();
    }

    @Test
    @DisplayName("GET /v3/api-docs/service/unknown returns 404")
    void returnsNotFoundForUnknownService() throws Exception {
        OpenApiAggregationController controller = new OpenApiAggregationController(
                RestClient.builder().build(),
                Map.of("auth", "http://auth.local:8081"));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(get("/v3/api-docs/service/unknown"))
                .andExpect(status().is(HttpStatus.NOT_FOUND.value()))
                .andExpect(jsonPath("$.error").value("Unknown service: unknown"));
    }

    @Test
    @DisplayName("GET /v3/api-docs/service/auth returns 503 when downstream fails")
    void returnsServiceUnavailableWhenDownstreamFails() throws Exception {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://auth.local:8081/v3/api-docs"))
                .andRespond(withServerError());

        OpenApiAggregationController controller = new OpenApiAggregationController(
                builder.build(),
                Map.of("auth", "http://auth.local:8081"));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(get("/v3/api-docs/service/auth"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("Service unavailable: auth"));

        server.verify();
    }
}
