package com.stockrecommendation.watchlist.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class WatchlistResponse {

    private UUID id;
    private UUID userId;
    private String name;
    private String description;
    private Boolean isDefault;
    private long itemCount;
    private Instant createdAt;
    private Instant updatedAt;
}
