package com.stockrecommendation.watchlist.service;

import com.stockrecommendation.watchlist.dto.AddWatchlistStockRequest;
import com.stockrecommendation.watchlist.dto.CreateWatchlistRequest;
import com.stockrecommendation.watchlist.dto.WatchlistDetailResponse;
import com.stockrecommendation.watchlist.dto.WatchlistItemResponse;
import com.stockrecommendation.watchlist.dto.WatchlistResponse;

import java.util.List;
import java.util.UUID;

/**
 * Service contract for managing authenticated user watchlists and their tracked stocks.
 */
public interface WatchlistService {

    WatchlistResponse createWatchlist(CreateWatchlistRequest request);

    List<WatchlistResponse> getUserWatchlists();

    WatchlistDetailResponse getWatchlistDetails(UUID watchlistId);

    WatchlistItemResponse addStockToWatchlist(UUID watchlistId, UUID stockId, AddWatchlistStockRequest request);

    void removeStockFromWatchlist(UUID watchlistId, UUID stockId);
}
