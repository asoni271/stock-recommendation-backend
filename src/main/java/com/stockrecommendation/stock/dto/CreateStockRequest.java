package com.stockrecommendation.stock.dto;

import com.stockrecommendation.stock.enumeration.MarketCapCategory;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateStockRequest {

    @NotBlank(message = "Stock symbol is required")
    @Size(max = 30, message = "Stock symbol must not exceed 30 characters")
    private String symbol;

    @NotBlank(message = "Company name is required")
    @Size(max = 255, message = "Company name must not exceed 255 characters")
    private String companyName;

    @NotNull(message = "Exchange ID is required")
    private UUID exchangeId;

    private UUID sectorId;

    private UUID industryId;

    @Size(max = 100, message = "Instrument key must not exceed 100 characters")
    private String instrumentKey;

    @Size(max = 20, message = "ISIN must not exceed 20 characters")
    private String isin;

    @DecimalMin(value = "0.00", message = "Market cap must not be negative")
    @Digits(integer = 18, fraction = 2, message = "Market cap must have at most 18 integer digits and 2 decimal places")
    private BigDecimal marketCap;

    private MarketCapCategory marketCapCategory;

    private Boolean active;

    @Valid
    private StockMetadataRequest metadata;
}
