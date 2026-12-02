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
public class WatchlistItemResponse {

    private UUID id;
    private UUID watchlistId;
    private UUID stockId;
    private String symbol;
    private String companyName;
    private String exchangeCode;
    private String sectorName;
    private String notes;
    private Integer sortOrder;
    private Instant addedAt;
}
