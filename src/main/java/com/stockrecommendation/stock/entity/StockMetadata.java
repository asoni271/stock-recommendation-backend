package com.stockrecommendation.stock.entity;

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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "stock_metadata")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockMetadata {

    @Id
    @Column(name = "stock_id", nullable = false, updatable = false)
    private UUID stockId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId // To map the primary key of an entity to the primary key of its associated entity, allowing both entities to share the same primary key value.
    @JoinColumn(name = "stock_id", nullable = false)
    private Stock stock;

    @Column(name = "website")
    private String website;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Column(name = "listing_date")
    private LocalDate listingDate;

    @JdbcTypeCode(SqlTypes.JSON)    // Treat this java field as JSON data at DB level
    @Column(name = "metadata", columnDefinition = "jsonb")
    @Builder.Default
    private Map<String, Object> metadata = new HashMap<>();
}
