package com.stockrecommendation.watchlist.repository;

import com.stockrecommendation.watchlist.entity.Watchlist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface WatchlistRepository extends JpaRepository<Watchlist, UUID> {

    List<Watchlist> findByUserIdOrderByIsDefaultDescCreatedAtAsc(UUID userId);

    Optional<Watchlist> findByIdAndUserId(UUID id, UUID userId);

    boolean existsByUserIdAndNameIgnoreCase(UUID userId, String name);

    List<Watchlist> findByUserIdAndIsDefaultTrue(UUID userId);
}
