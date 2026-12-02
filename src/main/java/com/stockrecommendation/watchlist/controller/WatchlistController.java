package com.stockrecommendation.watchlist.controller;

import com.stockrecommendation.common.config.OpenApiConfig;
import com.stockrecommendation.common.constant.ApiConstants;
import com.stockrecommendation.common.constant.ResponseMessages;
import com.stockrecommendation.common.response.Response;
import com.stockrecommendation.watchlist.dto.AddWatchlistStockRequest;
import com.stockrecommendation.watchlist.dto.CreateWatchlistRequest;
import com.stockrecommendation.watchlist.dto.WatchlistDetailResponse;
import com.stockrecommendation.watchlist.dto.WatchlistItemResponse;
import com.stockrecommendation.watchlist.dto.WatchlistResponse;
import com.stockrecommendation.watchlist.service.WatchlistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * REST endpoints for managing authenticated user watchlists and tracked stocks.
 */
@RestController
@RequestMapping(ApiConstants.WATCHLISTS_BASE_PATH)
@RequiredArgsConstructor
@Tag(name = "Watchlists", description = "Endpoints for creating watchlists and managing tracked stocks")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
public class WatchlistController {

    private final WatchlistService watchlistService;

    @Operation(summary = "Create a watchlist", description = "Creates a new watchlist owned by the authenticated user.")
    @ApiResponse(responseCode = "201", description = "Watchlist created successfully")
    @ApiResponse(responseCode = "400", description = "Validation failed")
    @ApiResponse(responseCode = "401", description = "Authentication required or invalid JWT token")
    @ApiResponse(responseCode = "409", description = "Watchlist with the same name already exists")
    @PostMapping
    public ResponseEntity<Response<WatchlistResponse>> createWatchlist(
            @Valid @RequestBody CreateWatchlistRequest request
    ) {
        WatchlistResponse response = watchlistService.createWatchlist(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Response.success(HttpStatus.CREATED, ResponseMessages.WATCHLIST_CREATED, response));
    }

    @Operation(summary = "Fetch user's watchlists", description = "Returns all watchlists owned by the authenticated user.")
    @ApiResponse(responseCode = "200", description = "Watchlists fetched successfully")
    @ApiResponse(responseCode = "401", description = "Authentication required or invalid JWT token")
    @GetMapping
    public ResponseEntity<Response<List<WatchlistResponse>>> getUserWatchlists() {
        List<WatchlistResponse> watchlists = watchlistService.getUserWatchlists();
        return ResponseEntity.ok(Response.success(ResponseMessages.WATCHLISTS_FETCHED, watchlists));
    }

    @Operation(summary = "Fetch watchlist details", description = "Returns full details and ordered stocks for a watchlist owned by the authenticated user.")
    @ApiResponse(responseCode = "200", description = "Watchlist details fetched successfully")
    @ApiResponse(responseCode = "400", description = "Invalid watchlist UUID")
    @ApiResponse(responseCode = "401", description = "Authentication required or invalid JWT token")
    @ApiResponse(responseCode = "404", description = "Watchlist not found")
    @GetMapping("/{id}")
    public ResponseEntity<Response<WatchlistDetailResponse>> getWatchlistDetails(
            @Parameter(description = "Watchlist UUID")
            @PathVariable UUID id
    ) {
        WatchlistDetailResponse details = watchlistService.getWatchlistDetails(id);
        return ResponseEntity.ok(Response.success(ResponseMessages.WATCHLIST_DETAILS_FETCHED, details));
    }

    @Operation(summary = "Add stock to watchlist", description = "Adds a stock to the specified user watchlist and records a WATCHLIST_ADDED activity.")
    @ApiResponse(responseCode = "201", description = "Stock added to watchlist successfully")
    @ApiResponse(responseCode = "400", description = "Invalid UUID or request payload")
    @ApiResponse(responseCode = "401", description = "Authentication required or invalid JWT token")
    @ApiResponse(responseCode = "404", description = "Watchlist or stock not found")
    @ApiResponse(responseCode = "409", description = "Stock is already in the watchlist")
    @PostMapping("/{id}/stocks/{stockId}")
    public ResponseEntity<Response<WatchlistItemResponse>> addStockToWatchlist(
            @Parameter(description = "Watchlist UUID")
            @PathVariable UUID id,
            @Parameter(description = "Stock UUID")
            @PathVariable UUID stockId,
            @Valid @RequestBody(required = false) AddWatchlistStockRequest request
    ) {
        WatchlistItemResponse item = watchlistService.addStockToWatchlist(id, stockId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Response.success(HttpStatus.CREATED, ResponseMessages.WATCHLIST_STOCK_ADDED, item));
    }

    @Operation(summary = "Remove stock from watchlist", description = "Removes a stock from the specified user watchlist and records a WATCHLIST_REMOVED activity.")
    @ApiResponse(responseCode = "200", description = "Stock removed from watchlist successfully")
    @ApiResponse(responseCode = "400", description = "Invalid UUID")
    @ApiResponse(responseCode = "401", description = "Authentication required or invalid JWT token")
    @ApiResponse(responseCode = "404", description = "Watchlist or watchlist stock entry not found")
    @DeleteMapping("/{id}/stocks/{stockId}")
    public ResponseEntity<Response<Void>> removeStockFromWatchlist(
            @Parameter(description = "Watchlist UUID")
            @PathVariable UUID id,
            @Parameter(description = "Stock UUID")
            @PathVariable UUID stockId
    ) {
        watchlistService.removeStockFromWatchlist(id, stockId);
        return ResponseEntity.ok(Response.success(ResponseMessages.WATCHLIST_STOCK_REMOVED, null));
    }
}
