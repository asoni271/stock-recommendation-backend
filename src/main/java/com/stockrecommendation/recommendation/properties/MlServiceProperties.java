package com.stockrecommendation.recommendation.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for the Python ML recommendation service.
 */
@ConfigurationProperties(prefix = "ml.service")
public record MlServiceProperties(
        String baseUrl
) {
}
