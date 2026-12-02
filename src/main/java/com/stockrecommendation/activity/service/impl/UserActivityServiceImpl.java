package com.stockrecommendation.activity.service.impl;

import com.stockrecommendation.activity.dto.UserActivityRequestDTO;
import com.stockrecommendation.activity.dto.UserActivityResponseDTO;
import com.stockrecommendation.activity.entity.ActivityType;
import com.stockrecommendation.activity.entity.UserActivity;
import com.stockrecommendation.activity.mapper.UserActivityMapper;
import com.stockrecommendation.activity.repository.ActivityTypeRepository;
import com.stockrecommendation.activity.repository.UserActivityRepository;
import com.stockrecommendation.activity.service.UserActivityService;
import com.stockrecommendation.auth.security.AuthenticatedUserResolver;
import com.stockrecommendation.common.constant.ApiConstants;
import com.stockrecommendation.common.constant.ErrorCode;
import com.stockrecommendation.common.constant.ResponseMessages;
import com.stockrecommendation.common.exception.BadRequestException;
import com.stockrecommendation.common.exception.ConflictException;
import com.stockrecommendation.common.exception.ResourceNotFoundException;
import com.stockrecommendation.stock.entity.Stock;
import com.stockrecommendation.stock.repository.StockRepository;
import com.stockrecommendation.user.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Default implementation of {@link UserActivityService}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserActivityServiceImpl implements UserActivityService {

    private final UserActivityRepository userActivityRepository;
    private final ActivityTypeRepository activityTypeRepository;
    private final StockRepository stockRepository;
    private final AuthenticatedUserResolver authenticatedUserResolver;
    private final UserActivityMapper userActivityMapper;

    @Override
    @Transactional
    public UserActivityResponseDTO recordActivity(UserActivityRequestDTO request) {
        if (request == null) {
            throw new BadRequestException(ErrorCode.MALFORMED_REQUEST, ResponseMessages.MALFORMED_REQUEST);
        }

        User authenticatedUser = authenticatedUserResolver.resolveActiveUser();
        ActivityType activityType = resolveActivityType(request.getActivityType());
        Stock stock = resolveStock(request.getStockId(), activityType);

        UUID eventId = request.getEventId();
        if (eventId != null) {
            Optional<UserActivity> existingActivity = userActivityRepository.findWithAssociationsByEventId(eventId);
            if (existingActivity.isPresent()) {
                UserActivity existing = existingActivity.get();
                if (!existing.getUser().getId().equals(authenticatedUser.getId())) {
                    throw new ConflictException(
                            ErrorCode.EVENT_ID_CONFLICT,
                            "Event ID is already associated with another user"
                    );
                }
                log.debug("Idempotent replay detected for eventId [{}] and user [{}]", eventId, authenticatedUser.getId());
                return userActivityMapper.toResponseDTO(existing, true);
            }
        }

        UUID resolvedEventId = eventId != null ? eventId : UUID.randomUUID();
        Instant occurredAt = request.getOccurredAt() != null ? request.getOccurredAt() : Instant.now();
        Map<String, Object> metadata = request.getMetadata() != null
                ? new HashMap<>(request.getMetadata())
                : new HashMap<>();

        UserActivity activity = UserActivity.builder()
                .user(authenticatedUser)
                .stock(stock)
                .activityType(activityType)
                .eventId(resolvedEventId)
                .occurredAt(occurredAt)
                .metadata(metadata)
                .build();

        UserActivity savedActivity = userActivityRepository.save(activity);
        log.info(
                "Recorded activity [{}] type={} stockId={} for user [{}] (eventId={})",
                savedActivity.getId(),
                activityType.getCode(),
                stock != null ? stock.getId() : null,
                authenticatedUser.getId(),
                resolvedEventId
        );
        return userActivityMapper.toResponseDTO(savedActivity, false);
    }

    private ActivityType resolveActivityType(String activityTypeCode) {
        if (activityTypeCode == null || activityTypeCode.isBlank()) {
            throw new BadRequestException(ErrorCode.INVALID_ACTIVITY_TYPE, "Activity type must not be blank");
        }
        String normalizedCode = activityTypeCode.trim().toUpperCase(Locale.ROOT);
        return activityTypeRepository.findByCodeIgnoreCase(normalizedCode)
                .orElseThrow(() -> new BadRequestException(
                        ErrorCode.INVALID_ACTIVITY_TYPE,
                        String.format("Invalid activity type: '%s'", normalizedCode)
                ));
    }

    private Stock resolveStock(UUID stockId, ActivityType activityType) {
        if (stockId == null) {
            if (!ApiConstants.ACTIVITY_TYPE_STOCK_SEARCHED.equalsIgnoreCase(activityType.getCode())) {
                throw new BadRequestException(
                        ErrorCode.INVALID_ARGUMENT,
                        String.format("stockId is required for activity type '%s'", activityType.getCode())
                );
            }
            return null;
        }
        return stockRepository.findById(stockId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.STOCK_NOT_FOUND,
                        "Stock",
                        "id",
                        stockId
                ));
    }
}
