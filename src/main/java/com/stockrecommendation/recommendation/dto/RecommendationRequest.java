package com.stockrecommendation.recommendation.dto;

import java.util.List;

/**
 * Represents the recommendation request payload sent to the Python ML service.
 */
public record RecommendationRequest(
        String user_id,
        List<StockActivityRequest> activities,
        Integer top_n
) {
}
