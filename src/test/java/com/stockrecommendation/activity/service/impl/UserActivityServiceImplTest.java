package com.stockrecommendation.activity.service.impl;

import com.stockrecommendation.activity.dto.UserActivityRequestDTO;
import com.stockrecommendation.activity.dto.UserActivityResponseDTO;
import com.stockrecommendation.activity.entity.ActivityType;
import com.stockrecommendation.activity.entity.UserActivity;
import com.stockrecommendation.activity.mapper.UserActivityMapper;
import com.stockrecommendation.activity.repository.ActivityTypeRepository;
import com.stockrecommendation.activity.repository.UserActivityRepository;
import com.stockrecommendation.auth.security.AuthenticatedUser;
import com.stockrecommendation.auth.security.AuthenticatedUserResolver;
import com.stockrecommendation.common.constant.ErrorCode;
import com.stockrecommendation.common.exception.BadRequestException;
import com.stockrecommendation.common.exception.ConflictException;
import com.stockrecommendation.common.exception.ResourceNotFoundException;
import com.stockrecommendation.common.exception.SRPException;
import com.stockrecommendation.stock.entity.Stock;
import com.stockrecommendation.stock.repository.StockRepository;
import com.stockrecommendation.user.entity.User;
import com.stockrecommendation.user.enumeration.UserStatus;
import com.stockrecommendation.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserActivityServiceImplTest {

    @Mock
    private UserActivityRepository userActivityRepository;

    @Mock
    private ActivityTypeRepository activityTypeRepository;

    @Mock
    private StockRepository stockRepository;

    @Mock
    private UserRepository userRepository;

    private UserActivityServiceImpl userActivityService;

    private UUID authenticatedUserId;
    private UUID stockId;
    private User activeUser;
    private Stock relianceStock;
    private ActivityType stockViewedType;
    private ActivityType stockSearchedType;

    @BeforeEach
    void setUp() {
        userActivityService = new UserActivityServiceImpl(
                userActivityRepository,
                activityTypeRepository,
                stockRepository,
                new AuthenticatedUserResolver(userRepository),
                new UserActivityMapper()
        );

        authenticatedUserId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        stockId = UUID.fromString("11111111-1111-1111-1111-111111111111");

        activeUser = User.builder()
                .id(authenticatedUserId)
                .username("investor1")
                .email("investor1@example.com")
                .passwordHash("hashed")
                .status(UserStatus.ACTIVE)
                .build();

        relianceStock = Stock.builder()
                .id(stockId)
                .symbol("RELIANCE")
                .companyName("Reliance Industries Limited")
                .active(true)
                .build();

        stockViewedType = ActivityType.builder()
                .id(1L)
                .code("STOCK_VIEWED")
                .description("User views stock details")
                .defaultWeight(new BigDecimal("1.0000"))
                .build();

        stockSearchedType = ActivityType.builder()
                .id(2L)
                .code("STOCK_SEARCHED")
                .description("User searches for a stock or query")
                .defaultWeight(new BigDecimal("2.0000"))
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void recordActivity_withValidStockViewed_associatesAuthenticatedUserAndSaves() {
        setAuthenticatedPrincipal(authenticatedUserId, "investor1");
        Instant occurredAt = Instant.parse("2026-12-02T10:30:00Z");
        UUID eventId = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

        UserActivityRequestDTO request = UserActivityRequestDTO.builder()
                .eventId(eventId)
                .stockId(stockId)
                .activityType("stock_viewed")
                .occurredAt(occurredAt)
                .metadata(Map.of("source", "STOCK_DETAILS_PAGE"))
                .build();

        when(userRepository.findById(authenticatedUserId)).thenReturn(Optional.of(activeUser));
        when(activityTypeRepository.findByCodeIgnoreCase("STOCK_VIEWED")).thenReturn(Optional.of(stockViewedType));
        when(stockRepository.findById(stockId)).thenReturn(Optional.of(relianceStock));
        when(userActivityRepository.findWithAssociationsByEventId(eventId)).thenReturn(Optional.empty());
        when(userActivityRepository.save(any(UserActivity.class))).thenAnswer(invocation -> {
            UserActivity toSave = invocation.getArgument(0);
            toSave.setId(UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc"));
            toSave.setCreatedAt(Instant.parse("2026-12-02T10:30:01Z"));
            return toSave;
        });

        UserActivityResponseDTO response = userActivityService.recordActivity(request);

        ArgumentCaptor<UserActivity> captor = ArgumentCaptor.forClass(UserActivity.class);
        verify(userActivityRepository).save(captor.capture());

        UserActivity savedEntity = captor.getValue();
        assertThat(savedEntity.getUser().getId()).isEqualTo(authenticatedUserId);
        assertThat(savedEntity.getStock().getId()).isEqualTo(stockId);
        assertThat(savedEntity.getActivityType().getCode()).isEqualTo("STOCK_VIEWED");
        assertThat(savedEntity.getEventId()).isEqualTo(eventId);
        assertThat(savedEntity.getOccurredAt()).isEqualTo(occurredAt);
        assertThat(savedEntity.getMetadata()).containsEntry("source", "STOCK_DETAILS_PAGE");

        assertThat(response.getUserId()).isEqualTo(authenticatedUserId);
        assertThat(response.getStockId()).isEqualTo(stockId);
        assertThat(response.getStockSymbol()).isEqualTo("RELIANCE");
        assertThat(response.getActivityType()).isEqualTo("STOCK_VIEWED");
        assertThat(response.getWeight()).isEqualByComparingTo("1.0000");
        assertThat(response.isIdempotentReplay()).isFalse();
    }

    @Test
    void recordActivity_withStockSearchedAndNullStockId_savesSearchMetadataWithoutStock() {
        setAuthenticatedPrincipal(authenticatedUserId, "investor1");

        UserActivityRequestDTO request = UserActivityRequestDTO.builder()
                .activityType("STOCK_SEARCHED")
                .metadata(Map.of("searchTerm", "TCS"))
                .build();

        when(userRepository.findById(authenticatedUserId)).thenReturn(Optional.of(activeUser));
        when(activityTypeRepository.findByCodeIgnoreCase("STOCK_SEARCHED")).thenReturn(Optional.of(stockSearchedType));
        when(userActivityRepository.save(any(UserActivity.class))).thenAnswer(invocation -> {
            UserActivity toSave = invocation.getArgument(0);
            toSave.setId(UUID.randomUUID());
            return toSave;
        });

        UserActivityResponseDTO response = userActivityService.recordActivity(request);

        ArgumentCaptor<UserActivity> captor = ArgumentCaptor.forClass(UserActivity.class);
        verify(userActivityRepository).save(captor.capture());
        verifyNoInteractions(stockRepository);

        UserActivity savedEntity = captor.getValue();
        assertThat(savedEntity.getStock()).isNull();
        assertThat(savedEntity.getEventId()).isNotNull();
        assertThat(savedEntity.getOccurredAt()).isNotNull();
        assertThat(savedEntity.getMetadata()).containsEntry("searchTerm", "TCS");

        assertThat(response.getUserId()).isEqualTo(authenticatedUserId);
        assertThat(response.getStockId()).isNull();
        assertThat(response.getStockSymbol()).isNull();
        assertThat(response.getActivityType()).isEqualTo("STOCK_SEARCHED");
    }

    @Test
    void recordActivity_withNonSearchActivityAndNullStockId_throwsBadRequest() {
        setAuthenticatedPrincipal(authenticatedUserId, "investor1");

        UserActivityRequestDTO request = UserActivityRequestDTO.builder()
                .activityType("STOCK_VIEWED")
                .build();

        when(userRepository.findById(authenticatedUserId)).thenReturn(Optional.of(activeUser));
        when(activityTypeRepository.findByCodeIgnoreCase("STOCK_VIEWED")).thenReturn(Optional.of(stockViewedType));

        assertThatThrownBy(() -> userActivityService.recordActivity(request))
                .isInstanceOf(BadRequestException.class)
                .satisfies(ex -> assertThat(((BadRequestException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_ARGUMENT));

        verifyNoInteractions(userActivityRepository);
    }

    @Test
    void recordActivity_withInvalidActivityType_throwsInvalidActivityType() {
        setAuthenticatedPrincipal(authenticatedUserId, "investor1");

        UserActivityRequestDTO request = UserActivityRequestDTO.builder()
                .stockId(stockId)
                .activityType("UNKNOWN_EVENT")
                .build();

        when(userRepository.findById(authenticatedUserId)).thenReturn(Optional.of(activeUser));
        when(activityTypeRepository.findByCodeIgnoreCase("UNKNOWN_EVENT")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userActivityService.recordActivity(request))
                .isInstanceOf(BadRequestException.class)
                .satisfies(ex -> assertThat(((BadRequestException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.INVALID_ACTIVITY_TYPE));

        verifyNoInteractions(stockRepository, userActivityRepository);
    }

    @Test
    void recordActivity_withUnknownStockId_throwsResourceNotFound() {
        setAuthenticatedPrincipal(authenticatedUserId, "investor1");

        UserActivityRequestDTO request = UserActivityRequestDTO.builder()
                .stockId(stockId)
                .activityType("STOCK_VIEWED")
                .build();

        when(userRepository.findById(authenticatedUserId)).thenReturn(Optional.of(activeUser));
        when(activityTypeRepository.findByCodeIgnoreCase("STOCK_VIEWED")).thenReturn(Optional.of(stockViewedType));
        when(stockRepository.findById(stockId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userActivityService.recordActivity(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .satisfies(ex -> assertThat(((ResourceNotFoundException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.STOCK_NOT_FOUND));

        verifyNoInteractions(userActivityRepository);
    }

    @Test
    void recordActivity_withDuplicateEventIdForSameUser_returnsExistingIdempotently() {
        setAuthenticatedPrincipal(authenticatedUserId, "investor1");
        UUID eventId = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");
        UUID existingActivityId = UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee");

        UserActivity existingActivity = UserActivity.builder()
                .id(existingActivityId)
                .user(activeUser)
                .stock(relianceStock)
                .activityType(stockViewedType)
                .eventId(eventId)
                .occurredAt(Instant.parse("2026-12-02T10:30:00Z"))
                .metadata(Map.of("source", "STOCK_DETAILS_PAGE"))
                .createdAt(Instant.parse("2026-12-02T10:30:01Z"))
                .build();

        UserActivityRequestDTO request = UserActivityRequestDTO.builder()
                .eventId(eventId)
                .stockId(stockId)
                .activityType("STOCK_VIEWED")
                .build();

        when(userRepository.findById(authenticatedUserId)).thenReturn(Optional.of(activeUser));
        when(activityTypeRepository.findByCodeIgnoreCase("STOCK_VIEWED")).thenReturn(Optional.of(stockViewedType));
        when(stockRepository.findById(stockId)).thenReturn(Optional.of(relianceStock));
        when(userActivityRepository.findWithAssociationsByEventId(eventId)).thenReturn(Optional.of(existingActivity));

        UserActivityResponseDTO response = userActivityService.recordActivity(request);

        assertThat(response.getId()).isEqualTo(existingActivityId);
        assertThat(response.getEventId()).isEqualTo(eventId);
        assertThat(response.getUserId()).isEqualTo(authenticatedUserId);
        assertThat(response.isIdempotentReplay()).isTrue();
        verify(userActivityRepository, never()).save(any(UserActivity.class));
    }

    @Test
    void recordActivity_withDuplicateEventIdForDifferentUser_throwsConflict() {
        setAuthenticatedPrincipal(authenticatedUserId, "investor1");
        UUID eventId = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");
        User otherUser = User.builder()
                .id(UUID.fromString("99999999-9999-9999-9999-999999999999"))
                .username("investor2")
                .status(UserStatus.ACTIVE)
                .build();

        UserActivity existingActivity = UserActivity.builder()
                .id(UUID.randomUUID())
                .user(otherUser)
                .stock(relianceStock)
                .activityType(stockViewedType)
                .eventId(eventId)
                .occurredAt(Instant.now())
                .build();

        UserActivityRequestDTO request = UserActivityRequestDTO.builder()
                .eventId(eventId)
                .stockId(stockId)
                .activityType("STOCK_VIEWED")
                .build();

        when(userRepository.findById(authenticatedUserId)).thenReturn(Optional.of(activeUser));
        when(activityTypeRepository.findByCodeIgnoreCase("STOCK_VIEWED")).thenReturn(Optional.of(stockViewedType));
        when(stockRepository.findById(stockId)).thenReturn(Optional.of(relianceStock));
        when(userActivityRepository.findWithAssociationsByEventId(eventId)).thenReturn(Optional.of(existingActivity));

        assertThatThrownBy(() -> userActivityService.recordActivity(request))
                .isInstanceOf(ConflictException.class)
                .satisfies(ex -> assertThat(((ConflictException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.EVENT_ID_CONFLICT));

        verify(userActivityRepository, never()).save(any(UserActivity.class));
    }

    @Test
    void recordActivity_whenUnauthenticated_throwsUnauthorized() {
        SecurityContextHolder.clearContext();

        UserActivityRequestDTO request = UserActivityRequestDTO.builder()
                .stockId(stockId)
                .activityType("STOCK_VIEWED")
                .build();

        assertThatThrownBy(() -> userActivityService.recordActivity(request))
                .isInstanceOf(SRPException.class)
                .satisfies(ex -> assertThat(((SRPException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.UNAUTHORIZED));

        verifyNoInteractions(userRepository, activityTypeRepository, stockRepository, userActivityRepository);
    }

    @Test
    void recordActivity_whenUserDisabled_throwsAccountDisabled() {
        setAuthenticatedPrincipal(authenticatedUserId, "investor1");
        activeUser.setStatus(UserStatus.LOCKED);

        UserActivityRequestDTO request = UserActivityRequestDTO.builder()
                .stockId(stockId)
                .activityType("STOCK_VIEWED")
                .build();

        when(userRepository.findById(authenticatedUserId)).thenReturn(Optional.of(activeUser));

        assertThatThrownBy(() -> userActivityService.recordActivity(request))
                .isInstanceOf(SRPException.class)
                .satisfies(ex -> assertThat(((SRPException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.ACCOUNT_DISABLED));

        verifyNoInteractions(activityTypeRepository, stockRepository, userActivityRepository);
    }

    private void setAuthenticatedPrincipal(UUID userId, String username) {
        AuthenticatedUser principal = new AuthenticatedUser(
                userId,
                username,
                username + "@example.com",
                "",
                UserStatus.ACTIVE,
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
