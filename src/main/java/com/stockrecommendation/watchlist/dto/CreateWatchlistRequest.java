package com.stockrecommendation.watchlist.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request payload to create a user watchlist")
public class CreateWatchlistRequest {

    @NotBlank(message = "Watchlist name is required")
    @Size(max = 150, message = "Watchlist name must not exceed 150 characters")
    @Schema(description = "Unique watchlist name for the user", example = "Long Term Core", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    @Schema(description = "Optional description of the watchlist", example = "Blue-chip holdings and candidates")
    private String description;

    @Schema(description = "Whether this watchlist should be marked as the user's default watchlist", example = "true")
    private Boolean isDefault;
}
