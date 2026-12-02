package com.stockrecommendation.watchlist.service.impl;

import com.stockrecommendation.activity.dto.UserActivityRequestDTO;
import com.stockrecommendation.activity.service.UserActivityService;
import com.stockrecommendation.auth.security.AuthenticatedUserResolver;
import com.stockrecommendation.common.constant.ApiConstants;
import com.stockrecommendation.common.constant.ErrorCode;
import com.stockrecommendation.common.exception.ConflictException;
import com.stockrecommendation.common.exception.ResourceNotFoundException;
import com.stockrecommendation.stock.entity.Stock;
import com.stockrecommendation.stock.repository.StockRepository;
import com.stockrecommendation.user.entity.User;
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
import com.stockrecommendation.watchlist.service.WatchlistService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Default implementation of {@link WatchlistService}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WatchlistServiceImpl implements WatchlistService {

    private final WatchlistRepository watchlistRepository;
    private final WatchlistItemRepository watchlistItemRepository;
    private final StockRepository stockRepository;
    private final AuthenticatedUserResolver authenticatedUserResolver;
    private final UserActivityService userActivityService;
    private final WatchlistMapper watchlistMapper;

    @Override
    @Transactional
    public WatchlistResponse createWatchlist(CreateWatchlistRequest request) {
        User currentUser = authenticatedUserResolver.resolveActiveUser();
        String trimmedName = request.getName().trim();

        if (watchlistRepository.existsByUserIdAndNameIgnoreCase(currentUser.getId(), trimmedName)) {
            throw new ConflictException(
                    ErrorCode.WATCHLIST_ALREADY_EXISTS,
                    String.format("Watchlist '%s' already exists", trimmedName)
            );
        }

        boolean markAsDefault = Boolean.TRUE.equals(request.getIsDefault());
        if (markAsDefault) {
            clearExistingDefaults(currentUser.getId());
        }

        Watchlist watchlist = Watchlist.builder()
                .user(currentUser)
                .name(trimmedName)
                .description(trimToNull(request.getDescription()))
                .isDefault(markAsDefault)
                .build();

        Watchlist saved = watchlistRepository.save(watchlist);
        log.info("Created watchlist [{}] ('{}') for user [{}]", saved.getId(), saved.getName(), currentUser.getId());
        return watchlistMapper.toWatchlistResponse(saved, 0L);
    }

    @Override
    public List<WatchlistResponse> getUserWatchlists() {
        User currentUser = authenticatedUserResolver.resolveActiveUser();
        List<Watchlist> watchlists = watchlistRepository.findByUserIdOrderByIsDefaultDescCreatedAtAsc(currentUser.getId());
        if (watchlists.isEmpty()) {
            return Collections.emptyList();
        }

        List<UUID> watchlistIds = watchlists.stream().map(Watchlist::getId).toList();
        Map<UUID, Long> countsByWatchlistId = new HashMap<>();
        for (Object[] row : watchlistItemRepository.countItemsByWatchlistIds(watchlistIds)) {
            countsByWatchlistId.put((UUID) row[0], (Long) row[1]);
        }

        return watchlists.stream()
                .map(watchlist -> watchlistMapper.toWatchlistResponse(
                        watchlist,
                        countsByWatchlistId.getOrDefault(watchlist.getId(), 0L)
                ))
                .toList();
    }

    @Override
    public WatchlistDetailResponse getWatchlistDetails(UUID watchlistId) {
        User currentUser = authenticatedUserResolver.resolveActiveUser();
        Watchlist watchlist = findOwnedWatchlistOrThrow(watchlistId, currentUser.getId());
        List<WatchlistItem> items = watchlistItemRepository.findByWatchlistIdOrdered(watchlist.getId());
        return watchlistMapper.toWatchlistDetailResponse(watchlist, items);
    }

    @Override
    @Transactional
    public WatchlistItemResponse addStockToWatchlist(
            UUID watchlistId,
            UUID stockId,
            AddWatchlistStockRequest request
    ) {
        User currentUser = authenticatedUserResolver.resolveActiveUser();
        Watchlist watchlist = findOwnedWatchlistOrThrow(watchlistId, currentUser.getId());
        Stock stock = stockRepository.findWithAssociationsById(stockId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.STOCK_NOT_FOUND,
                        "Stock",
                        "id",
                        stockId
                ));

        if (watchlistItemRepository.existsByWatchlistIdAndStockId(watchlist.getId(), stock.getId())) {
            throw new ConflictException(
                    ErrorCode.WATCHLIST_ITEM_ALREADY_EXISTS,
                    String.format("Stock '%s' is already in watchlist '%s'", stock.getSymbol(), watchlist.getName())
            );
        }

        WatchlistItem item = WatchlistItem.builder()
                .watchlist(watchlist)
                .stock(stock)
                .notes(request != null ? trimToNull(request.getNotes()) : null)
                .sortOrder(request != null ? request.getSortOrder() : null)
                .build();

        WatchlistItem savedItem = watchlistItemRepository.save(item);
        recordWatchlistActivity(watchlist, stock, ApiConstants.ACTIVITY_TYPE_WATCHLIST_ADDED);

        log.info(
                "Added stock [{}] ({}) to watchlist [{}] for user [{}]",
                stock.getId(),
                stock.getSymbol(),
                watchlist.getId(),
                currentUser.getId()
        );
        return watchlistMapper.toWatchlistItemResponse(savedItem);
    }

    @Override
    @Transactional
    public void removeStockFromWatchlist(UUID watchlistId, UUID stockId) {
        User currentUser = authenticatedUserResolver.resolveActiveUser();
        Watchlist watchlist = findOwnedWatchlistOrThrow(watchlistId, currentUser.getId());
        WatchlistItem item = watchlistItemRepository.findByWatchlistIdAndStockId(watchlist.getId(), stockId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.WATCHLIST_ITEM_NOT_FOUND,
                        "WatchlistItem",
                        "stockId",
                        stockId
                ));

        Stock stock = item.getStock();
        watchlistItemRepository.delete(item);
        recordWatchlistActivity(watchlist, stock, ApiConstants.ACTIVITY_TYPE_WATCHLIST_REMOVED);

        log.info(
                "Removed stock [{}] from watchlist [{}] for user [{}]",
                stockId,
                watchlist.getId(),
                currentUser.getId()
        );
    }

    private Watchlist findOwnedWatchlistOrThrow(UUID watchlistId, UUID userId) {
        return watchlistRepository.findByIdAndUserId(watchlistId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.WATCHLIST_NOT_FOUND,
                        "Watchlist",
                        "id",
                        watchlistId
                ));
    }

    private void clearExistingDefaults(UUID userId) {
        List<Watchlist> existingDefaults = watchlistRepository.findByUserIdAndIsDefaultTrue(userId);
        if (!existingDefaults.isEmpty()) {
            existingDefaults.forEach(w -> w.setIsDefault(false));
            watchlistRepository.saveAll(existingDefaults);
        }
    }

    private void recordWatchlistActivity(Watchlist watchlist, Stock stock, String activityType) {
        userActivityService.recordActivity(UserActivityRequestDTO.builder()
                .stockId(stock.getId())
                .activityType(activityType)
                .metadata(Map.of(
                        "watchlistId", watchlist.getId().toString(),
                        "watchlistName", watchlist.getName(),
                        "source", "WATCHLIST_MANAGEMENT"
                ))
                .build());
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
