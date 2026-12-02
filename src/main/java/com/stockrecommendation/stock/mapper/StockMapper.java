package com.stockrecommendation.stock.mapper;

import com.stockrecommendation.marketdata.entity.StockQuote;
import com.stockrecommendation.stock.dto.ExchangeDto;
import com.stockrecommendation.stock.dto.IndustryDto;
import com.stockrecommendation.stock.dto.SectorDto;
import com.stockrecommendation.stock.dto.StockDetailResponse;
import com.stockrecommendation.stock.dto.StockMetadataDto;
import com.stockrecommendation.stock.dto.StockQuoteDto;
import com.stockrecommendation.stock.dto.StockResponse;
import com.stockrecommendation.stock.entity.Exchange;
import com.stockrecommendation.stock.entity.Industry;
import com.stockrecommendation.stock.entity.Sector;
import com.stockrecommendation.stock.entity.Stock;
import com.stockrecommendation.stock.entity.StockMetadata;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;

/**
 * Maps stock domain entities into API response DTOs.
 */
@Component
public class StockMapper {

    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);

    public StockResponse toStockResponse(Stock stock) {
        if (stock == null) {
            return null;
        }
        return StockResponse.builder()
                .id(stock.getId())
                .symbol(stock.getSymbol())
                .companyName(stock.getCompanyName())
                .instrumentKey(stock.getInstrumentKey())
                .isin(stock.getIsin())
                .marketCap(stock.getMarketCap())
                .marketCapCategory(stock.getMarketCapCategory())
                .active(stock.getActive())
                .exchange(toExchangeSummary(stock.getExchange()))
                .sector(toSectorSummary(stock.getSector()))
                .industry(toIndustrySummary(stock.getIndustry()))
                .build();
    }

    public StockDetailResponse toStockDetailResponse(
            Stock stock,
            StockMetadata metadata,
            StockQuote quote
    ) {
        if (stock == null) {
            return null;
        }
        return StockDetailResponse.builder()
                .id(stock.getId())
                .symbol(stock.getSymbol())
                .companyName(stock.getCompanyName())
                .instrumentKey(stock.getInstrumentKey())
                .isin(stock.getIsin())
                .marketCap(stock.getMarketCap())
                .marketCapCategory(stock.getMarketCapCategory())
                .active(stock.getActive())
                .exchange(toExchangeDetail(stock.getExchange()))
                .sector(toSectorDetail(stock.getSector()))
                .industry(toIndustryDetail(stock.getIndustry()))
                .metadata(toStockMetadataDto(metadata))
                .quote(toStockQuoteDto(quote))
                .createdAt(stock.getCreatedAt())
                .updatedAt(stock.getUpdatedAt())
                .build();
    }

    private ExchangeDto toExchangeSummary(Exchange exchange) {
        if (exchange == null) {
            return null;
        }
        return ExchangeDto.builder()
                .id(exchange.getId())
                .code(exchange.getCode())
                .name(exchange.getName())
                .build();
    }

    private ExchangeDto toExchangeDetail(Exchange exchange) {
        if (exchange == null) {
            return null;
        }
        return ExchangeDto.builder()
                .id(exchange.getId())
                .code(exchange.getCode())
                .name(exchange.getName())
                .country(exchange.getCountry())
                .timezone(exchange.getTimezone())
                .build();
    }

    private SectorDto toSectorSummary(Sector sector) {
        if (sector == null) {
            return null;
        }
        return SectorDto.builder()
                .id(sector.getId())
                .name(sector.getName())
                .build();
    }

    private SectorDto toSectorDetail(Sector sector) {
        if (sector == null) {
            return null;
        }
        return SectorDto.builder()
                .id(sector.getId())
                .name(sector.getName())
                .description(sector.getDescription())
                .build();
    }

    private IndustryDto toIndustrySummary(Industry industry) {
        if (industry == null) {
            return null;
        }
        return IndustryDto.builder()
                .id(industry.getId())
                .name(industry.getName())
                .build();
    }

    private IndustryDto toIndustryDetail(Industry industry) {
        if (industry == null) {
            return null;
        }
        return IndustryDto.builder()
                .id(industry.getId())
                .name(industry.getName())
                .description(industry.getDescription())
                .build();
    }

    private StockMetadataDto toStockMetadataDto(StockMetadata metadata) {
        if (metadata == null) {
            return null;
        }
        return StockMetadataDto.builder()
                .website(metadata.getWebsite())
                .description(metadata.getDescription())
                .logoUrl(metadata.getLogoUrl())
                .listingDate(metadata.getListingDate())
                .metadata(metadata.getMetadata() != null ? Collections.unmodifiableMap(metadata.getMetadata()) : null)
                .build();
    }

    private StockQuoteDto toStockQuoteDto(StockQuote quote) {
        if (quote == null) {
            return null;
        }
        BigDecimal priceChange = null;
        BigDecimal priceChangePercent = null;
        if (quote.getLastPrice() != null && quote.getPreviousClose() != null) {
            priceChange = quote.getLastPrice().subtract(quote.getPreviousClose());
            if (quote.getPreviousClose().compareTo(BigDecimal.ZERO) > 0) {
                priceChangePercent = priceChange
                        .multiply(ONE_HUNDRED)
                        .divide(quote.getPreviousClose(), 2, RoundingMode.HALF_UP);
            }
        }
        return StockQuoteDto.builder()
                .lastPrice(quote.getLastPrice())
                .openPrice(quote.getOpenPrice())
                .highPrice(quote.getHighPrice())
                .lowPrice(quote.getLowPrice())
                .previousClose(quote.getPreviousClose())
                .priceChange(priceChange)
                .priceChangePercent(priceChangePercent)
                .volume(quote.getVolume())
                .lastUpdatedAt(quote.getLastUpdatedAt())
                .build();
    }
}
