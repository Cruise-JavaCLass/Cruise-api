package com.cruise.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("CruiseOpenApiAutoConfiguration Tests")
class CruiseOpenApiAutoConfigurationTest {

    @Test
    @DisplayName("Creates OpenAPI bean with bearerAuth JWT scheme and relative server URL")
    void createsOpenApiWithBearerAuth() {
        CruiseOpenApiAutoConfiguration config = new CruiseOpenApiAutoConfiguration();

        OpenAPI openApi = config.cruiseOpenApi("cruise-auth-service", "Auth API");

        assertThat(openApi.getInfo().getTitle()).isEqualTo("cruise-auth-service");
        assertThat(openApi.getInfo().getDescription()).isEqualTo("Auth API");
        assertThat(openApi.getServers()).extracting("url").containsExactly("/");
        assertThat(openApi.getSecurity()).isNotEmpty();
        SecurityScheme scheme = openApi.getComponents().getSecuritySchemes().get("bearerAuth");
        assertThat(scheme).isNotNull();
        assertThat(scheme.getType()).isEqualTo(SecurityScheme.Type.HTTP);
        assertThat(scheme.getScheme()).isEqualTo("bearer");
        assertThat(scheme.getBearerFormat()).isEqualTo("JWT");
    }
}
