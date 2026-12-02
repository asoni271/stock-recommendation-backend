package com.stockrecommendation.activity.service;

import com.stockrecommendation.activity.dto.UserActivityRequestDTO;
import com.stockrecommendation.activity.dto.UserActivityResponseDTO;

/**
 * Service contract for validating and persisting authenticated user interactions with stocks.
 */
public interface UserActivityService {

    UserActivityResponseDTO recordActivity(UserActivityRequestDTO request);
}
