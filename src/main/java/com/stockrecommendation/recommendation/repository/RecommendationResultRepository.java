package com.stockrecommendation.recommendation.repository;

import com.stockrecommendation.recommendation.entity.RecommendationResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface RecommendationResultRepository extends JpaRepository<RecommendationResult, UUID> {

    boolean existsByStockId(UUID stockId);
}
