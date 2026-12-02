package com.stockrecommendation.stock.repository;

import com.stockrecommendation.stock.entity.StockMetadata;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface StockMetadataRepository extends JpaRepository<StockMetadata, UUID> {
}
