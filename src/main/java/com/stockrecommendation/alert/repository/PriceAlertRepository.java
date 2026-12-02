package com.stockrecommendation.alert.repository;

import com.stockrecommendation.alert.entity.PriceAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface PriceAlertRepository extends JpaRepository<PriceAlert, UUID> {

    boolean existsByStockId(UUID stockId);
}
