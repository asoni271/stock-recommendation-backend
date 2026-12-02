package com.stockrecommendation.auth.util;

import com.stockrecommendation.auth.security.AuthenticatedUser;
import com.stockrecommendation.auth.security.JwtProperties;
import com.stockrecommendation.user.enumeration.UserStatus;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Utility component responsible for generating, signing, parsing, and validating HS256 JWT tokens.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtUtil {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

    private final JwtProperties jwtProperties;
    private final ObjectMapper objectMapper;

    private byte[] signingKey;

    @PostConstruct
    void init() {
        String configuredSecret = jwtProperties.getSecret();
        if (configuredSecret == null || configuredSecret.isBlank()) {
            throw new IllegalStateException("JWT secret (app.security.jwt.secret) must be configured");
        }
        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(configuredSecret);
        } catch (IllegalArgumentException ex) {
            decoded = configuredSecret.getBytes(StandardCharsets.UTF_8);
        }
        if (decoded.length < 32) {
            throw new IllegalStateException("JWT secret must be at least 256 bits (32 bytes)");
        }
        this.signingKey = decoded;
    }

    public String generateAccessToken(AuthenticatedUser user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusMillis(jwtProperties.getAccessTokenExpirationMs());

        Map<String, Object> header = Map.of("alg", "HS256", "typ", "JWT");
        List<String> roles = user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sub", user.getUserId().toString());
        payload.put("username", user.getUsername());
        payload.put("roles", roles);
        payload.put("iat", now.getEpochSecond());
        payload.put("exp", expiresAt.getEpochSecond());

        String encodedHeader = URL_ENCODER.encodeToString(objectMapper.writeValueAsBytes(header));
        String encodedPayload = URL_ENCODER.encodeToString(objectMapper.writeValueAsBytes(payload));
        String signingInput = encodedHeader + "." + encodedPayload;
        String signature = URL_ENCODER.encodeToString(hmacSha256(signingInput));
        return signingInput + "." + signature;
    }

    public Optional<AuthenticatedUser> parseAndValidate(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return Optional.empty();
        }

        try {
            String signingInput = parts[0] + "." + parts[1];
            byte[] expectedSignature = hmacSha256(signingInput);
            byte[] actualSignature = URL_DECODER.decode(parts[2]);

            if (!MessageDigest.isEqual(expectedSignature, actualSignature)) {
                return Optional.empty();
            }

            Map<String, Object> header = objectMapper.readValue(URL_DECODER.decode(parts[0]), MAP_TYPE);
            if (!"HS256".equals(header.get("alg"))) {
                return Optional.empty();
            }

            Map<String, Object> payload = objectMapper.readValue(URL_DECODER.decode(parts[1]), MAP_TYPE);
            Object expClaim = payload.get("exp");
            if (!(expClaim instanceof Number expNumber)
                    || Instant.now().getEpochSecond() >= expNumber.longValue()) {
                return Optional.empty();
            }

            UUID userId = UUID.fromString(String.valueOf(payload.get("sub")));
            String username = String.valueOf(payload.get("username"));
            List<SimpleGrantedAuthority> authorities = extractAuthorities(payload.get("roles"));

            return Optional.of(new AuthenticatedUser(
                    userId,
                    username,
                    null,
                    "",
                    UserStatus.ACTIVE,
                    authorities
            ));
        } catch (Exception ex) {
            log.debug("Failed to validate JWT token: {}", ex.getMessage());
            return Optional.empty();
        }
    }

    public long getAccessTokenExpirationSeconds() {
        return jwtProperties.getAccessTokenExpirationMs() / 1000L;
    }

    public long getRefreshTokenExpirationMs() {
        return jwtProperties.getRefreshTokenExpirationMs();
    }

    private List<SimpleGrantedAuthority> extractAuthorities(Object rolesClaim) {
        if (!(rolesClaim instanceof List<?> rawRoles)) {
            return Collections.emptyList();
        }
        return rawRoles.stream()
                .map(String::valueOf)
                .map(SimpleGrantedAuthority::new)
                .toList();
    }

    private byte[] hmacSha256(String data) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(signingKey, HMAC_ALGORITHM));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Unable to compute HMAC-SHA256 signature", ex);
        }
    }
}
