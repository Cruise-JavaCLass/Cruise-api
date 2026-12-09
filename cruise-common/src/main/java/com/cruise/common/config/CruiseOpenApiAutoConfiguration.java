package com.cruise.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

import java.util.List;

/**
 * Shared OpenAPI / Swagger UI auto-configuration for all Cruise microservices.
 * Configures Bearer JWT authorization and a relative root server URL.
 */
@AutoConfiguration
@ConditionalOnClass(OpenAPI.class)
public class CruiseOpenApiAutoConfiguration {

    private static final String BEARER_SCHEME_NAME = "bearerAuth";

    @Bean
    @ConditionalOnMissingBean(OpenAPI.class)
    public OpenAPI cruiseOpenApi(
            @Value("${spring.application.name:cruise-api}") String applicationName,
            @Value("${cruise.openapi.description:Cruise Management System REST API — Use /api/auth/login to obtain a JWT and click Authorize.}") String description) {
        return new OpenAPI()
                .info(new Info()
                        .title(applicationName)
                        .version("1.0.0")
                        .description(description))
                .servers(List.of(new Server().url("/").description("Current Service Origin")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(BEARER_SCHEME_NAME, new SecurityScheme()
                                .name(BEARER_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Paste JWT access token from /api/auth/login or /api/auth/passenger-login")));
    }
}
