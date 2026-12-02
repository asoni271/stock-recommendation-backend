package com.stockrecommendation.watchlist.controller;

import com.stockrecommendation.auth.security.AuthenticatedUser;
import com.stockrecommendation.auth.security.JwtAuthenticationFilter;
import com.stockrecommendation.auth.security.RestAccessDeniedHandler;
import com.stockrecommendation.auth.security.RestAuthenticationEntryPoint;
import com.stockrecommendation.auth.util.JwtUtil;
import com.stockrecommendation.common.config.SecurityConfig;
import com.stockrecommendation.common.constant.ErrorCode;
import com.stockrecommendation.common.constant.ResponseMessages;
import com.stockrecommendation.common.exception.ConflictException;
import com.stockrecommendation.common.exception.ResourceNotFoundException;
import com.stockrecommendation.common.exception.handler.GlobalExceptionHandler;
import com.stockrecommendation.user.enumeration.UserStatus;
import com.stockrecommendation.watchlist.dto.WatchlistDetailResponse;
import com.stockrecommendation.watchlist.dto.WatchlistItemResponse;
import com.stockrecommendation.watchlist.dto.WatchlistResponse;
import com.stockrecommendation.watchlist.service.WatchlistService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WatchlistController.class)
@Import({
        GlobalExceptionHandler.class,
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtUtil.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class
})
class WatchlistControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @MockitoBean
    private WatchlistService watchlistService;

    private UUID userId;
    private UUID watchlistId;
    private UUID stockId;
    private String bearerToken;

    @BeforeEach
    void setUp() {
        userId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        watchlistId = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
        stockId = UUID.fromString("11111111-1111-1111-1111-111111111111");

        AuthenticatedUser principal = new AuthenticatedUser(
                userId,
                "investor1",
                "investor1@example.com",
                "",
                UserStatus.ACTIVE,
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
        bearerToken = "Bearer " + jwtUtil.generateAccessToken(principal);
    }

    @Test
    void createWatchlist_whenAuthenticated_returns201Created() throws Exception {
        WatchlistResponse response = WatchlistResponse.builder()
                .id(watchlistId)
                .userId(userId)
                .name("Long Term Core")
                .description("Blue-chip holdings")
                .isDefault(true)
                .itemCount(0)
                .createdAt(Instant.parse("2026-12-02T10:00:00Z"))
                .build();

        when(watchlistService.createWatchlist(any())).thenReturn(response);

        String payload = """
                {
                  "name": "Long Term Core",
                  "description": "Blue-chip holdings",
                  "isDefault": true
                }
                """;

        mockMvc.perform(post("/api/v1/watchlists")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.message").value(ResponseMessages.WATCHLIST_CREATED))
                .andExpect(jsonPath("$.data.id").value(watchlistId.toString()))
                .andExpect(jsonPath("$.data.name").value("Long Term Core"))
                .andExpect(jsonPath("$.data.isDefault").value(true));
    }

    @Test
    void createWatchlist_whenUnauthenticated_returns401Unauthorized() throws Exception {
        mockMvc.perform(post("/api/v1/watchlists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Core\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.UNAUTHORIZED.getCode()));

        verifyNoInteractions(watchlistService);
    }

    @Test
    void createWatchlist_withBlankName_returns400ValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/watchlists")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.VALIDATION_ERROR.getCode()))
                .andExpect(jsonPath("$.error.validationErrors[0].field").value("name"));

        verifyNoInteractions(watchlistService);
    }

    @Test
    void createWatchlist_whenDuplicateName_returns409Conflict() throws Exception {
        when(watchlistService.createWatchlist(any()))
                .thenThrow(new ConflictException(ErrorCode.WATCHLIST_ALREADY_EXISTS, "Watchlist 'Core' already exists"));

        mockMvc.perform(post("/api/v1/watchlists")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Core\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.WATCHLIST_ALREADY_EXISTS.getCode()));
    }

    @Test
    void getUserWatchlists_whenAuthenticated_returns200WithWatchlists() throws Exception {
        WatchlistResponse response = WatchlistResponse.builder()
                .id(watchlistId)
                .userId(userId)
                .name("Long Term Core")
                .isDefault(true)
                .itemCount(2)
                .build();

        when(watchlistService.getUserWatchlists()).thenReturn(List.of(response));

        mockMvc.perform(get("/api/v1/watchlists")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value(ResponseMessages.WATCHLISTS_FETCHED))
                .andExpect(jsonPath("$.data[0].id").value(watchlistId.toString()))
                .andExpect(jsonPath("$.data[0].itemCount").value(2));
    }

    @Test
    void getUserWatchlists_whenUnauthenticated_returns401Unauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/watchlists"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value(ErrorCode.UNAUTHORIZED.getCode()));

        verifyNoInteractions(watchlistService);
    }

    @Test
    void getWatchlistDetails_whenAuthenticated_returns200WithItems() throws Exception {
        WatchlistDetailResponse details = WatchlistDetailResponse.builder()
                .id(watchlistId)
                .userId(userId)
                .name("Long Term Core")
                .isDefault(true)
                .itemCount(1)
                .items(List.of(WatchlistItemResponse.builder()
                        .id(UUID.randomUUID())
                        .watchlistId(watchlistId)
                        .stockId(stockId)
                        .symbol("HDFCBANK")
                        .companyName("HDFC Bank Limited")
                        .exchangeCode("NSE")
                        .sectorName("Financial Services")
                        .sortOrder(1)
                        .addedAt(Instant.parse("2026-12-02T10:00:00Z"))
                        .build()))
                .build();

        when(watchlistService.getWatchlistDetails(watchlistId)).thenReturn(details);

        mockMvc.perform(get("/api/v1/watchlists/{id}", watchlistId)
                        .header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value(ResponseMessages.WATCHLIST_DETAILS_FETCHED))
                .andExpect(jsonPath("$.data.id").value(watchlistId.toString()))
                .andExpect(jsonPath("$.data.items[0].symbol").value("HDFCBANK"));
    }

    @Test
    void getWatchlistDetails_whenNotFound_returns404() throws Exception {
        when(watchlistService.getWatchlistDetails(watchlistId))
                .thenThrow(new ResourceNotFoundException(ErrorCode.WATCHLIST_NOT_FOUND, "Watchlist", "id", watchlistId));

        mockMvc.perform(get("/api/v1/watchlists/{id}", watchlistId)
                        .header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value(ErrorCode.WATCHLIST_NOT_FOUND.getCode()));
    }

    @Test
    void getWatchlistDetails_withInvalidUuid_returns400TypeMismatch() throws Exception {
        mockMvc.perform(get("/api/v1/watchlists/not-a-uuid")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value(ErrorCode.TYPE_MISMATCH.getCode()));
    }

    @Test
    void addStockToWatchlist_withoutRequestBody_returns201Created() throws Exception {
        WatchlistItemResponse item = WatchlistItemResponse.builder()
                .id(UUID.randomUUID())
                .watchlistId(watchlistId)
                .stockId(stockId)
                .symbol("HDFCBANK")
                .companyName("HDFC Bank Limited")
                .addedAt(Instant.parse("2026-12-02T10:00:00Z"))
                .build();

        when(watchlistService.addStockToWatchlist(eq(watchlistId), eq(stockId), any())).thenReturn(item);

        mockMvc.perform(post("/api/v1/watchlists/{id}/stocks/{stockId}", watchlistId, stockId)
                        .header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.message").value(ResponseMessages.WATCHLIST_STOCK_ADDED))
                .andExpect(jsonPath("$.data.stockId").value(stockId.toString()));
    }

    @Test
    void addStockToWatchlist_whenAlreadyInWatchlist_returns409Conflict() throws Exception {
        when(watchlistService.addStockToWatchlist(eq(watchlistId), eq(stockId), any()))
                .thenThrow(new ConflictException(ErrorCode.WATCHLIST_ITEM_ALREADY_EXISTS, "Stock already in watchlist"));

        mockMvc.perform(post("/api/v1/watchlists/{id}/stocks/{stockId}", watchlistId, stockId)
                        .header(HttpHeaders.AUTHORIZATION, bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notes\":\"Watch closely\",\"sortOrder\":1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value(ErrorCode.WATCHLIST_ITEM_ALREADY_EXISTS.getCode()));
    }

    @Test
    void removeStockFromWatchlist_returns200Ok() throws Exception {
        doNothing().when(watchlistService).removeStockFromWatchlist(watchlistId, stockId);

        mockMvc.perform(delete("/api/v1/watchlists/{id}/stocks/{stockId}", watchlistId, stockId)
                        .header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value(ResponseMessages.WATCHLIST_STOCK_REMOVED));
    }

    @Test
    void removeStockFromWatchlist_whenMissingItem_returns404NotFound() throws Exception {
        doThrow(new ResourceNotFoundException(ErrorCode.WATCHLIST_ITEM_NOT_FOUND, "WatchlistItem", "stockId", stockId))
                .when(watchlistService).removeStockFromWatchlist(watchlistId, stockId);

        mockMvc.perform(delete("/api/v1/watchlists/{id}/stocks/{stockId}", watchlistId, stockId)
                        .header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value(ErrorCode.WATCHLIST_ITEM_NOT_FOUND.getCode()));
    }
}
