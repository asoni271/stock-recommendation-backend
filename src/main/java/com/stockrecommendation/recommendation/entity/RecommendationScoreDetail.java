package com.stockrecommendation.recommendation.entity;

import com.stockrecommendation.recommendation.enumeration.ScoreType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "recommendation_score_details")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecommendationScoreDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recommendation_result_id", nullable = false)
    private RecommendationResult recommendationResult;

    @Enumerated(EnumType.STRING)
    @Column(name = "score_type", nullable = false, length = 50)
    private ScoreType scoreType;

    @Column(name = "score", nullable = false, precision = 12, scale = 6)
    private BigDecimal score;

    @Column(name = "weight", nullable = false, precision = 12, scale = 6)
    private BigDecimal weight;

    @Column(name = "contribution", nullable = false, precision = 12, scale = 6)
    private BigDecimal contribution;

    @Column(name = "explanation", columnDefinition = "TEXT")
    private String explanation;
}
