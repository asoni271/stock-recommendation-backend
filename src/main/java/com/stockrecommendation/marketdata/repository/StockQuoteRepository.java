package com.stockrecommendation.marketdata.repository;

import com.stockrecommendation.marketdata.entity.StockQuote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface StockQuoteRepository extends JpaRepository<StockQuote, UUID> {
}
