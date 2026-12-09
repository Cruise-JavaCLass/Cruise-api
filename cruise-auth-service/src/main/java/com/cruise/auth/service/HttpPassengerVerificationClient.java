package com.cruise.auth.service;

import com.cruise.auth.dto.VerifiedPassengerDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;

@Component
public class HttpPassengerVerificationClient implements PassengerVerificationClient {

    private final RestClient client;
    private final URI endpoint;

    public HttpPassengerVerificationClient(
            @Value("${cruise.activity.base-url:http://localhost:8083}") String activityBaseUrl
    ) {
        this.endpoint = URI.create(activityBaseUrl.replaceAll("/+$", "") + "/api/activities/passengers/verify");
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2)).build());
        factory.setReadTimeout(Duration.ofSeconds(3));
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    @Override
    public Optional<VerifiedPassengerDto> verify(String cabinNumber, String verification) {
        try {
            Map<?, ?> response = client.post()
                    .uri(endpoint)
                    .body(Map.of("cabinNumber", cabinNumber, "verification", verification))
                    .retrieve()
                    .body(Map.class);
            if (response == null || !Boolean.TRUE.equals(response.get("success"))) {
                return Optional.empty();
            }
            Object dataObj = response.get("data");
            if (!(dataObj instanceof Map<?, ?> data)) {
                return Optional.empty();
            }
            Object idObj = data.get("id");
            if (!(idObj instanceof Number idNum)) {
                return Optional.empty();
            }
            Long tourId = data.get("tourId") instanceof Number t ? t.longValue() : 1L;
            return Optional.of(new VerifiedPassengerDto(
                    idNum.longValue(),
                    tourId,
                    asString(data.get("fullName")),
                    asString(data.get("email")),
                    asString(data.get("phoneNumber")),
                    asString(data.get("cabinNumber")),
                    asString(data.get("rfidTag")),
                    asString(data.get("qrCode")),
                    asString(data.get("tourPackage")),
                    asString(data.get("bleZone")),
                    asString(data.get("checkInStatus"))
            ));
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 401 || ex.getStatusCode().value() == 404 || ex.getStatusCode().value() == 400) {
                return Optional.empty();
            }
            throw new IllegalStateException("Passenger verification service error", ex);
        } catch (RestClientException ex) {
            throw new IllegalStateException("Passenger verification service unavailable", ex);
        }
    }

    private String asString(Object val) {
        return val == null ? null : val.toString();
    }
}
