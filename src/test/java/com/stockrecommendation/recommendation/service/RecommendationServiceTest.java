package com.stockrecommendation.recommendation.service;

import com.stockrecommendation.activity.entity.ActivityType;
import com.stockrecommendation.activity.entity.UserActivity;
import com.stockrecommendation.activity.repository.ActivityTypeRepository;
import com.stockrecommendation.activity.repository.UserActivityRepository;
import com.stockrecommendation.auth.security.AuthenticatedUserResolver;
import com.stockrecommendation.common.exception.BadRequestException;
import com.stockrecommendation.recommendation.client.RecommendationMlClient;
import com.stockrecommendation.recommendation.dto.RecommendationRequest;
import com.stockrecommendation.recommendation.dto.RecommendationResponse;
import com.stockrecommendation.recommendation.dto.RecommendedStockResponse;
import com.stockrecommendation.stock.entity.Exchange;
import com.stockrecommendation.stock.entity.Industry;
import com.stockrecommendation.stock.entity.Sector;
import com.stockrecommendation.stock.entity.Stock;
import com.stockrecommendation.stock.enumeration.MarketCapCategory;
import com.stockrecommendation.stock.repository.StockRepository;
import com.stockrecommendation.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {

    @Mock
    private AuthenticatedUserResolver authenticatedUserResolver;

    @Mock
    private UserActivityRepository userActivityRepository;

    @Mock
    private ActivityTypeRepository activityTypeRepository;

    @Mock
    private StockRepository stockRepository;

    @Mock
    private RecommendationMlClient recommendationMlClient;

    @InjectMocks
    private RecommendationService recommendationService;

    private final UUID userId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

    @Test
    void getRecommendations_filtersEligibleActivitiesAndCallsMlClient() {
        User user = User.builder().id(userId).username("investor1").build();
        when(authenticatedUserResolver.resolveActiveUser()).thenReturn(user);

        Instant t1 = Instant.parse("2026-12-03T10:00:00Z");
        Instant t2 = Instant.parse("2026-12-03T09:00:00Z");
        Instant t3 = Instant.parse("2026-12-03T08:00:00Z");

        UserActivity viewed = activity("TCS", true, "STOCK_VIEWED", t1);
        UserActivity watchlistAdded = activity("INFY", true, "WATCHLIST_ADDED", t2);
        UserActivity compared = activity("HDFCBANK", true, "STOCK_COMPARED", t3);
        UserActivity searchWithoutStock = activity(null, true, "STOCK_SEARCHED", t1);
        UserActivity watchlistRemoved = activity("WIPRO", true, "WATCHLIST_REMOVED", t1);
        UserActivity zeroWeightActivity = activity("WIPRO", true, "IGNORED_ZERO_WEIGHT", t1);
        UserActivity inactiveStockViewed = activity("DELISTED", false, "STOCK_VIEWED", t1);

        when(activityTypeRepository.findAll()).thenReturn(List.of(
                ActivityType.builder().code("STOCK_VIEWED").defaultWeight(new BigDecimal("1.0000")).build(),
                ActivityType.builder().code("STOCK_COMPARED").defaultWeight(new BigDecimal("3.0000")).build(),
                ActivityType.builder().code("WATCHLIST_ADDED").defaultWeight(new BigDecimal("5.0000")).build(),
                ActivityType.builder().code("WATCHLIST_REMOVED").defaultWeight(new BigDecimal("-5.0000")).build(),
                ActivityType.builder().code("IGNORED_ZERO_WEIGHT").defaultWeight(BigDecimal.ZERO).build()
        ));

        when(userActivityRepository.findByUserIdOrderByOccurredAtDesc(
                eq(userId),
                eq(PageRequest.of(0, RecommendationService.ACTIVITY_HISTORY_LIMIT))
        )).thenReturn(new PageImpl<>(List.of(
                viewed,
                searchWithoutStock,
                watchlistAdded,
                watchlistRemoved,
                zeroWeightActivity,
                inactiveStockViewed,
                compared
        )));

        when(stockRepository.findByActiveTrueOrderBySymbolAsc()).thenReturn(List.of(
                stock("TCS", "Tata Consultancy Services Limited", "INE467B01029", "NSE", "Information Technology", "IT Consulting & Software", MarketCapCategory.LARGE),
                stock("TCS", "Tata Consultancy Services Limited", "INE467B01029", "BSE", "Information Technology", "IT Consulting & Software", MarketCapCategory.LARGE),
                stock("INFY", "Infosys Limited", "INE009A01021", "NSE", "Information Technology", "IT Consulting & Software", MarketCapCategory.LARGE),
                stock("HDFCBANK", "HDFC Bank Limited", "INE040A01034", "NSE", "Financial Services", "Private Sector Banks", MarketCapCategory.LARGE),
                stock("WIPRO", "Wipro Limited", "INE075A01022", "NSE", "Information Technology", "IT Consulting & Software", MarketCapCategory.LARGE),
                stock("RELIANCE", "Reliance Industries Limited", "INE002A01018", "NSE", "Energy", "Oil, Gas & Consumable Fuels", MarketCapCategory.LARGE)
        ));

        RecommendationResponse expectedResponse = new RecommendationResponse(
                userId.toString(),
                List.of(new RecommendedStockResponse("RELIANCE", new BigDecimal("0.92")))
        );
        when(recommendationMlClient.getRecommendations(any())).thenReturn(expectedResponse);

        RecommendationResponse result = recommendationService.getRecommendations(3);

        assertThat(result).isEqualTo(expectedResponse);

        ArgumentCaptor<RecommendationRequest> captor = ArgumentCaptor.forClass(RecommendationRequest.class);
        verify(recommendationMlClient).getRecommendations(captor.capture());

        RecommendationRequest sentRequest = captor.getValue();
        assertThat(sentRequest.user_id()).isEqualTo(userId.toString());
        assertThat(sentRequest.top_n()).isEqualTo(3);
        assertThat(sentRequest.activities()).hasSize(4);
        assertThat(sentRequest.activities().get(0).stock_symbol()).isEqualTo("TCS");
        assertThat(sentRequest.activities().get(0).activity_type()).isEqualTo("STOCK_VIEWED");
        assertThat(sentRequest.activities().get(0).occurred_at()).isEqualTo(t1);
        assertThat(sentRequest.activities().get(1).stock_symbol()).isEqualTo("INFY");
        assertThat(sentRequest.activities().get(1).activity_type()).isEqualTo("WATCHLIST_ADDED");
        assertThat(sentRequest.activities().get(2).stock_symbol()).isEqualTo("WIPRO");
        assertThat(sentRequest.activities().get(2).activity_type()).isEqualTo("WATCHLIST_REMOVED");
        assertThat(sentRequest.activities().get(3).stock_symbol()).isEqualTo("HDFCBANK");
        assertThat(sentRequest.activities().get(3).activity_type()).isEqualTo("STOCK_COMPARED");
        assertThat(sentRequest.activity_weights())
                .containsEntry("STOCK_VIEWED", new BigDecimal("1.0000"))
                .containsEntry("WATCHLIST_REMOVED", new BigDecimal("-5.0000"));
        assertThat(sentRequest.stocks()).hasSize(5);
        assertThat(sentRequest.stocks().get(0).stock_symbol()).isEqualTo("TCS");
        assertThat(sentRequest.stocks().get(0).sector()).isEqualTo("Information Technology");
        assertThat(sentRequest.stocks().get(0).industry()).isEqualTo("IT Consulting & Software");
        assertThat(sentRequest.stocks().get(0).market_cap_category()).isEqualTo("LARGE");
    }

    @Test
    void getRecommendations_whenNoEligibleActivities_returnsEmptyWithoutCallingMlClient() {
        User user = User.builder().id(userId).username("investor1").build();
        when(authenticatedUserResolver.resolveActiveUser()).thenReturn(user);

        UserActivity searchWithoutStock = activity(null, true, "STOCK_SEARCHED", Instant.parse("2026-12-03T10:00:00Z"));
        when(userActivityRepository.findByUserIdOrderByOccurredAtDesc(
                eq(userId),
                eq(PageRequest.of(0, RecommendationService.ACTIVITY_HISTORY_LIMIT))
        )).thenReturn(new PageImpl<>(List.of(searchWithoutStock)));

        RecommendationResponse result = recommendationService.getRecommendations(null);

        assertThat(result.user_id()).isEqualTo(userId.toString());
        assertThat(result.recommendations()).isEmpty();
        verifyNoInteractions(recommendationMlClient);
    }

    @Test
    void getRecommendations_whenNoActiveStocksInCatalog_returnsEmptyWithoutCallingMlClient() {
        User user = User.builder().id(userId).username("investor1").build();
        when(authenticatedUserResolver.resolveActiveUser()).thenReturn(user);

        UserActivity viewed = activity("TCS", true, "STOCK_VIEWED", Instant.parse("2026-12-03T10:00:00Z"));
        when(activityTypeRepository.findAll()).thenReturn(List.of(
                ActivityType.builder().code("STOCK_VIEWED").defaultWeight(BigDecimal.ONE).build()
        ));
        when(userActivityRepository.findByUserIdOrderByOccurredAtDesc(
                eq(userId),
                eq(PageRequest.of(0, RecommendationService.ACTIVITY_HISTORY_LIMIT))
        )).thenReturn(new PageImpl<>(List.of(viewed)));
        when(stockRepository.findByActiveTrueOrderBySymbolAsc()).thenReturn(List.of());

        RecommendationResponse result = recommendationService.getRecommendations(5);

        assertThat(result.user_id()).isEqualTo(userId.toString());
        assertThat(result.recommendations()).isEmpty();
        verifyNoInteractions(recommendationMlClient);
    }

    @Test
    void getRecommendations_whenTopNInvalid_throwsBadRequest() {
        assertThatThrownBy(() -> recommendationService.getRecommendations(0))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> recommendationService.getRecommendations(51))
                .isInstanceOf(BadRequestException.class);

        verifyNoInteractions(authenticatedUserResolver, userActivityRepository, activityTypeRepository, stockRepository, recommendationMlClient);
    }

    private Stock stock(
            String symbol,
            String companyName,
            String isin,
            String exchangeCode,
            String sectorName,
            String industryName,
            MarketCapCategory marketCapCategory
    ) {
        return Stock.builder()
                .symbol(symbol)
                .companyName(companyName)
                .isin(isin)
                .exchange(Exchange.builder().code(exchangeCode).build())
                .sector(Sector.builder().name(sectorName).build())
                .industry(Industry.builder().name(industryName).build())
                .marketCapCategory(marketCapCategory)
                .active(true)
                .build();
    }

    private UserActivity activity(String symbol, boolean active, String typeCode, Instant occurredAt) {
        Stock stock = symbol != null ? Stock.builder().symbol(symbol).active(active).build() : null;
        ActivityType activityType = ActivityType.builder().code(typeCode).defaultWeight(BigDecimal.ONE).build();
        return UserActivity.builder()
                .stock(stock)
                .activityType(activityType)
                .occurredAt(occurredAt)
                .build();
    }
}
