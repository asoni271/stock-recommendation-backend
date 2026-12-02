package com.stockrecommendation.watchlist.mapper;

import com.stockrecommendation.stock.entity.Stock;
import com.stockrecommendation.watchlist.dto.WatchlistDetailResponse;
import com.stockrecommendation.watchlist.dto.WatchlistItemResponse;
import com.stockrecommendation.watchlist.dto.WatchlistResponse;
import com.stockrecommendation.watchlist.entity.Watchlist;
import com.stockrecommendation.watchlist.entity.WatchlistItem;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * Maps watchlist entities into API response DTOs.
 */
@Component
public class WatchlistMapper {

    public WatchlistResponse toWatchlistResponse(Watchlist watchlist, long itemCount) {
        if (watchlist == null) {
            return null;
        }
        return WatchlistResponse.builder()
                .id(watchlist.getId())
                .userId(watchlist.getUser() != null ? watchlist.getUser().getId() : null)
                .name(watchlist.getName())
                .description(watchlist.getDescription())
                .isDefault(watchlist.getIsDefault())
                .itemCount(itemCount)
                .createdAt(watchlist.getCreatedAt())
                .updatedAt(watchlist.getUpdatedAt())
                .build();
    }

    public WatchlistItemResponse toWatchlistItemResponse(WatchlistItem item) {
        if (item == null) {
            return null;
        }
        Stock stock = item.getStock();
        return WatchlistItemResponse.builder()
                .id(item.getId())
                .watchlistId(item.getWatchlist() != null ? item.getWatchlist().getId() : null)
                .stockId(stock != null ? stock.getId() : null)
                .symbol(stock != null ? stock.getSymbol() : null)
                .companyName(stock != null ? stock.getCompanyName() : null)
                .exchangeCode(stock != null && stock.getExchange() != null ? stock.getExchange().getCode() : null)
                .sectorName(stock != null && stock.getSector() != null ? stock.getSector().getName() : null)
                .notes(item.getNotes())
                .sortOrder(item.getSortOrder())
                .addedAt(item.getAddedAt())
                .build();
    }

    public WatchlistDetailResponse toWatchlistDetailResponse(Watchlist watchlist, List<WatchlistItem> items) {
        if (watchlist == null) {
            return null;
        }
        List<WatchlistItemResponse> mappedItems = items != null
                ? items.stream().map(this::toWatchlistItemResponse).toList()
                : Collections.emptyList();

        return WatchlistDetailResponse.builder()
                .id(watchlist.getId())
                .userId(watchlist.getUser() != null ? watchlist.getUser().getId() : null)
                .name(watchlist.getName())
                .description(watchlist.getDescription())
                .isDefault(watchlist.getIsDefault())
                .itemCount(mappedItems.size())
                .items(mappedItems)
                .createdAt(watchlist.getCreatedAt())
                .updatedAt(watchlist.getUpdatedAt())
                .build();
    }
}
