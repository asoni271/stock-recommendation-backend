package com.stockrecommendation.recommendation.service;

import com.stockrecommendation.activity.entity.ActivityType;
import com.stockrecommendation.activity.entity.UserActivity;
import com.stockrecommendation.activity.repository.ActivityTypeRepository;
import com.stockrecommendation.activity.repository.UserActivityRepository;
import com.stockrecommendation.auth.security.AuthenticatedUserResolver;
import com.stockrecommendation.common.constant.ErrorCode;
import com.stockrecommendation.common.exception.BadRequestException;
import com.stockrecommendation.recommendation.client.RecommendationMlClient;
import com.stockrecommendation.recommendation.dto.RecommendationRequest;
import com.stockrecommendation.recommendation.dto.RecommendationResponse;
import com.stockrecommendation.recommendation.dto.StockActivityRequest;
import com.stockrecommendation.recommendation.dto.StockFeatureRequest;
import com.stockrecommendation.stock.entity.Stock;
import com.stockrecommendation.stock.repository.StockRepository;
import com.stockrecommendation.user.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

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

    private static final List<String> EXCHANGE_PRIORITY = List.of("NSE", "BSE", "NASDAQ", "NYSE");

    private final AuthenticatedUserResolver authenticatedUserResolver;
    private final UserActivityRepository userActivityRepository;
    private final ActivityTypeRepository activityTypeRepository;
    private final StockRepository stockRepository;
    private final RecommendationMlClient recommendationMlClient;

    @Transactional(readOnly = true)
    public RecommendationResponse getRecommendations(Integer topN) {
        int resolvedTopN = resolveTopN(topN);
        User authenticatedUser = authenticatedUserResolver.resolveActiveUser();
        String userId = authenticatedUser.getId().toString();

        Map<String, BigDecimal> activityWeights = loadActivityWeights();

        List<UserActivity> recentActivities = userActivityRepository
                .findByUserIdOrderByOccurredAtDesc(
                        authenticatedUser.getId(),
                        PageRequest.of(0, ACTIVITY_HISTORY_LIMIT)
                )
                .getContent();

        List<StockActivityRequest> stockActivities = recentActivities.stream()
                .filter(activity -> isSupportedStockActivity(activity, activityWeights))
                .map(this::toStockActivityRequest)
                .toList();

        if (stockActivities.isEmpty()) {
            log.info("No supported stock activities found for user [{}]; returning empty recommendations", userId);
            return new RecommendationResponse(userId, List.of());
        }

        List<StockFeatureRequest> activeStocks = loadActiveStockFeatures();
        if (activeStocks.isEmpty()) {
            log.info("No active stocks found in catalog; returning empty recommendations for user [{}]", userId);
            return new RecommendationResponse(userId, List.of());
        }

        RecommendationRequest mlRequest = new RecommendationRequest(
                userId,
                stockActivities,
                activeStocks,
                activityWeights,
                resolvedTopN
        );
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

    private Map<String, BigDecimal> loadActivityWeights() {
        List<ActivityType> activityTypes = activityTypeRepository.findAll();
        Map<String, BigDecimal> weights = new LinkedHashMap<>();
        for (ActivityType activityType : activityTypes) {
            if (activityType == null
                    || activityType.getCode() == null
                    || activityType.getCode().isBlank()
                    || activityType.getDefaultWeight() == null) {
                continue;
            }
            String code = activityType.getCode().trim().toUpperCase(Locale.ROOT);
            weights.put(code, activityType.getDefaultWeight());
        }
        return weights;
    }

    private boolean isSupportedStockActivity(UserActivity activity, Map<String, BigDecimal> activityWeights) {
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
        BigDecimal weight = activityWeights.get(activityCode);
        return weight != null && weight.compareTo(BigDecimal.ZERO) != 0;
    }

    private StockActivityRequest toStockActivityRequest(UserActivity activity) {
        String symbol = activity.getStock().getSymbol().trim();
        String activityType = activity.getActivityType().getCode().trim().toUpperCase(Locale.ROOT);
        Instant occurredAt = activity.getOccurredAt();
        return new StockActivityRequest(symbol, activityType, occurredAt);
    }

    private List<StockFeatureRequest> loadActiveStockFeatures() {
        List<Stock> activeStocks = stockRepository.findByActiveTrueOrderBySymbolAsc();
        Map<String, Stock> uniqueBySymbol = new LinkedHashMap<>();
        for (Stock stock : activeStocks) {
            if (stock == null || stock.getSymbol() == null || stock.getSymbol().isBlank()) {
                continue;
            }
            String symbol = stock.getSymbol().trim().toUpperCase(Locale.ROOT);
            uniqueBySymbol.merge(symbol, stock, this::preferHigherPriorityExchange);
        }
        return uniqueBySymbol.values().stream()
                .map(this::toStockFeatureRequest)
                .toList();
    }

    private Stock preferHigherPriorityExchange(Stock existing, Stock candidate) {
        return exchangePriority(candidate) < exchangePriority(existing) ? candidate : existing;
    }

    private int exchangePriority(Stock stock) {
        if (stock.getExchange() == null || stock.getExchange().getCode() == null) {
            return EXCHANGE_PRIORITY.size();
        }
        int index = EXCHANGE_PRIORITY.indexOf(stock.getExchange().getCode().trim().toUpperCase(Locale.ROOT));
        return index >= 0 ? index : EXCHANGE_PRIORITY.size();
    }

    private StockFeatureRequest toStockFeatureRequest(Stock stock) {
        String symbol = stock.getSymbol().trim().toUpperCase(Locale.ROOT);
        String companyName = stock.getCompanyName() != null ? stock.getCompanyName().trim() : "";
        String isin = stock.getIsin() != null ? stock.getIsin().trim() : "";
        String sector = (stock.getSector() != null && stock.getSector().getName() != null)
                ? stock.getSector().getName().trim()
                : "Unknown";
        String industry = (stock.getIndustry() != null && stock.getIndustry().getName() != null)
                ? stock.getIndustry().getName().trim()
                : "Unknown";
        String marketCapCategory = stock.getMarketCapCategory() != null
                ? stock.getMarketCapCategory().name()
                : "UNKNOWN";
        return new StockFeatureRequest(symbol, companyName, isin, sector, industry, marketCapCategory);
    }
}
