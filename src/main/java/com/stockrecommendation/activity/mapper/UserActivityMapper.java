package com.stockrecommendation.activity.mapper;

import com.stockrecommendation.activity.dto.UserActivityResponseDTO;
import com.stockrecommendation.activity.entity.ActivityType;
import com.stockrecommendation.activity.entity.UserActivity;
import com.stockrecommendation.stock.entity.Stock;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Map;

/**
 * Maps {@link UserActivity} domain entities into API response DTOs.
 */
@Component
public class UserActivityMapper {

    public UserActivityResponseDTO toResponseDTO(UserActivity activity) {
        return toResponseDTO(activity, false);
    }

    public UserActivityResponseDTO toResponseDTO(UserActivity activity, boolean idempotentReplay) {
        if (activity == null) {
            return null;
        }
        Stock stock = activity.getStock();
        ActivityType activityType = activity.getActivityType();
        Map<String, Object> metadata = activity.getMetadata();

        return UserActivityResponseDTO.builder()
                .id(activity.getId())
                .userId(activity.getUser() != null ? activity.getUser().getId() : null)
                .stockId(stock != null ? stock.getId() : null)
                .stockSymbol(stock != null ? stock.getSymbol() : null)
                .activityType(activityType != null ? activityType.getCode() : null)
                .weight(activityType != null ? activityType.getDefaultWeight() : null)
                .eventId(activity.getEventId())
                .occurredAt(activity.getOccurredAt())
                .metadata(metadata != null ? Collections.unmodifiableMap(metadata) : Collections.emptyMap())
                .createdAt(activity.getCreatedAt())
                .idempotentReplay(idempotentReplay)
                .build();
    }
}
