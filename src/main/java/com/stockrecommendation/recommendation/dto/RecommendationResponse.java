package com.stockrecommendation.recommendation.dto;

import java.util.List;

/**
 * Represents the complete recommendation response returned by the Python ML service.
 */
public record RecommendationResponse(
        String user_id,
        List<RecommendedStockResponse> recommendations
) {
}
