package com.stockrecommendation.activity.dto;

import com.stockrecommendation.common.config.FlexibleInstantDeserializer;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import tools.jackson.databind.annotation.JsonDeserialize;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request payload to record a user interaction with a stock or search query")
public class UserActivityRequestDTO {

    @Schema(
            description = "Optional client-generated UUID used for idempotent event deduplication",
            example = "a3f1c8e2-4b6d-4e9a-9c2d-1e3f5a7b9c0d"
    )
    private UUID eventId;

    @Schema(
            description = "Target stock UUID. Optional for STOCK_SEARCHED queries; required for stock-specific activities.",
            example = "11111111-1111-1111-1111-111111111111"
    )
    private UUID stockId;

    @NotBlank(message = "Activity type is required")
    @Size(max = 50, message = "Activity type must not exceed 50 characters")
    @Schema(
            description = "Activity type code (e.g. STOCK_VIEWED, STOCK_SEARCHED, CHART_VIEWED, STOCK_COMPARED, WATCHLIST_ADDED, ALERT_CREATED)",
            example = "STOCK_VIEWED",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private String activityType;

    @JsonDeserialize(using = FlexibleInstantDeserializer.class)
    @Schema(
            description = "Timestamp when the activity occurred (ISO-8601, UTC assumed if offset omitted). Defaults to server time when omitted.",
            type = "string",
            format = "date-time",
            example = "2026-12-02T10:30:00"
    )
    private Instant occurredAt;

    @Schema(
            description = "Arbitrary contextual metadata such as source page, search term, or comparison stock IDs",
            example = "{\"source\": \"STOCK_DETAILS_PAGE\"}"
    )
    private Map<String, Object> metadata;
}
