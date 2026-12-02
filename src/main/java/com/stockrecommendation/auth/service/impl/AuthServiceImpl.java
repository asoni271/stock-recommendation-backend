package com.stockrecommendation.auth.service.impl;

import com.stockrecommendation.auth.dto.AuthResponse;
import com.stockrecommendation.auth.dto.LoginRequest;
import com.stockrecommendation.auth.dto.RefreshTokenRequest;
import com.stockrecommendation.auth.security.AuthenticatedUser;
import com.stockrecommendation.auth.security.CustomUserDetailsService;
import com.stockrecommendation.auth.service.AuthService;
import com.stockrecommendation.auth.util.JwtUtil;
import com.stockrecommendation.common.constant.ErrorCode;
import com.stockrecommendation.common.exception.SRPException;
import com.stockrecommendation.user.entity.RefreshToken;
import com.stockrecommendation.user.entity.User;
import com.stockrecommendation.user.repository.RefreshTokenRepository;
import com.stockrecommendation.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

/**
 * Default implementation of {@link AuthService}.
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Base64.Encoder TOKEN_ENCODER = Base64.getUrlEncoder().withoutPadding();

    private final AuthenticationManager authenticationManager;
    private final CustomUserDetailsService userDetailsService;
    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsernameOrEmail().trim(),
                        request.getPassword()
                )
        );

        AuthenticatedUser principal = (AuthenticatedUser) authentication.getPrincipal();
        User user = userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new SRPException(ErrorCode.UNAUTHORIZED, "Authenticated user not found"));

        return issueTokens(principal, user);
    }

    @Override
    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        String tokenHash = sha256Hex(request.getRefreshToken().trim());
        RefreshToken existingToken = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new SRPException(ErrorCode.INVALID_TOKEN, "Invalid refresh token"));

        if (existingToken.getRevokedAt() != null || !existingToken.getExpiresAt().isAfter(Instant.now())) {
            throw new SRPException(ErrorCode.INVALID_TOKEN, "Refresh token is expired or has been revoked");
        }

        User user = existingToken.getUser();
        AuthenticatedUser authenticatedUser = (AuthenticatedUser) userDetailsService.loadUserByUsername(user.getUsername());
        if (!authenticatedUser.isEnabled() || !authenticatedUser.isAccountNonLocked()) {
            throw new SRPException(ErrorCode.ACCOUNT_DISABLED, "User account is disabled or locked");
        }

        existingToken.setRevokedAt(Instant.now());
        refreshTokenRepository.save(existingToken);

        return issueTokens(authenticatedUser, user);
    }

    @Override
    @Transactional
    public void logout(RefreshTokenRequest request) {
        String tokenHash = sha256Hex(request.getRefreshToken().trim());
        refreshTokenRepository.findByTokenHash(tokenHash)
                .filter(token -> token.getRevokedAt() == null)
                .ifPresent(token -> {
                    token.setRevokedAt(Instant.now());
                    refreshTokenRepository.save(token);
                });
    }

    private AuthResponse issueTokens(AuthenticatedUser principal, User user) {
        String accessToken = jwtUtil.generateAccessToken(principal);
        String rawRefreshToken = generateOpaqueToken();

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(sha256Hex(rawRefreshToken))
                .expiresAt(Instant.now().plusMillis(jwtUtil.getRefreshTokenExpirationMs()))
                .build();
        refreshTokenRepository.save(refreshToken);

        List<String> roles = principal.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(rawRefreshToken)
                .tokenType("Bearer")
                .expiresInSeconds(jwtUtil.getAccessTokenExpirationSeconds())
                .username(principal.getUsername())
                .roles(roles)
                .build();
    }

    private String generateOpaqueToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return TOKEN_ENCODER.encodeToString(bytes);
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }
}
