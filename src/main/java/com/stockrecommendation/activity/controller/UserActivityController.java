package com.stockrecommendation.activity.controller;

import com.stockrecommendation.activity.dto.UserActivityRequestDTO;
import com.stockrecommendation.activity.dto.UserActivityResponseDTO;
import com.stockrecommendation.activity.service.UserActivityService;
import com.stockrecommendation.common.config.OpenApiConfig;
import com.stockrecommendation.common.constant.ApiConstants;
import com.stockrecommendation.common.constant.ResponseMessages;
import com.stockrecommendation.common.response.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for capturing authenticated user stock interactions.
 */
@RestController
@RequestMapping(ApiConstants.ACTIVITIES_BASE_PATH)
@RequiredArgsConstructor
@Tag(name = "User Activities", description = "Endpoints for tracking authenticated user interactions with stocks")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
public class UserActivityController {

    private final UserActivityService userActivityService;

    @Operation(
            summary = "Record a user activity",
            description = "Captures an authenticated user's interaction with a stock or search query. "
                    + "The user identity is derived strictly from the authenticated JWT security context."
    )
    @ApiResponse(responseCode = "201", description = "User activity recorded successfully")
    @ApiResponse(responseCode = "200", description = "User activity already recorded (idempotent replay)")
    @ApiResponse(responseCode = "400", description = "Invalid request payload, activity type, or missing required stockId")
    @ApiResponse(responseCode = "401", description = "Authentication is required or JWT token is invalid")
    @ApiResponse(responseCode = "404", description = "Referenced stock not found")
    @ApiResponse(responseCode = "409", description = "Event ID conflicts with another user's activity")
    @PostMapping
    public ResponseEntity<Response<UserActivityResponseDTO>> recordActivity(
            @Valid @RequestBody UserActivityRequestDTO request
    ) {
        UserActivityResponseDTO response = userActivityService.recordActivity(request);
        if (response.isIdempotentReplay()) {
            return ResponseEntity.ok(Response.success(HttpStatus.OK, ResponseMessages.ACTIVITY_ALREADY_RECORDED, response));
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Response.success(HttpStatus.CREATED, ResponseMessages.ACTIVITY_RECORDED, response));
    }
}
