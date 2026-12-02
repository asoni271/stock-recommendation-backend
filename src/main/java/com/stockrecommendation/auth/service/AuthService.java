package com.stockrecommendation.auth.service;

import com.stockrecommendation.auth.dto.AuthResponse;
import com.stockrecommendation.auth.dto.LoginRequest;
import com.stockrecommendation.auth.dto.RefreshTokenRequest;

/**
 * Service contract for authentication and token lifecycle operations.
 */
public interface AuthService {

    AuthResponse login(LoginRequest request);

    AuthResponse refresh(RefreshTokenRequest request);

    void logout(RefreshTokenRequest request);
}
