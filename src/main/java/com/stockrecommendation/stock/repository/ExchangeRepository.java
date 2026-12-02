package com.stockrecommendation.stock.repository;

import com.stockrecommendation.stock.entity.Exchange;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ExchangeRepository extends JpaRepository<Exchange, UUID> {

    boolean existsByCodeIgnoreCase(String code);

    Optional<Exchange> findByCodeIgnoreCase(String code);
}
