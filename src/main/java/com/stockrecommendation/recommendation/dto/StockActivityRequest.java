package com.stockrecommendation.recommendation.dto;

import java.time.Instant;

/**
 * Represents a single user stock activity sent to the ML recommendation service.
 */
public record StockActivityRequest(
        String stock_symbol,
        String activity_type,
        Instant occurred_at
) {
}
