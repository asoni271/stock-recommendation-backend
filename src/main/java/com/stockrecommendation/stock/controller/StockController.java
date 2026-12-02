package com.stockrecommendation.stock.controller;

import com.stockrecommendation.common.constant.ApiConstants;
import com.stockrecommendation.common.constant.ResponseMessages;
import com.stockrecommendation.common.response.Response;
import com.stockrecommendation.common.response.PageResponse;
import com.stockrecommendation.stock.dto.StockDetailResponse;
import com.stockrecommendation.stock.dto.StockResponse;
import com.stockrecommendation.stock.service.StockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.responses.ApiResponse;

import java.util.UUID;

@RestController
@RequestMapping(ApiConstants.STOCKS_BASE_PATH)
@RequiredArgsConstructor
@Validated
@Tag(name = "Stocks", description = "Stock discovery, search, and detail endpoints")
public class StockController {

    private final StockService stockService;

    @Operation(summary = "Fetch all stocks with pagination", description = "Returns a paginated and sortable list of stocks, optionally filtered by active status.")
    @ApiResponse(responseCode = "200", description = "Stocks fetched successfully")
    @ApiResponse(responseCode = "400", description = "Invalid pagination or sorting parameters")
    @GetMapping
    public ResponseEntity<Response<PageResponse<StockResponse>>> getAllStocks(
            @Parameter(description = "Optional filter by active status")
            @RequestParam(required = false) Boolean active,
            @Parameter(description = "Zero-based page index")
            @RequestParam(defaultValue = "" + ApiConstants.DEFAULT_PAGE_NUMBER)
            @Min(value = 0, message = "Page index must not be less than 0") int page,
            @Parameter(description = "Number of records per page (1-100)")
            @RequestParam(defaultValue = "" + ApiConstants.DEFAULT_PAGE_SIZE)
            @Min(value = 1, message = "Page size must be at least 1")
            @Max(value = ApiConstants.MAX_PAGE_SIZE, message = "Page size must not exceed 100") int size,
            @Parameter(description = "Field to sort by (symbol, companyName, marketCap, marketCapCategory, active, createdAt, updatedAt)")
            @RequestParam(defaultValue = ApiConstants.DEFAULT_SORT_BY) String sortBy,
            @Parameter(description = "Sort direction: asc or desc")
            @RequestParam(defaultValue = ApiConstants.DEFAULT_SORT_DIRECTION) String sortDir
    ) {
        PageResponse<StockResponse> stocks = stockService.getAllStocks(active, page, size, sortBy, sortDir);
        return ResponseEntity.ok(Response.success(ResponseMessages.STOCKS_FETCHED, stocks));
    }

    @Operation(summary = "Fetch a stock by ID", description = "Returns summary stock information along with exchange, sector, and industry identifiers.")
    @ApiResponse(responseCode = "200", description = "Stock fetched successfully")
    @ApiResponse(responseCode = "400", description = "Invalid stock UUID")
    @ApiResponse(responseCode = "404", description = "Stock not found")
    @GetMapping("/{id}")
    public ResponseEntity<Response<StockResponse>> getStockById(
            @Parameter(description = "Stock UUID")
            @PathVariable UUID id
    ) {
        StockResponse stock = stockService.getStockById(id);
        return ResponseEntity.ok(Response.success(ResponseMessages.STOCK_FETCHED, stock));
    }

    @Operation(summary = "Search stocks by symbol or company name", description = "Performs a case-insensitive partial search across stock symbols and company names with pagination.")
    @ApiResponse(responseCode = "200", description = "Stocks search completed successfully")
    @ApiResponse(responseCode = "400", description = "Missing/blank keyword or invalid pagination parameters")
    @GetMapping("/search")
    public ResponseEntity<Response<PageResponse<StockResponse>>> searchStocks(
            @Parameter(description = "Case-insensitive keyword matching stock symbol or company name", required = true)
            @RequestParam
            @NotBlank(message = ResponseMessages.KEYWORD_REQUIRED) String keyword,
            @RequestParam(defaultValue = "" + ApiConstants.DEFAULT_PAGE_NUMBER)
            @Min(value = 0, message = "Page index must not be less than 0") int page,
            @RequestParam(defaultValue = "" + ApiConstants.DEFAULT_PAGE_SIZE)
            @Min(value = 1, message = "Page size must be at least 1")
            @Max(value = ApiConstants.MAX_PAGE_SIZE, message = "Page size must not exceed 100") int size,
            @RequestParam(defaultValue = ApiConstants.DEFAULT_SORT_BY) String sortBy,
            @RequestParam(defaultValue = ApiConstants.DEFAULT_SORT_DIRECTION) String sortDir
    ) {
        PageResponse<StockResponse> stocks = stockService.searchStocks(keyword, page, size, sortBy, sortDir);
        return ResponseEntity.ok(Response.success(ResponseMessages.STOCK_SEARCH_COMPLETED, stocks));
    }

    @Operation(summary = "Fetch stocks belonging to an exchange", description = "Returns paginated stocks listed on the specified exchange code.")
    @ApiResponse(responseCode = "200", description = "Stocks for exchange fetched successfully")
    @ApiResponse(responseCode = "400", description = "Invalid exchange code or pagination parameters")
    @ApiResponse(responseCode = "404", description = "Exchange not found")
    @GetMapping("/exchange/{exchangeCode}")
    public ResponseEntity<Response<PageResponse<StockResponse>>> getStocksByExchange(
            @Parameter(description = "Exchange code (e.g. NSE, BSE, NASDAQ)")
            @PathVariable
            @NotBlank(message = "Exchange code must not be blank") String exchangeCode,
            @RequestParam(defaultValue = "" + ApiConstants.DEFAULT_PAGE_NUMBER)
            @Min(value = 0, message = "Page index must not be less than 0") int page,
            @RequestParam(defaultValue = "" + ApiConstants.DEFAULT_PAGE_SIZE)
            @Min(value = 1, message = "Page size must be at least 1")
            @Max(value = ApiConstants.MAX_PAGE_SIZE, message = "Page size must not exceed 100") int size,
            @RequestParam(defaultValue = ApiConstants.DEFAULT_SORT_BY) String sortBy,
            @RequestParam(defaultValue = ApiConstants.DEFAULT_SORT_DIRECTION) String sortDir
    ) {
        PageResponse<StockResponse> stocks = stockService.getStocksByExchange(exchangeCode, page, size, sortBy, sortDir);
        return ResponseEntity.ok(Response.success(ResponseMessages.STOCKS_BY_EXCHANGE_FETCHED, stocks));
    }

    @Operation(summary = "Fetch stocks belonging to a sector", description = "Returns paginated stocks belonging to the specified sector UUID.")
    @ApiResponse(responseCode = "200", description = "Stocks for sector fetched successfully")
    @ApiResponse(responseCode = "400", description = "Invalid sector UUID or pagination parameters")
    @ApiResponse(responseCode = "404", description = "Sector not found")
    @GetMapping("/sector/{sectorId}")
    public ResponseEntity<Response<PageResponse<StockResponse>>> getStocksBySector(
            @Parameter(description = "Sector UUID")
            @PathVariable UUID sectorId,
            @RequestParam(defaultValue = "" + ApiConstants.DEFAULT_PAGE_NUMBER)
            @Min(value = 0, message = "Page index must not be less than 0") int page,
            @RequestParam(defaultValue = "" + ApiConstants.DEFAULT_PAGE_SIZE)
            @Min(value = 1, message = "Page size must be at least 1")
            @Max(value = ApiConstants.MAX_PAGE_SIZE, message = "Page size must not exceed 100") int size,
            @RequestParam(defaultValue = ApiConstants.DEFAULT_SORT_BY) String sortBy,
            @RequestParam(defaultValue = ApiConstants.DEFAULT_SORT_DIRECTION) String sortDir
    ) {
        PageResponse<StockResponse> stocks = stockService.getStocksBySector(sectorId, page, size, sortBy, sortDir);
        return ResponseEntity.ok(Response.success(ResponseMessages.STOCKS_BY_SECTOR_FETCHED, stocks));
    }

    @Operation(summary = "Fetch stock details with associated information", description = "Returns comprehensive stock details including exchange, sector, industry, metadata, and latest market quote.")
    @ApiResponse(responseCode = "200", description = "Stock details fetched successfully")
    @ApiResponse(responseCode = "400", description = "Invalid stock UUID")
    @ApiResponse(responseCode = "404", description = "Stock not found")
    @GetMapping("/{id}/details")
    public ResponseEntity<Response<StockDetailResponse>> getStockDetails(
            @Parameter(description = "Stock UUID")
            @PathVariable UUID id
    ) {
        StockDetailResponse stockDetails = stockService.getStockDetails(id);
        return ResponseEntity.ok(Response.success(ResponseMessages.STOCK_DETAILS_FETCHED, stockDetails));
    }
}
