package com.stockrecommendation.watchlist.service.impl;

import com.stockrecommendation.activity.dto.UserActivityRequestDTO;
import com.stockrecommendation.activity.service.UserActivityService;
import com.stockrecommendation.auth.security.AuthenticatedUser;
import com.stockrecommendation.auth.security.AuthenticatedUserResolver;
import com.stockrecommendation.common.constant.ApiConstants;
import com.stockrecommendation.common.constant.ErrorCode;
import com.stockrecommendation.common.exception.ConflictException;
import com.stockrecommendation.common.exception.ResourceNotFoundException;
import com.stockrecommendation.stock.entity.Exchange;
import com.stockrecommendation.stock.entity.Sector;
import com.stockrecommendation.stock.entity.Stock;
import com.stockrecommendation.stock.repository.StockRepository;
import com.stockrecommendation.user.entity.User;
import com.stockrecommendation.user.enumeration.UserStatus;
import com.stockrecommendation.user.repository.UserRepository;
import com.stockrecommendation.watchlist.dto.AddWatchlistStockRequest;
import com.stockrecommendation.watchlist.dto.CreateWatchlistRequest;
import com.stockrecommendation.watchlist.dto.WatchlistDetailResponse;
import com.stockrecommendation.watchlist.dto.WatchlistItemResponse;
import com.stockrecommendation.watchlist.dto.WatchlistResponse;
import com.stockrecommendation.watchlist.entity.Watchlist;
import com.stockrecommendation.watchlist.entity.WatchlistItem;
import com.stockrecommendation.watchlist.mapper.WatchlistMapper;
import com.stockrecommendation.watchlist.repository.WatchlistItemRepository;
import com.stockrecommendation.watchlist.repository.WatchlistRepository;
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

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WatchlistServiceImplTest {

    @Mock
    private WatchlistRepository watchlistRepository;

    @Mock
    private WatchlistItemRepository watchlistItemRepository;

    @Mock
    private StockRepository stockRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserActivityService userActivityService;

    private WatchlistServiceImpl watchlistService;

    private UUID userId;
    private UUID watchlistId;
    private UUID stockId;
    private User activeUser;
    private Watchlist sampleWatchlist;
    private Stock hdfcStock;

    @BeforeEach
    void setUp() {
        watchlistService = new WatchlistServiceImpl(
                watchlistRepository,
                watchlistItemRepository,
                stockRepository,
                new AuthenticatedUserResolver(userRepository),
                userActivityService,
                new WatchlistMapper()
        );

        userId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        watchlistId = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
        stockId = UUID.fromString("11111111-1111-1111-1111-111111111111");

        activeUser = User.builder()
                .id(userId)
                .username("investor1")
                .email("investor1@example.com")
                .passwordHash("hashed")
                .status(UserStatus.ACTIVE)
                .build();

        sampleWatchlist = Watchlist.builder()
                .id(watchlistId)
                .user(activeUser)
                .name("Banking Watchlist")
                .description("Top Indian private banks")
                .isDefault(true)
                .createdAt(Instant.parse("2026-12-01T10:00:00Z"))
                .updatedAt(Instant.parse("2026-12-01T10:00:00Z"))
                .build();

        hdfcStock = Stock.builder()
                .id(stockId)
                .symbol("HDFCBANK")
                .companyName("HDFC Bank Limited")
                .exchange(Exchange.builder().id(UUID.randomUUID()).code("NSE").name("NSE").build())
                .sector(Sector.builder().id(UUID.randomUUID()).name("Financial Services").build())
                .active(true)
                .build();

        AuthenticatedUser principal = new AuthenticatedUser(
                userId,
                "investor1",
                "investor1@example.com",
                "",
                UserStatus.ACTIVE,
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createWatchlist_withValidRequest_savesAndClearsPreviousDefaults() {
        Watchlist oldDefault = Watchlist.builder()
                .id(UUID.randomUUID())
                .user(activeUser)
                .name("Old Default")
                .isDefault(true)
                .build();

        CreateWatchlistRequest request = CreateWatchlistRequest.builder()
                .name("  Banking Watchlist  ")
                .description("  Top banks  ")
                .isDefault(true)
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(activeUser));
        when(watchlistRepository.existsByUserIdAndNameIgnoreCase(userId, "Banking Watchlist")).thenReturn(false);
        when(watchlistRepository.findByUserIdAndIsDefaultTrue(userId)).thenReturn(List.of(oldDefault));
        when(watchlistRepository.save(any(Watchlist.class))).thenAnswer(invocation -> {
            Watchlist toSave = invocation.getArgument(0);
            toSave.setId(watchlistId);
            return toSave;
        });

        WatchlistResponse response = watchlistService.createWatchlist(request);

        assertThat(oldDefault.getIsDefault()).isFalse();
        verify(watchlistRepository).saveAll(List.of(oldDefault));
        assertThat(response.getId()).isEqualTo(watchlistId);
        assertThat(response.getUserId()).isEqualTo(userId);
        assertThat(response.getName()).isEqualTo("Banking Watchlist");
        assertThat(response.getDescription()).isEqualTo("Top banks");
        assertThat(response.getIsDefault()).isTrue();
        assertThat(response.getItemCount()).isZero();
    }

    @Test
    void createWatchlist_withDuplicateName_throwsConflict() {
        CreateWatchlistRequest request = CreateWatchlistRequest.builder()
                .name("Banking Watchlist")
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(activeUser));
        when(watchlistRepository.existsByUserIdAndNameIgnoreCase(userId, "Banking Watchlist")).thenReturn(true);

        assertThatThrownBy(() -> watchlistService.createWatchlist(request))
                .isInstanceOf(ConflictException.class)
                .satisfies(ex -> assertThat(((ConflictException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.WATCHLIST_ALREADY_EXISTS));
    }

    @Test
    void getUserWatchlists_returnsOwnedWatchlistsWithCounts() {
        UUID secondWatchlistId = UUID.randomUUID();
        Watchlist secondWatchlist = Watchlist.builder()
                .id(secondWatchlistId)
                .user(activeUser)
                .name("IT Stocks")
                .isDefault(false)
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(activeUser));
        when(watchlistRepository.findByUserIdOrderByIsDefaultDescCreatedAtAsc(userId))
                .thenReturn(List.of(sampleWatchlist, secondWatchlist));
        when(watchlistItemRepository.countItemsByWatchlistIds(List.of(watchlistId, secondWatchlistId)))
                .thenReturn(Collections.singletonList(new Object[]{watchlistId, 3L}));

        List<WatchlistResponse> responses = watchlistService.getUserWatchlists();

        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).getName()).isEqualTo("Banking Watchlist");
        assertThat(responses.get(0).getItemCount()).isEqualTo(3L);
        assertThat(responses.get(1).getName()).isEqualTo("IT Stocks");
        assertThat(responses.get(1).getItemCount()).isZero();
    }

    @Test
    void getUserWatchlists_whenNoneExist_returnsEmptyList() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(activeUser));
        when(watchlistRepository.findByUserIdOrderByIsDefaultDescCreatedAtAsc(userId)).thenReturn(List.of());

        List<WatchlistResponse> responses = watchlistService.getUserWatchlists();

        assertThat(responses).isEmpty();
        verifyNoInteractions(watchlistItemRepository);
    }

    @Test
    void getWatchlistDetails_whenOwned_returnsOrderedItems() {
        WatchlistItem item = WatchlistItem.builder()
                .id(UUID.randomUUID())
                .watchlist(sampleWatchlist)
                .stock(hdfcStock)
                .notes("Core holding")
                .sortOrder(1)
                .addedAt(Instant.parse("2026-12-02T09:00:00Z"))
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(activeUser));
        when(watchlistRepository.findByIdAndUserId(watchlistId, userId)).thenReturn(Optional.of(sampleWatchlist));
        when(watchlistItemRepository.findByWatchlistIdOrdered(watchlistId)).thenReturn(List.of(item));

        WatchlistDetailResponse details = watchlistService.getWatchlistDetails(watchlistId);

        assertThat(details.getId()).isEqualTo(watchlistId);
        assertThat(details.getItemCount()).isEqualTo(1);
        assertThat(details.getItems()).hasSize(1);
        assertThat(details.getItems().getFirst().getSymbol()).isEqualTo("HDFCBANK");
        assertThat(details.getItems().getFirst().getExchangeCode()).isEqualTo("NSE");
        assertThat(details.getItems().getFirst().getSectorName()).isEqualTo("Financial Services");
        assertThat(details.getItems().getFirst().getNotes()).isEqualTo("Core holding");
    }

    @Test
    void getWatchlistDetails_whenMissingOrNotOwned_throwsWatchlistNotFound() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(activeUser));
        when(watchlistRepository.findByIdAndUserId(watchlistId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> watchlistService.getWatchlistDetails(watchlistId))
                .isInstanceOf(ResourceNotFoundException.class)
                .satisfies(ex -> assertThat(((ResourceNotFoundException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.WATCHLIST_NOT_FOUND));
    }

    @Test
    void addStockToWatchlist_savesItemAndRecordsWatchlistAddedActivity() {
        UUID itemId = UUID.randomUUID();
        AddWatchlistStockRequest request = AddWatchlistStockRequest.builder()
                .notes("  Accumulate on dips  ")
                .sortOrder(1)
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(activeUser));
        when(watchlistRepository.findByIdAndUserId(watchlistId, userId)).thenReturn(Optional.of(sampleWatchlist));
        when(stockRepository.findWithAssociationsById(stockId)).thenReturn(Optional.of(hdfcStock));
        when(watchlistItemRepository.existsByWatchlistIdAndStockId(watchlistId, stockId)).thenReturn(false);
        when(watchlistItemRepository.save(any(WatchlistItem.class))).thenAnswer(invocation -> {
            WatchlistItem toSave = invocation.getArgument(0);
            toSave.setId(itemId);
            toSave.setAddedAt(Instant.parse("2026-12-02T10:00:00Z"));
            return toSave;
        });

        WatchlistItemResponse response = watchlistService.addStockToWatchlist(watchlistId, stockId, request);

        assertThat(response.getId()).isEqualTo(itemId);
        assertThat(response.getStockId()).isEqualTo(stockId);
        assertThat(response.getSymbol()).isEqualTo("HDFCBANK");
        assertThat(response.getNotes()).isEqualTo("Accumulate on dips");

        ArgumentCaptor<UserActivityRequestDTO> activityCaptor = ArgumentCaptor.forClass(UserActivityRequestDTO.class);
        verify(userActivityService).recordActivity(activityCaptor.capture());
        assertThat(activityCaptor.getValue().getStockId()).isEqualTo(stockId);
        assertThat(activityCaptor.getValue().getActivityType()).isEqualTo(ApiConstants.ACTIVITY_TYPE_WATCHLIST_ADDED);
        assertThat(activityCaptor.getValue().getMetadata()).containsEntry("watchlistId", watchlistId.toString());
    }

    @Test
    void addStockToWatchlist_whenStockMissing_throwsStockNotFound() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(activeUser));
        when(watchlistRepository.findByIdAndUserId(watchlistId, userId)).thenReturn(Optional.of(sampleWatchlist));
        when(stockRepository.findWithAssociationsById(stockId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> watchlistService.addStockToWatchlist(watchlistId, stockId, null))
                .isInstanceOf(ResourceNotFoundException.class)
                .satisfies(ex -> assertThat(((ResourceNotFoundException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.STOCK_NOT_FOUND));

        verifyNoInteractions(userActivityService);
    }

    @Test
    void addStockToWatchlist_whenAlreadyPresent_throwsConflict() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(activeUser));
        when(watchlistRepository.findByIdAndUserId(watchlistId, userId)).thenReturn(Optional.of(sampleWatchlist));
        when(stockRepository.findWithAssociationsById(stockId)).thenReturn(Optional.of(hdfcStock));
        when(watchlistItemRepository.existsByWatchlistIdAndStockId(watchlistId, stockId)).thenReturn(true);

        assertThatThrownBy(() -> watchlistService.addStockToWatchlist(watchlistId, stockId, null))
                .isInstanceOf(ConflictException.class)
                .satisfies(ex -> assertThat(((ConflictException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.WATCHLIST_ITEM_ALREADY_EXISTS));

        verifyNoInteractions(userActivityService);
    }

    @Test
    void removeStockFromWatchlist_deletesItemAndRecordsWatchlistRemovedActivity() {
        WatchlistItem item = WatchlistItem.builder()
                .id(UUID.randomUUID())
                .watchlist(sampleWatchlist)
                .stock(hdfcStock)
                .build();

        when(userRepository.findById(userId)).thenReturn(Optional.of(activeUser));
        when(watchlistRepository.findByIdAndUserId(watchlistId, userId)).thenReturn(Optional.of(sampleWatchlist));
        when(watchlistItemRepository.findByWatchlistIdAndStockId(watchlistId, stockId)).thenReturn(Optional.of(item));

        watchlistService.removeStockFromWatchlist(watchlistId, stockId);

        verify(watchlistItemRepository).delete(item);
        ArgumentCaptor<UserActivityRequestDTO> activityCaptor = ArgumentCaptor.forClass(UserActivityRequestDTO.class);
        verify(userActivityService).recordActivity(activityCaptor.capture());
        assertThat(activityCaptor.getValue().getStockId()).isEqualTo(stockId);
        assertThat(activityCaptor.getValue().getActivityType()).isEqualTo(ApiConstants.ACTIVITY_TYPE_WATCHLIST_REMOVED);
    }

    @Test
    void removeStockFromWatchlist_whenItemNotInWatchlist_throwsNotFound() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(activeUser));
        when(watchlistRepository.findByIdAndUserId(watchlistId, userId)).thenReturn(Optional.of(sampleWatchlist));
        when(watchlistItemRepository.findByWatchlistIdAndStockId(watchlistId, stockId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> watchlistService.removeStockFromWatchlist(watchlistId, stockId))
                .isInstanceOf(ResourceNotFoundException.class)
                .satisfies(ex -> assertThat(((ResourceNotFoundException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.WATCHLIST_ITEM_NOT_FOUND));

        verifyNoInteractions(userActivityService);
    }
}
