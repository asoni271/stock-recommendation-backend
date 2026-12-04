package com.stockrecommendation.recommendation.dto;

import java.math.BigDecimal;

/**
 * Represents a single recommended stock returned by the Python ML service.
 */
public record RecommendedStockResponse(
        String stock_symbol,
        BigDecimal score
) {
}
