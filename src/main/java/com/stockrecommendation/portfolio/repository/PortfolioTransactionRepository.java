package com.stockrecommendation.portfolio.repository;

import com.stockrecommendation.portfolio.entity.PortfolioTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface PortfolioTransactionRepository extends JpaRepository<PortfolioTransaction, UUID> {

    boolean existsByStockId(UUID stockId);
}
