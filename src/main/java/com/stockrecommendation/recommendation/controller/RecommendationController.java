package com.stockrecommendation.recommendation.controller;

import com.stockrecommendation.common.config.OpenApiConfig;
import com.stockrecommendation.common.constant.ApiConstants;
import com.stockrecommendation.recommendation.dto.RecommendationResponse;
import com.stockrecommendation.recommendation.service.RecommendationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes personalized stock recommendation endpoints for the React frontend.
 * User identity and activity history are resolved server-side from Spring Security and PostgreSQL.
 */
@RestController
@RequestMapping(ApiConstants.RECOMMENDATIONS_BASE_PATH)
@RequiredArgsConstructor
@Validated
@Tag(name = "Recommendations", description = "Endpoints for generating personalized stock recommendations")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
public class RecommendationController {

    private final RecommendationService recommendationService;

    @Operation(
            summary = "Get personalized stock recommendations",
            description = "Derives the authenticated user from the JWT security context, loads their recent "
                    + "stock activities from PostgreSQL, and queries the Python ML service."
    )
    @ApiResponse(responseCode = "200", description = "Recommendations generated successfully")
    @ApiResponse(responseCode = "400", description = "Invalid topN query parameter")
    @ApiResponse(responseCode = "401", description = "Authentication required or invalid JWT token")
    @GetMapping
    public RecommendationResponse getRecommendations(
            @Parameter(description = "Maximum number of stock recommendations to return (1-50)", example = "5")
            @RequestParam(name = "topN", defaultValue = "5")
            @Min(value = 1, message = "topN must be at least 1")
            @Max(value = 50, message = "topN must not exceed 50") Integer topN
    ) {
        return recommendationService.getRecommendations(topN);
    }
}
