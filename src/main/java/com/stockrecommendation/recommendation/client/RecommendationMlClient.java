package com.stockrecommendation.recommendation.client;

import com.stockrecommendation.recommendation.dto.RecommendationRequest;
import com.stockrecommendation.recommendation.dto.RecommendationResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * HTTP client communicating with the Python FastAPI ML recommendation service.
 */
@Component
public class RecommendationMlClient {

    private final RestClient recommendationRestClient;

    public RecommendationMlClient(RestClient recommendationRestClient) {
        this.recommendationRestClient = recommendationRestClient;
    }

    public RecommendationResponse getRecommendations(RecommendationRequest request) {
        return recommendationRestClient
                .post()
                .uri("/recommendations")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(RecommendationResponse.class);
    }

}
