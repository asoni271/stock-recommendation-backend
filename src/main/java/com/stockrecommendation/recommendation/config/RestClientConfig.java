package com.stockrecommendation.recommendation.config;

import com.stockrecommendation.recommendation.properties.MlServiceProperties;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

/**
 * Configures the Spring {@link RestClient} used to communicate with the Python ML recommendation service.
 */
@Configuration
@EnableConfigurationProperties(MlServiceProperties.class)
public class RestClientConfig {

    @Bean
    public RestClient recommendationRestClient(
            ObjectProvider<RestClient.Builder> builderProvider,
            MlServiceProperties properties) {

        // Force HTTP/1.1 to avoid JDK HttpClient h2c upgrade headers that cause Uvicorn/httptools to drop POST bodies.
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .build();

        RestClient.Builder builder = builderProvider.getIfAvailable(RestClient::builder);
        return builder
                .baseUrl(properties.baseUrl())
                .requestFactory(new JdkClientHttpRequestFactory(httpClient))
                .build();
    }
}
