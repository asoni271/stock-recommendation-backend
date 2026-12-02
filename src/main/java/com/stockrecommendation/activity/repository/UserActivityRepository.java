package com.stockrecommendation.activity.repository;

import com.stockrecommendation.activity.entity.UserActivity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserActivityRepository extends JpaRepository<UserActivity, UUID> {

    @EntityGraph(attributePaths = {"user", "stock", "activityType"})
    Optional<UserActivity> findWithAssociationsByEventId(UUID eventId);

    boolean existsByEventId(UUID eventId);

    @EntityGraph(attributePaths = {"stock", "activityType"})
    Page<UserActivity> findByUserIdOrderByOccurredAtDesc(UUID userId, Pageable pageable);
}
