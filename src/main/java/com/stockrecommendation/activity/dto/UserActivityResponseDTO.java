package com.stockrecommendation.activity.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserActivityResponseDTO {

    private UUID id;
    private UUID userId;
    private UUID stockId;
    private String stockSymbol;
    private String activityType;
    private BigDecimal weight;
    private UUID eventId;
    private Instant occurredAt;
    private Map<String, Object> metadata;
    private Instant createdAt;

    @JsonIgnore
    @Builder.Default
    private boolean idempotentReplay = false;
}
