package com.stockrecommendation.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiConfigTest {

    @Test
    void stockRecommendationOpenApi_configuresMetadataAndBearerSecurityScheme() {
        OpenApiConfig config = new OpenApiConfig();

        OpenAPI openApi = config.stockRecommendationOpenApi("stock-recommendation-backend");

        assertThat(openApi.getInfo()).isNotNull();
        assertThat(openApi.getInfo().getTitle()).isEqualTo("Stock Recommendation Platform API");
        assertThat(openApi.getInfo().getVersion()).isEqualTo("v1.0.0");
        assertThat(openApi.getServers()).hasSize(1);
        assertThat(openApi.getComponents().getSecuritySchemes())
                .containsKey(OpenApiConfig.BEARER_AUTH_SCHEME);

        SecurityScheme scheme = openApi.getComponents().getSecuritySchemes().get(OpenApiConfig.BEARER_AUTH_SCHEME);
        assertThat(scheme.getType()).isEqualTo(SecurityScheme.Type.HTTP);
        assertThat(scheme.getScheme()).isEqualTo("bearer");
        assertThat(scheme.getBearerFormat()).isEqualTo("JWT");
    }
}
