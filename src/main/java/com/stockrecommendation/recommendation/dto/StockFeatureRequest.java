package com.stockrecommendation.recommendation.dto;

/**
 * Represents stock catalog features sent to the ML recommendation service.
 */
public record StockFeatureRequest(
        String stock_symbol,
        String company_name,
        String isin,
        String sector,
        String industry,
        String market_cap_category
) {
}
