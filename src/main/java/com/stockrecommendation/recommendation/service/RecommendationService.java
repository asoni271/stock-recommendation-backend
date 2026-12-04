package com.stockrecommendation.recommendation.service;

import com.stockrecommendation.activity.entity.UserActivity;
import com.stockrecommendation.activity.repository.UserActivityRepository;
import com.stockrecommendation.auth.security.AuthenticatedUserResolver;
import com.stockrecommendation.common.constant.ApiConstants;
import com.stockrecommendation.common.constant.ErrorCode;
import com.stockrecommendation.common.exception.BadRequestException;
import com.stockrecommendation.recommendation.client.RecommendationMlClient;
import com.stockrecommendation.recommendation.dto.RecommendationRequest;
import com.stockrecommendation.recommendation.dto.RecommendationResponse;
import com.stockrecommendation.recommendation.dto.StockActivityRequest;
import com.stockrecommendation.stock.entity.Stock;
import com.stockrecommendation.user.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Coordinates the recommendation workflow by loading the authenticated user's
 * stock activities from PostgreSQL and calling the Python ML service.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecommendationService {

    static final int DEFAULT_TOP_N = 5;
    static final int MAX_TOP_N = 50;
    static final int ACTIVITY_HISTORY_LIMIT = 100;

    static final Set<String> SUPPORTED_ACTIVITY_TYPES = Set.of(
            "STOCK_VIEWED",
            "STOCK_COMPARED",
            ApiConstants.ACTIVITY_TYPE_WATCHLIST_ADDED
    );

    private final AuthenticatedUserResolver authenticatedUserResolver;
    private final UserActivityRepository userActivityRepository;
    private final RecommendationMlClient recommendationMlClient;

    @Transactional(readOnly = true)
    public RecommendationResponse getRecommendations(Integer topN) {
        int resolvedTopN = resolveTopN(topN);
        User authenticatedUser = authenticatedUserResolver.resolveActiveUser();
        String userId = authenticatedUser.getId().toString();

        List<UserActivity> recentActivities = userActivityRepository
                .findByUserIdOrderByOccurredAtDesc(
                        authenticatedUser.getId(),
                        PageRequest.of(0, ACTIVITY_HISTORY_LIMIT)
                )
                .getContent();

        List<StockActivityRequest> stockActivities = recentActivities.stream()
                .filter(this::isSupportedStockActivity)
                .map(this::toStockActivityRequest)
                .toList();

        if (stockActivities.isEmpty()) {
            log.info("No supported stock activities found for user [{}]; returning empty recommendations", userId);
            return new RecommendationResponse(userId, List.of());
        }

        RecommendationRequest mlRequest = new RecommendationRequest(userId, stockActivities, resolvedTopN);
        return recommendationMlClient.getRecommendations(mlRequest);
    }

    private int resolveTopN(Integer topN) {
        if (topN == null) {
            return DEFAULT_TOP_N;
        }
        if (topN < 1 || topN > MAX_TOP_N) {
            throw new BadRequestException(
                    ErrorCode.INVALID_ARGUMENT,
                    String.format("topN must be between 1 and %d", MAX_TOP_N)
            );
        }
        return topN;
    }

    private boolean isSupportedStockActivity(UserActivity activity) {
        if (activity == null
                || activity.getOccurredAt() == null
                || activity.getActivityType() == null
                || activity.getActivityType().getCode() == null) {
            return false;
        }
        Stock stock = activity.getStock();
        if (stock == null || stock.getSymbol() == null || stock.getSymbol().isBlank()) {
            return false;
        }
        if (Boolean.FALSE.equals(stock.getActive())) {
            return false;
        }
        String activityCode = activity.getActivityType().getCode().trim().toUpperCase(Locale.ROOT);
        return SUPPORTED_ACTIVITY_TYPES.contains(activityCode);
    }

    private StockActivityRequest toStockActivityRequest(UserActivity activity) {
        String symbol = activity.getStock().getSymbol().trim();
        String activityType = activity.getActivityType().getCode().trim().toUpperCase(Locale.ROOT);
        Instant occurredAt = activity.getOccurredAt();
        return new StockActivityRequest(symbol, activityType, occurredAt);
    }
}
