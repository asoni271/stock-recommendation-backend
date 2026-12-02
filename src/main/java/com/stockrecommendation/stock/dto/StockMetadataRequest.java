package com.stockrecommendation.stock.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.Map;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StockMetadataRequest {

    @Size(max = 255, message = "Website must not exceed 255 characters")
    private String website;

    private String description;

    @Size(max = 500, message = "Logo URL must not exceed 500 characters")
    private String logoUrl;

    private LocalDate listingDate;

    private Map<String, Object> metadata;
}
