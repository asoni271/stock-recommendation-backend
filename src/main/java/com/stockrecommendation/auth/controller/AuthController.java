package com.stockrecommendation.auth.controller;

import com.stockrecommendation.auth.dto.AuthResponse;
import com.stockrecommendation.auth.dto.LoginRequest;
import com.stockrecommendation.auth.dto.RefreshTokenRequest;
import com.stockrecommendation.auth.service.AuthService;
import com.stockrecommendation.common.constant.ApiConstants;
import com.stockrecommendation.common.constant.ResponseMessages;
import com.stockrecommendation.common.response.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for user/admin authentication and token management.
 */
@RestController
@RequestMapping(ApiConstants.AUTH_BASE_PATH)
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Login, token refresh, and logout endpoints")
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "Authenticate user/admin and issue JWT tokens")
    @ApiResponse(responseCode = "200", description = "Authentication successful")
    @ApiResponse(responseCode = "400", description = "Validation failed")
    @ApiResponse(responseCode = "401", description = "Invalid credentials")
    @ApiResponse(responseCode = "403", description = "Account disabled or locked")
    @PostMapping("/login")
    public ResponseEntity<Response<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(Response.success(ResponseMessages.LOGIN_SUCCESS, response));
    }

    @Operation(summary = "Refresh access token using a valid refresh token")
    @ApiResponse(responseCode = "200", description = "Access token refreshed successfully")
    @ApiResponse(responseCode = "401", description = "Invalid or expired refresh token")
    @PostMapping("/refresh")
    public ResponseEntity<Response<AuthResponse>> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        AuthResponse response = authService.refresh(request);
        return ResponseEntity.ok(Response.success(ResponseMessages.TOKEN_REFRESHED, response));
    }

    @Operation(summary = "Logout and revoke a refresh token")
    @ApiResponse(responseCode = "200", description = "Logged out successfully")
    @PostMapping("/logout")
    public ResponseEntity<Response<Void>> logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request);
        return ResponseEntity.ok(Response.success(ResponseMessages.LOGOUT_SUCCESS, null));
    }
}
