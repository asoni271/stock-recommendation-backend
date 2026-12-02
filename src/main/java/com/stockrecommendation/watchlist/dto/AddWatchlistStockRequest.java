package com.stockrecommendation.watchlist.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Optional metadata when adding a stock to a watchlist")
public class AddWatchlistStockRequest {

    @Size(max = 2000, message = "Notes must not exceed 2000 characters")
    @Schema(description = "Optional personal notes for tracking this stock", example = "Accumulate on dips")
    private String notes;

    @Schema(description = "Optional display sort order within the watchlist", example = "1")
    private Integer sortOrder;
}
