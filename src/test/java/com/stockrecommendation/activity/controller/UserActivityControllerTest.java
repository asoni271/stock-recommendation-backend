package com.stockrecommendation.activity.controller;

import com.stockrecommendation.activity.dto.UserActivityResponseDTO;
import com.stockrecommendation.activity.service.UserActivityService;
import com.stockrecommendation.auth.security.AuthenticatedUser;
import com.stockrecommendation.auth.security.JwtAuthenticationFilter;
import com.stockrecommendation.auth.security.RestAccessDeniedHandler;
import com.stockrecommendation.auth.security.RestAuthenticationEntryPoint;
import com.stockrecommendation.auth.util.JwtUtil;
import com.stockrecommendation.common.config.SecurityConfig;
import com.stockrecommendation.common.constant.ErrorCode;
import com.stockrecommendation.common.constant.ResponseMessages;
import com.stockrecommendation.common.exception.BadRequestException;
import com.stockrecommendation.common.exception.ConflictException;
import com.stockrecommendation.common.exception.ResourceNotFoundException;
import com.stockrecommendation.common.exception.handler.GlobalExceptionHandler;
import com.stockrecommendation.user.enumeration.UserStatus;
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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserActivityController.class)
@Import({
        GlobalExceptionHandler.class,
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtUtil.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class
})
class UserActivityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @MockitoBean
    private UserActivityService userActivityService;

    private UUID userId;
    private UUID stockId;
    private UUID activityId;
    private UUID eventId;
    private String bearerToken;

    @BeforeEach
    void setUp() {
        userId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        stockId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        activityId = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
        eventId = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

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
    void recordActivity_whenAuthenticatedWithLocalDateTime_returns201Created() throws Exception {
        UserActivityResponseDTO responseDTO = UserActivityResponseDTO.builder()
                .id(activityId)
                .userId(userId)
                .stockId(stockId)
                .stockSymbol("RELIANCE")
                .activityType("STOCK_VIEWED")
                .weight(new BigDecimal("1.0000"))
                .eventId(eventId)
                .occurredAt(Instant.parse("2026-12-02T10:30:00Z"))
                .metadata(Map.of("source", "STOCK_DETAILS_PAGE"))
                .createdAt(Instant.parse("2026-12-02T10:30:01Z"))
                .idempotentReplay(false)
                .build();

        when(userActivityService.recordActivity(any())).thenReturn(responseDTO);

        String payload = """
                {
                  "stockId": "%s",
                  "activityType": "STOCK_VIEWED",
                  "occurredAt": "2026-12-02T10:30:00",
                  "metadata": {
                    "source": "STOCK_DETAILS_PAGE"
                  }
                }
                """.formatted(stockId);

        mockMvc.perform(post("/api/v1/activities")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.message").value(ResponseMessages.ACTIVITY_RECORDED))
                .andExpect(jsonPath("$.data.id").value(activityId.toString()))
                .andExpect(jsonPath("$.data.userId").value(userId.toString()))
                .andExpect(jsonPath("$.data.stockId").value(stockId.toString()))
                .andExpect(jsonPath("$.data.activityType").value("STOCK_VIEWED"))
                .andExpect(jsonPath("$.data.occurredAt").value("2026-12-02T10:30:00Z"))
                .andExpect(jsonPath("$.data.idempotentReplay").doesNotExist());
    }

    @Test
    void recordActivity_whenIdempotentReplay_returns200Ok() throws Exception {
        UserActivityResponseDTO responseDTO = UserActivityResponseDTO.builder()
                .id(activityId)
                .userId(userId)
                .stockId(stockId)
                .stockSymbol("RELIANCE")
                .activityType("STOCK_VIEWED")
                .eventId(eventId)
                .occurredAt(Instant.parse("2026-12-02T10:30:00Z"))
                .idempotentReplay(true)
                .build();

        when(userActivityService.recordActivity(any())).thenReturn(responseDTO);

        String payload = """
                {
                  "eventId": "%s",
                  "stockId": "%s",
                  "activityType": "STOCK_VIEWED"
                }
                """.formatted(eventId, stockId);

        mockMvc.perform(post("/api/v1/activities")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value(ResponseMessages.ACTIVITY_ALREADY_RECORDED))
                .andExpect(jsonPath("$.data.eventId").value(eventId.toString()));
    }

    @Test
    void recordActivity_whenUnauthenticated_returns401Unauthorized() throws Exception {
        String payload = """
                {
                  "stockId": "%s",
                  "activityType": "STOCK_VIEWED"
                }
                """.formatted(stockId);

        mockMvc.perform(post("/api/v1/activities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.UNAUTHORIZED.getCode()));

        verifyNoInteractions(userActivityService);
    }

    @Test
    void recordActivity_withInvalidJwtToken_returns401Unauthorized() throws Exception {
        String payload = """
                {
                  "stockId": "%s",
                  "activityType": "STOCK_VIEWED"
                }
                """.formatted(stockId);

        mockMvc.perform(post("/api/v1/activities")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.UNAUTHORIZED.getCode()));

        verifyNoInteractions(userActivityService);
    }

    @Test
    void recordActivity_withBlankActivityType_returns400ValidationError() throws Exception {
        String payload = """
                {
                  "stockId": "%s",
                  "activityType": "   "
                }
                """.formatted(stockId);

        mockMvc.perform(post("/api/v1/activities")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.VALIDATION_ERROR.getCode()))
                .andExpect(jsonPath("$.error.validationErrors[0].field").value("activityType"));

        verifyNoInteractions(userActivityService);
    }

    @Test
    void recordActivity_withInvalidStockUuidFormat_returns400MalformedRequest() throws Exception {
        String payload = """
                {
                  "stockId": "not-a-uuid",
                  "activityType": "STOCK_VIEWED"
                }
                """;

        mockMvc.perform(post("/api/v1/activities")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.MALFORMED_REQUEST.getCode()));

        verifyNoInteractions(userActivityService);
    }

    @Test
    void recordActivity_withInvalidOccurredAtFormat_returns400MalformedRequest() throws Exception {
        String payload = """
                {
                  "stockId": "%s",
                  "activityType": "STOCK_VIEWED",
                  "occurredAt": "not-a-timestamp"
                }
                """.formatted(stockId);

        mockMvc.perform(post("/api/v1/activities")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.MALFORMED_REQUEST.getCode()));

        verifyNoInteractions(userActivityService);
    }

    @Test
    void recordActivity_whenStockSearchedWithoutStockId_returns201Created() throws Exception {
        UserActivityResponseDTO responseDTO = UserActivityResponseDTO.builder()
                .id(activityId)
                .userId(userId)
                .activityType("STOCK_SEARCHED")
                .weight(new BigDecimal("2.0000"))
                .eventId(eventId)
                .occurredAt(Instant.parse("2026-12-02T10:30:00Z"))
                .metadata(Map.of("searchTerm", "TCS"))
                .idempotentReplay(false)
                .build();

        when(userActivityService.recordActivity(any())).thenReturn(responseDTO);

        String payload = """
                {
                  "activityType": "STOCK_SEARCHED",
                  "occurredAt": "2026-12-02T10:30:00Z",
                  "metadata": {
                    "searchTerm": "TCS"
                  }
                }
                """;

        mockMvc.perform(post("/api/v1/activities")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.stockId").doesNotExist())
                .andExpect(jsonPath("$.data.activityType").value("STOCK_SEARCHED"))
                .andExpect(jsonPath("$.data.metadata.searchTerm").value("TCS"));
    }

    @Test
    void recordActivity_whenPayloadContainsSpoofedUserId_ignoresItAndUsesJwtUser() throws Exception {
        UUID spoofedUserId = UUID.fromString("99999999-9999-9999-9999-999999999999");
        UserActivityResponseDTO responseDTO = UserActivityResponseDTO.builder()
                .id(activityId)
                .userId(userId)
                .stockId(stockId)
                .stockSymbol("RELIANCE")
                .activityType("STOCK_VIEWED")
                .eventId(eventId)
                .occurredAt(Instant.parse("2026-12-02T10:30:00Z"))
                .idempotentReplay(false)
                .build();

        when(userActivityService.recordActivity(any())).thenReturn(responseDTO);

        String payload = """
                {
                  "userId": "%s",
                  "stockId": "%s",
                  "activityType": "STOCK_VIEWED"
                }
                """.formatted(spoofedUserId, stockId);

        mockMvc.perform(post("/api/v1/activities")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.userId").value(userId.toString()));
    }

    @Test
    void recordActivity_withInvalidActivityType_returns400BadRequest() throws Exception {
        when(userActivityService.recordActivity(any()))
                .thenThrow(new BadRequestException(ErrorCode.INVALID_ACTIVITY_TYPE, "Invalid activity type: 'BAD_TYPE'"));

        String payload = """
                {
                  "stockId": "%s",
                  "activityType": "BAD_TYPE"
                }
                """.formatted(stockId);

        mockMvc.perform(post("/api/v1/activities")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.INVALID_ACTIVITY_TYPE.getCode()));
    }

    @Test
    void recordActivity_whenStockNotFound_returns404NotFound() throws Exception {
        when(userActivityService.recordActivity(any()))
                .thenThrow(new ResourceNotFoundException(ErrorCode.STOCK_NOT_FOUND, "Stock", "id", stockId));

        String payload = """
                {
                  "stockId": "%s",
                  "activityType": "STOCK_VIEWED"
                }
                """.formatted(stockId);

        mockMvc.perform(post("/api/v1/activities")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.STOCK_NOT_FOUND.getCode()));
    }

    @Test
    void recordActivity_whenEventIdConflictsWithAnotherUser_returns409Conflict() throws Exception {
        when(userActivityService.recordActivity(any()))
                .thenThrow(new ConflictException(ErrorCode.EVENT_ID_CONFLICT, "Event ID is already associated with another user"));

        String payload = """
                {
                  "eventId": "%s",
                  "stockId": "%s",
                  "activityType": "STOCK_VIEWED"
                }
                """.formatted(eventId, stockId);

        mockMvc.perform(post("/api/v1/activities")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.EVENT_ID_CONFLICT.getCode()));
    }
}
