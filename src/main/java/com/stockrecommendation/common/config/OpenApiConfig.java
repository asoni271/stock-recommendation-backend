package com.stockrecommendation.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI / Swagger specification configuration for the Stock Recommendation Platform.
 */
@Configuration
public class OpenApiConfig {

    public static final String BEARER_AUTH_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI stockRecommendationOpenApi(
            @Value("${spring.application.name:stock-recommendation-backend}") String applicationName
    ) {
        return new OpenAPI()
                .info(new Info()
                        .title("Stock Recommendation Platform API")
                        .description("RESTFul backend APIs for stock discovery, market data, watchlist, portfolios, and personalized stock recommendations.")
                        .version("v1.0.0")
                        .contact(new Contact()
                                .name("Stock Recommendation Platform Team")
                                .email("support@stockrecommendation.com"))
                        .license(new License()
                                .name("Proprietary")))
                .servers(List.of(
                        new Server().url("/").description("Current Environment")
                ))
                .components(new Components()
                        .addSecuritySchemes(BEARER_AUTH_SCHEME, new SecurityScheme()
                                .name(BEARER_AUTH_SCHEME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Provide a valid JWT access token")));
    }
}
