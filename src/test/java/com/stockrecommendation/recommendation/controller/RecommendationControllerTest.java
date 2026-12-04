package com.stockrecommendation.recommendation.controller;

import com.stockrecommendation.auth.security.AuthenticatedUser;
import com.stockrecommendation.auth.security.JwtAuthenticationFilter;
import com.stockrecommendation.auth.security.RestAccessDeniedHandler;
import com.stockrecommendation.auth.security.RestAuthenticationEntryPoint;
import com.stockrecommendation.auth.util.JwtUtil;
import com.stockrecommendation.common.config.SecurityConfig;
import com.stockrecommendation.common.constant.ErrorCode;
import com.stockrecommendation.common.exception.handler.GlobalExceptionHandler;
import com.stockrecommendation.recommendation.dto.RecommendationResponse;
import com.stockrecommendation.recommendation.dto.RecommendedStockResponse;
import com.stockrecommendation.recommendation.service.RecommendationService;
import com.stockrecommendation.user.enumeration.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RecommendationController.class)
@Import({
        GlobalExceptionHandler.class,
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtUtil.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class
})
class RecommendationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @MockitoBean
    private RecommendationService recommendationService;

    private UUID userId;
    private String bearerToken;

    @BeforeEach
    void setUp() {
        userId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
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
    void getRecommendations_whenAuthenticatedWithTopN_returnsRecommendations() throws Exception {
        RecommendationResponse response = new RecommendationResponse(
                userId.toString(),
                List.of(
                        new RecommendedStockResponse("TCS", new BigDecimal("0.945")),
                        new RecommendedStockResponse("INFY", new BigDecimal("0.875"))
                )
        );
        when(recommendationService.getRecommendations(3)).thenReturn(response);

        mockMvc.perform(get("/api/v1/recommendations")
                        .param("topN", "3")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user_id").value(userId.toString()))
                .andExpect(jsonPath("$.recommendations[0].stock_symbol").value("TCS"))
                .andExpect(jsonPath("$.recommendations[0].score").value(0.945))
                .andExpect(jsonPath("$.recommendations[1].stock_symbol").value("INFY"))
                .andExpect(jsonPath("$.recommendations[1].score").value(0.875));

        verify(recommendationService).getRecommendations(3);
    }

    @Test
    void getRecommendations_whenTopNOmitted_usesDefault5() throws Exception {
        RecommendationResponse response = new RecommendationResponse(userId.toString(), List.of());
        when(recommendationService.getRecommendations(5)).thenReturn(response);

        mockMvc.perform(get("/api/v1/recommendations")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user_id").value(userId.toString()))
                .andExpect(jsonPath("$.recommendations").isArray())
                .andExpect(jsonPath("$.recommendations").isEmpty());

        verify(recommendationService).getRecommendations(5);
    }

    @Test
    void getRecommendations_whenTopNInvalid_returns400ValidationError() throws Exception {
        mockMvc.perform(get("/api/v1/recommendations")
                        .param("topN", "0")
                        .header(HttpHeaders.AUTHORIZATION, bearerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.VALIDATION_ERROR.getCode()))
                .andExpect(jsonPath("$.error.validationErrors[0].field").value("topN"));

        verifyNoInteractions(recommendationService);
    }

    @Test
    void getRecommendations_whenUnauthenticated_returns401Unauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/recommendations").param("topN", "3"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error.code").value(ErrorCode.UNAUTHORIZED.getCode()));

        verifyNoInteractions(recommendationService);
    }
}
