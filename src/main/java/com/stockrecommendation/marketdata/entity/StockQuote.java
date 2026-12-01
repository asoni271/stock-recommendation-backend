package com.stockrecommendation.marketdata.entity;

import com.stockrecommendation.stock.entity.Stock;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "stock_quotes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockQuote {

    @Id
    @Column(name = "stock_id", nullable = false, updatable = false)
    private UUID stockId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId // To map the primary key of an entity to the primary key of its associated entity, allowing both entities to share the same primary key value.
    @JoinColumn(name = "stock_id", nullable = false)
    private Stock stock;

    @Column(name = "last_price", precision = 19, scale = 4)
    private BigDecimal lastPrice;

    @Column(name = "open_price", precision = 19, scale = 4)
    private BigDecimal openPrice;

    @Column(name = "high_price", precision = 19, scale = 4)
    private BigDecimal highPrice;

    @Column(name = "low_price", precision = 19, scale = 4)
    private BigDecimal lowPrice;

    @Column(name = "previous_close", precision = 19, scale = 4)
    private BigDecimal previousClose;

    @Column(name = "volume")
    private Long volume;

    @Column(name = "last_updated_at", nullable = false)
    private Instant lastUpdatedAt;
}
