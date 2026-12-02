package com.stockrecommendation.stock.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.stockrecommendation.stock.enumeration.MarketCapCategory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class StockDetailResponse {

    private UUID id;
    private String symbol;
    private String companyName;
    private String instrumentKey;
    private String isin;
    private BigDecimal marketCap;
    private MarketCapCategory marketCapCategory;
    private Boolean active;
    private ExchangeDto exchange;
    private SectorDto sector;
    private IndustryDto industry;
    private StockMetadataDto metadata;
    private StockQuoteDto quote;
    private Instant createdAt;
    private Instant updatedAt;
}
