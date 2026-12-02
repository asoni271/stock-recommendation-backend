package com.stockrecommendation.watchlist.repository;

import com.stockrecommendation.watchlist.entity.WatchlistItem;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface WatchlistItemRepository extends JpaRepository<WatchlistItem, UUID> {

    boolean existsByStockId(UUID stockId);

    boolean existsByWatchlistIdAndStockId(UUID watchlistId, UUID stockId);

    Optional<WatchlistItem> findByWatchlistIdAndStockId(UUID watchlistId, UUID stockId);

    @EntityGraph(attributePaths = {"stock", "stock.exchange", "stock.sector", "stock.industry"})
    @Query("""
            SELECT wi FROM WatchlistItem wi
            WHERE wi.watchlist.id = :watchlistId
            ORDER BY wi.sortOrder ASC NULLS LAST, wi.addedAt DESC
            """)
    List<WatchlistItem> findByWatchlistIdOrdered(@Param("watchlistId") UUID watchlistId);

    @Query("""
            SELECT wi.watchlist.id, COUNT(wi)
            FROM WatchlistItem wi
            WHERE wi.watchlist.id IN :watchlistIds
            GROUP BY wi.watchlist.id
            """)
    List<Object[]> countItemsByWatchlistIds(@Param("watchlistIds") Collection<UUID> watchlistIds);
}
