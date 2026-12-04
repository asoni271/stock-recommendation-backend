package com.stockrecommendation.stock.controller;

import com.stockrecommendation.auth.security.JwtAuthenticationFilter;
import com.stockrecommendation.auth.security.RestAccessDeniedHandler;
import com.stockrecommendation.auth.security.RestAuthenticationEntryPoint;
import com.stockrecommendation.auth.util.JwtUtil;
import com.stockrecommendation.common.config.SecurityConfig;
import com.stockrecommendation.common.constant.ErrorCode;
import com.stockrecommendation.common.constant.ResponseMessages;
import com.stockrecommendation.common.exception.BadRequestException;
import com.stockrecommendation.common.exception.ResourceNotFoundException;
import com.stockrecommendation.common.exception.handler.GlobalExceptionHandler;
import com.stockrecommendation.common.response.PageResponse;
import com.stockrecommendation.stock.dto.ExchangeDto;
import com.stockrecommendation.stock.dto.IndustryDto;
import com.stockrecommendation.stock.dto.SectorDto;
import com.stockrecommendation.stock.dto.StockDetailResponse;
import com.stockrecommendation.stock.dto.StockMetadataDto;
import com.stockrecommendation.stock.dto.StockQuoteDto;
import com.stockrecommendation.stock.dto.StockResponse;
import com.stockrecommendation.stock.enumeration.MarketCapCategory;
import com.stockrecommendation.stock.service.StockService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StockController.class)
@Import({
        GlobalExceptionHandler.class,
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtUtil.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class
})
class StockControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StockService stockService;

    private final UUID stockId = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private final UUID sectorId = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Test
    void getAllStocks_returnsSuccessEnvelopeWithPagination() throws Exception {
        PageResponse<StockResponse> pageResponse = PageResponse.<StockResponse>builder()
                .content(List.of(sampleStockResponse()))
                .page(0)
                .size(20)
                .totalElements(1)
                .totalPages(1)
                .first(true)
                .last(true)
                .empty(false)
                .build();

        when(stockService.getAllStocks(null, 0, 20, "symbol", "asc")).thenReturn(pageResponse);

        mockMvc.perform(get("/api/v1/stocks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value(ResponseMessages.STOCKS_FETCHED))
                .andExpect(jsonPath("$.data.content[0].symbol").value("RELIANCE"))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.error").doesNotExist());
    }

    @Test
    void getAllStocks_withInvalidPageSize_returns400ValidationError() throws Exception {
        mockMvc.perform(get("/api/v1/stocks").param("size", "200"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.VALIDATION_ERROR.getCode()))
                .andExpect(jsonPath("$.error.validationErrors[0].field").value("size"));
    }

    @Test
    void getAllStocks_withInvalidSortField_returns400BadRequest() throws Exception {
        when(stockService.getAllStocks(null, 0, 20, "unknown", "asc"))
                .thenThrow(new BadRequestException(ErrorCode.INVALID_ARGUMENT, "Invalid sort field requested: 'unknown'"));

        mockMvc.perform(get("/api/v1/stocks").param("sortBy", "unknown"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.INVALID_ARGUMENT.getCode()));
    }

    @Test
    void getStockById_returnsStock() throws Exception {
        when(stockService.getStockById(stockId)).thenReturn(sampleStockResponse());

        mockMvc.perform(get("/api/v1/stocks/{id}", stockId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value(ResponseMessages.STOCK_FETCHED))
                .andExpect(jsonPath("$.data.id").value(stockId.toString()))
                .andExpect(jsonPath("$.data.symbol").value("RELIANCE"));
    }

    @Test
    void getStockById_whenInvalidUuid_returns400TypeMismatch() throws Exception {
        mockMvc.perform(get("/api/v1/stocks/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.TYPE_MISMATCH.getCode()));
    }

    @Test
    void getStockById_whenNotFound_returns404() throws Exception {
        when(stockService.getStockById(stockId))
                .thenThrow(new ResourceNotFoundException(ErrorCode.STOCK_NOT_FOUND, "Stock", "id", stockId));

        mockMvc.perform(get("/api/v1/stocks/{id}", stockId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.STOCK_NOT_FOUND.getCode()))
                .andExpect(jsonPath("$.error.path").value("/api/v1/stocks/" + stockId));
    }

    @Test
    void searchStocks_returnsMatchingStocks() throws Exception {
        PageResponse<StockResponse> pageResponse = PageResponse.<StockResponse>builder()
                .content(List.of(sampleStockResponse()))
                .page(0)
                .size(20)
                .totalElements(1)
                .totalPages(1)
                .first(true)
                .last(true)
                .empty(false)
                .build();

        when(stockService.searchStocks("RELIANCE", 0, 20, "symbol", "asc")).thenReturn(pageResponse);

        mockMvc.perform(get("/api/v1/stocks/search").param("keyword", "RELIANCE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value(ResponseMessages.STOCK_SEARCH_COMPLETED))
                .andExpect(jsonPath("$.data.content[0].symbol").value("RELIANCE"));
    }

    @Test
    void searchStocks_withoutKeyword_returns400MissingParameter() throws Exception {
        mockMvc.perform(get("/api/v1/stocks/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.MISSING_PARAMETER.getCode()));
    }

    @Test
    void searchStocks_withBlankKeyword_returns400ValidationError() throws Exception {
        mockMvc.perform(get("/api/v1/stocks/search").param("keyword", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.VALIDATION_ERROR.getCode()));
    }

    @Test
    void getStocksByExchange_returnsStocks() throws Exception {
        PageResponse<StockResponse> pageResponse = PageResponse.<StockResponse>builder()
                .content(List.of(sampleStockResponse()))
                .page(0)
                .size(20)
                .totalElements(1)
                .totalPages(1)
                .first(true)
                .last(true)
                .empty(false)
                .build();

        when(stockService.getStocksByExchange("NSE", 0, 20, "symbol", "asc")).thenReturn(pageResponse);

        mockMvc.perform(get("/api/v1/stocks/exchange/NSE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value(ResponseMessages.STOCKS_BY_EXCHANGE_FETCHED))
                .andExpect(jsonPath("$.data.content[0].exchange.code").value("NSE"));
    }

    @Test
    void getStocksByExchange_whenExchangeMissing_returns404() throws Exception {
        when(stockService.getStocksByExchange("XYZ", 0, 20, "symbol", "asc"))
                .thenThrow(new ResourceNotFoundException(ErrorCode.EXCHANGE_NOT_FOUND, "Exchange", "code", "XYZ"));

        mockMvc.perform(get("/api/v1/stocks/exchange/XYZ"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.EXCHANGE_NOT_FOUND.getCode()));
    }

    @Test
    void getStocksBySector_returnsStocks() throws Exception {
        PageResponse<StockResponse> pageResponse = PageResponse.<StockResponse>builder()
                .content(List.of(sampleStockResponse()))
                .page(0)
                .size(20)
                .totalElements(1)
                .totalPages(1)
                .first(true)
                .last(true)
                .empty(false)
                .build();

        when(stockService.getStocksBySector(sectorId, 0, 20, "symbol", "asc")).thenReturn(pageResponse);

        mockMvc.perform(get("/api/v1/stocks/sector/{sectorId}", sectorId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value(ResponseMessages.STOCKS_BY_SECTOR_FETCHED))
                .andExpect(jsonPath("$.data.content[0].sector.id").value(sectorId.toString()));
    }

    @Test
    void getStockDetails_returnsFullAssociatedDetails() throws Exception {
        StockDetailResponse detailResponse = StockDetailResponse.builder()
                .id(stockId)
                .symbol("RELIANCE")
                .companyName("Reliance Industries Limited")
                .instrumentKey("NSE_EQ|INE002A01018")
                .isin("INE002A01018")
                .marketCap(new BigDecimal("1950000000000.00"))
                .marketCapCategory(MarketCapCategory.LARGE)
                .active(true)
                .exchange(ExchangeDto.builder()
                        .id(UUID.randomUUID())
                        .code("NSE")
                        .name("National Stock Exchange of India")
                        .country("India")
                        .timezone("Asia/Kolkata")
                        .build())
                .sector(SectorDto.builder().id(sectorId).name("Energy").description("Energy sector").build())
                .industry(IndustryDto.builder().id(UUID.randomUUID()).name("Oil & Gas").description("Refining").build())
                .metadata(StockMetadataDto.builder()
                        .website("https://www.ril.com")
                        .listingDate(LocalDate.of(1995, 11, 29))
                        .metadata(Map.of("headquarters", "Mumbai"))
                        .build())
                .quote(StockQuoteDto.builder()
                        .lastPrice(new BigDecimal("2550.00"))
                        .previousClose(new BigDecimal("2500.00"))
                        .priceChange(new BigDecimal("50.00"))
                        .priceChangePercent(new BigDecimal("2.00"))
                        .volume(100000L)
                        .lastUpdatedAt(Instant.parse("2026-12-01T09:00:00Z"))
                        .build())
                .build();

        when(stockService.getStockDetails(stockId)).thenReturn(detailResponse);

        mockMvc.perform(get("/api/v1/stocks/{id}/details", stockId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value(ResponseMessages.STOCK_DETAILS_FETCHED))
                .andExpect(jsonPath("$.data.symbol").value("RELIANCE"))
                .andExpect(jsonPath("$.data.exchange.country").value("India"))
                .andExpect(jsonPath("$.data.metadata.website").value("https://www.ril.com"))
                .andExpect(jsonPath("$.data.quote.lastPrice").value(2550.00))
                .andExpect(jsonPath("$.data.quote.priceChange").value(50.00));
    }

    @Test
    void unexpectedException_returns500WithoutLeakingInternalMessage() throws Exception {
        when(stockService.getStockById(stockId)).thenThrow(new RuntimeException("DB connection string leaked"));

        mockMvc.perform(get("/api/v1/stocks/{id}", stockId))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value(ResponseMessages.INTERNAL_SERVER_ERROR))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.INTERNAL_SERVER_ERROR.getCode()));
    }

    private StockResponse sampleStockResponse() {
        return StockResponse.builder()
                .id(stockId)
                .symbol("RELIANCE")
                .companyName("Reliance Industries Limited")
                .instrumentKey("NSE_EQ|INE002A01018")
                .isin("INE002A01018")
                .marketCap(new BigDecimal("1950000000000.00"))
                .marketCapCategory(MarketCapCategory.LARGE)
                .active(true)
                .exchange(ExchangeDto.builder().id(UUID.randomUUID()).code("NSE").name("National Stock Exchange of India").build())
                .sector(SectorDto.builder().id(sectorId).name("Energy").build())
                .industry(IndustryDto.builder().id(UUID.randomUUID()).name("Oil & Gas").build())
                .build();
    }
}
