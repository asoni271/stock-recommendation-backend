package com.stockrecommendation.stock.service.impl;

import com.stockrecommendation.alert.repository.PriceAlertRepository;
import com.stockrecommendation.common.constant.ErrorCode;
import com.stockrecommendation.common.exception.BadRequestException;
import com.stockrecommendation.common.exception.ResourceNotFoundException;
import com.stockrecommendation.common.response.PageResponse;
import com.stockrecommendation.marketdata.entity.StockQuote;
import com.stockrecommendation.marketdata.repository.StockQuoteRepository;
import com.stockrecommendation.portfolio.repository.PortfolioHoldingRepository;
import com.stockrecommendation.portfolio.repository.PortfolioTransactionRepository;
import com.stockrecommendation.recommendation.repository.RecommendationResultRepository;
import com.stockrecommendation.stock.dto.StockDetailResponse;
import com.stockrecommendation.stock.dto.StockResponse;
import com.stockrecommendation.stock.entity.Exchange;
import com.stockrecommendation.stock.entity.Industry;
import com.stockrecommendation.stock.entity.Sector;
import com.stockrecommendation.stock.entity.Stock;
import com.stockrecommendation.stock.entity.StockMetadata;
import com.stockrecommendation.stock.enumeration.MarketCapCategory;
import com.stockrecommendation.stock.mapper.StockMapper;
import com.stockrecommendation.stock.repository.ExchangeRepository;
import com.stockrecommendation.stock.repository.IndustryRepository;
import com.stockrecommendation.stock.repository.SectorRepository;
import com.stockrecommendation.stock.repository.StockMetadataRepository;
import com.stockrecommendation.stock.repository.StockRepository;
import com.stockrecommendation.watchlist.repository.WatchlistItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockServiceImplTest {

    @Mock
    private StockRepository stockRepository;

    @Mock
    private ExchangeRepository exchangeRepository;

    @Mock
    private SectorRepository sectorRepository;

    @Mock
    private IndustryRepository industryRepository;

    @Mock
    private StockMetadataRepository stockMetadataRepository;

    @Mock
    private StockQuoteRepository stockQuoteRepository;

    @Mock
    private PortfolioHoldingRepository portfolioHoldingRepository;

    @Mock
    private PortfolioTransactionRepository portfolioTransactionRepository;

    @Mock
    private WatchlistItemRepository watchlistItemRepository;

    @Mock
    private PriceAlertRepository priceAlertRepository;

    @Mock
    private RecommendationResultRepository recommendationResultRepository;

    private StockServiceImpl stockService;

    private UUID stockId;
    private UUID sectorId;
    private Stock relianceStock;

    @BeforeEach
    void setUp() {
        stockService = new StockServiceImpl(
                stockRepository,
                exchangeRepository,
                sectorRepository,
                industryRepository,
                stockMetadataRepository,
                stockQuoteRepository,
                portfolioHoldingRepository,
                portfolioTransactionRepository,
                watchlistItemRepository,
                priceAlertRepository,
                recommendationResultRepository,
                new StockMapper()
        );

        UUID exchangeId = UUID.randomUUID();
        sectorId = UUID.randomUUID();
        UUID industryId = UUID.randomUUID();
        stockId = UUID.randomUUID();

        Exchange nse = Exchange.builder()
                .id(exchangeId)
                .code("NSE")
                .name("National Stock Exchange of India")
                .country("India")
                .timezone("Asia/Kolkata")
                .build();

        Sector energy = Sector.builder()
                .id(sectorId)
                .name("Energy")
                .description("Energy and oil sector")
                .build();

        Industry oilGas = Industry.builder()
                .id(industryId)
                .sector(energy)
                .name("Oil & Gas")
                .description("Refining and petrochemicals")
                .build();

        relianceStock = Stock.builder()
                .id(stockId)
                .symbol("RELIANCE")
                .companyName("Reliance Industries Limited")
                .exchange(nse)
                .sector(energy)
                .industry(oilGas)
                .instrumentKey("NSE_EQ|INE002A01018")
                .isin("INE002A01018")
                .marketCap(new BigDecimal("1950000000000.00"))
                .marketCapCategory(MarketCapCategory.LARGE)
                .active(true)
                .createdAt(Instant.parse("2026-01-01T00:00:00Z"))
                .updatedAt(Instant.parse("2026-01-02T00:00:00Z"))
                .build();
    }

    @Test
    void getAllStocks_withoutActiveFilter_returnsPaginatedStocks() {
        Pageable pageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "symbol"));
        Page<Stock> page = new PageImpl<>(List.of(relianceStock), pageable, 1);
        when(stockRepository.findAll(pageable)).thenReturn(page);

        PageResponse<StockResponse> result = stockService.getAllStocks(null, 0, 20, "symbol", "asc");

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().getSymbol()).isEqualTo("RELIANCE");
        assertThat(result.getContent().getFirst().getExchange().getCode()).isEqualTo("NSE");
        assertThat(result.getTotalElements()).isEqualTo(1);
        verify(stockRepository).findAll(pageable);
    }

    @Test
    void getAllStocks_withActiveFilter_callsFindByActive() {
        Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "marketCap"));
        Page<Stock> page = new PageImpl<>(List.of(relianceStock), pageable, 1);
        when(stockRepository.findByActive(true, pageable)).thenReturn(page);

        PageResponse<StockResponse> result = stockService.getAllStocks(true, 0, 10, "marketCap", "desc");

        assertThat(result.getContent()).hasSize(1);
        verify(stockRepository).findByActive(true, pageable);
    }

    @Test
    void getAllStocks_withInvalidSortField_throwsBadRequest() {
        assertThatThrownBy(() -> stockService.getAllStocks(null, 0, 20, "invalidField", "asc"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid sort field");

        verifyNoInteractions(stockRepository);
    }

    @Test
    void getAllStocks_withInvalidSortDirection_throwsBadRequest() {
        assertThatThrownBy(() -> stockService.getAllStocks(null, 0, 20, "symbol", "up"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Sort direction must be 'asc' or 'desc'");
    }

    @Test
    void getStockById_whenFound_returnsStockResponse() {
        when(stockRepository.findWithAssociationsById(stockId)).thenReturn(Optional.of(relianceStock));

        StockResponse response = stockService.getStockById(stockId);

        assertThat(response.getId()).isEqualTo(stockId);
        assertThat(response.getSymbol()).isEqualTo("RELIANCE");
        assertThat(response.getSector().getName()).isEqualTo("Energy");
        assertThat(response.getIndustry().getName()).isEqualTo("Oil & Gas");
    }

    @Test
    void getStockById_whenMissing_throwsResourceNotFound() {
        when(stockRepository.findWithAssociationsById(stockId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> stockService.getStockById(stockId))
                .isInstanceOf(ResourceNotFoundException.class)
                .satisfies(ex -> assertThat(((ResourceNotFoundException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.STOCK_NOT_FOUND));
    }

    @Test
    void searchStocks_escapesWildcardsAndReturnsMatches() {
        Page<Stock> page = new PageImpl<>(List.of(relianceStock));
        when(stockRepository.searchByKeyword(eq("100!%"), any(Pageable.class))).thenReturn(page);

        PageResponse<StockResponse> response = stockService.searchStocks(" 100% ", 0, 20, "symbol", "asc");

        assertThat(response.getContent()).hasSize(1);
        verify(stockRepository).searchByKeyword(eq("100!%"), any(Pageable.class));
    }

    @Test
    void searchStocks_withBlankKeyword_throwsBadRequest() {
        assertThatThrownBy(() -> stockService.searchStocks("   ", 0, 20, "symbol", "asc"))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(stockRepository);
    }

    @Test
    void getStocksByExchange_whenExchangeExists_returnsPaginatedStocks() {
        when(exchangeRepository.existsByCodeIgnoreCase("NSE")).thenReturn(true);
        Page<Stock> page = new PageImpl<>(List.of(relianceStock));
        when(stockRepository.findByExchangeCodeIgnoreCase(eq("NSE"), any(Pageable.class))).thenReturn(page);

        PageResponse<StockResponse> response = stockService.getStocksByExchange(" NSE ", 0, 20, "symbol", "asc");

        assertThat(response.getContent()).hasSize(1);
        verify(stockRepository).findByExchangeCodeIgnoreCase(eq("NSE"), any(Pageable.class));
    }

    @Test
    void getStocksByExchange_whenExchangeMissing_throwsResourceNotFound() {
        when(exchangeRepository.existsByCodeIgnoreCase("UNKNOWN")).thenReturn(false);

        assertThatThrownBy(() -> stockService.getStocksByExchange("UNKNOWN", 0, 20, "symbol", "asc"))
                .isInstanceOf(ResourceNotFoundException.class)
                .satisfies(ex -> assertThat(((ResourceNotFoundException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.EXCHANGE_NOT_FOUND));
        verifyNoInteractions(stockRepository);
    }

    @Test
    void getStocksBySector_whenSectorExists_returnsPaginatedStocks() {
        when(sectorRepository.existsById(sectorId)).thenReturn(true);
        Page<Stock> page = new PageImpl<>(List.of(relianceStock));
        when(stockRepository.findBySectorId(eq(sectorId), any(Pageable.class))).thenReturn(page);

        PageResponse<StockResponse> response = stockService.getStocksBySector(sectorId, 0, 20, "symbol", "asc");

        assertThat(response.getContent()).hasSize(1);
        verify(stockRepository).findBySectorId(eq(sectorId), any(Pageable.class));
    }

    @Test
    void getStocksBySector_whenSectorMissing_throwsResourceNotFound() {
        when(sectorRepository.existsById(sectorId)).thenReturn(false);

        assertThatThrownBy(() -> stockService.getStocksBySector(sectorId, 0, 20, "symbol", "asc"))
                .isInstanceOf(ResourceNotFoundException.class)
                .satisfies(ex -> assertThat(((ResourceNotFoundException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.SECTOR_NOT_FOUND));
        verifyNoInteractions(stockRepository);
    }

    @Test
    void getStockDetails_withMetadataAndQuote_returnsAssociatedDetails() {
        StockMetadata metadata = StockMetadata.builder()
                .stockId(stockId)
                .stock(relianceStock)
                .website("https://www.ril.com")
                .description("Indian multinational conglomerate")
                .logoUrl("https://cdn.example.com/ril.png")
                .listingDate(LocalDate.of(1995, 11, 29))
                .metadata(Map.of("headquarters", "Mumbai"))
                .build();

        StockQuote quote = StockQuote.builder()
                .stockId(stockId)
                .stock(relianceStock)
                .lastPrice(new BigDecimal("2550.00"))
                .openPrice(new BigDecimal("2510.00"))
                .highPrice(new BigDecimal("2565.00"))
                .lowPrice(new BigDecimal("2505.00"))
                .previousClose(new BigDecimal("2500.00"))
                .volume(1234567L)
                .lastUpdatedAt(Instant.parse("2026-12-01T09:00:00Z"))
                .build();

        when(stockRepository.findWithAssociationsById(stockId)).thenReturn(Optional.of(relianceStock));
        when(stockMetadataRepository.findById(stockId)).thenReturn(Optional.of(metadata));
        when(stockQuoteRepository.findById(stockId)).thenReturn(Optional.of(quote));

        StockDetailResponse details = stockService.getStockDetails(stockId);

        assertThat(details.getSymbol()).isEqualTo("RELIANCE");
        assertThat(details.getExchange().getCountry()).isEqualTo("India");
        assertThat(details.getSector().getDescription()).isEqualTo("Energy and oil sector");
        assertThat(details.getIndustry().getDescription()).isEqualTo("Refining and petrochemicals");
        assertThat(details.getMetadata().getWebsite()).isEqualTo("https://www.ril.com");
        assertThat(details.getQuote().getLastPrice()).isEqualByComparingTo("2550.00");
        assertThat(details.getQuote().getPriceChange()).isEqualByComparingTo("50.00");
        assertThat(details.getQuote().getPriceChangePercent()).isEqualByComparingTo("2.00");
    }

    @Test
    void getStockDetails_withoutMetadataAndQuote_returnsNullOptionalSections() {
        when(stockRepository.findWithAssociationsById(stockId)).thenReturn(Optional.of(relianceStock));
        when(stockMetadataRepository.findById(stockId)).thenReturn(Optional.empty());
        when(stockQuoteRepository.findById(stockId)).thenReturn(Optional.empty());

        StockDetailResponse details = stockService.getStockDetails(stockId);

        assertThat(details.getId()).isEqualTo(stockId);
        assertThat(details.getMetadata()).isNull();
        assertThat(details.getQuote()).isNull();
    }
}
