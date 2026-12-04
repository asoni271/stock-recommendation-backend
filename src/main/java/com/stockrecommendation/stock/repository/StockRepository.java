package com.stockrecommendation.stock.repository;

import com.stockrecommendation.stock.entity.Stock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StockRepository extends JpaRepository<Stock, UUID> {

    @Override
    @EntityGraph(attributePaths = {"exchange", "sector", "industry"})
    Page<Stock> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"exchange", "sector", "industry"})
    List<Stock> findByActiveTrueOrderBySymbolAsc();

    @EntityGraph(attributePaths = {"exchange", "sector", "industry"})
    Page<Stock> findByActive(Boolean active, Pageable pageable);

    @EntityGraph(attributePaths = {"exchange", "sector", "industry"})
    Optional<Stock> findWithAssociationsById(UUID id);

    @EntityGraph(attributePaths = {"exchange", "sector", "industry"})
    @Query("""
            SELECT s FROM Stock s
            WHERE LOWER(s.symbol) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!'
               OR LOWER(s.companyName) LIKE LOWER(CONCAT('%', :keyword, '%')) ESCAPE '!'
            """)
    Page<Stock> searchByKeyword(@Param("keyword") String keyword, Pageable pageable);

    @EntityGraph(attributePaths = {"exchange", "sector", "industry"})
    Page<Stock> findByExchangeCodeIgnoreCase(String exchangeCode, Pageable pageable);

    @EntityGraph(attributePaths = {"exchange", "sector", "industry"})
    Page<Stock> findBySectorId(UUID sectorId, Pageable pageable);

    boolean existsByExchangeIdAndSymbolIgnoreCase(UUID exchangeId, String symbol);

    boolean existsByExchangeIdAndSymbolIgnoreCaseAndIdNot(UUID exchangeId, String symbol, UUID id);
}
