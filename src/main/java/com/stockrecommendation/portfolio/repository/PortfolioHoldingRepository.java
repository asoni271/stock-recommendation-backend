package com.stockrecommendation.portfolio.repository;

import com.stockrecommendation.portfolio.entity.PortfolioHolding;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface PortfolioHoldingRepository extends JpaRepository<PortfolioHolding, UUID> {

    boolean existsByStockId(UUID stockId);
}
