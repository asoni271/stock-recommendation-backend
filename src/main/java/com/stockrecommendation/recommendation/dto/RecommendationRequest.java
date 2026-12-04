package com.stockrecommendation.recommendation.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Represents the recommendation request payload sent to the Python ML service.
 */
public record RecommendationRequest(
        String user_id,
        List<StockActivityRequest> activities,
        List<StockFeatureRequest> stocks,
        Map<String, BigDecimal> activity_weights,
        Integer top_n
) {
}
