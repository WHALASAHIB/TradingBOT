package com.tradingbot.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthTokenService {
    private static final Logger log = LoggerFactory.getLogger(AuthTokenService.class);
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${oauth.sim.client-id:demo-client}")
    private String clientId;

    @Value("${oauth.sim.client-secret:demo-secret}")
    private String clientSecret;

    @Value("${oauth.sim.access-token-ttl-seconds:60}")
    private long accessTtlSeconds;

    @Value("${oauth.sim.refresh-token-ttl-seconds:1800}")
    private long refreshTtlSeconds;

    private final Map<String, TokenRecord> refreshIndex = new ConcurrentHashMap<>();
    private final Map<String, AccessRecord> accessIndex = new ConcurrentHashMap<>();

    public Map<String, Object> passwordGrant(String grantType,
                                             String username,
                                             String password,
                                             String scope,
                                             String reqClientId,
                                             String reqClientSecret) {
        validateClient(reqClientId, reqClientSecret);
        if (!"password".equalsIgnoreCase(grantType)) {
            throw new IllegalArgumentException("unsupported_grant_type");
        }
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("invalid_request");
        }
        // Simulated user validation (presentation-only)
        if (!"demo".equalsIgnoreCase(username) || !"demo".equalsIgnoreCase(password)) {
            throw new IllegalArgumentException("invalid_grant");
        }
        return issueTokens(username, scope);
    }

    public Map<String, Object> refreshGrant(String grantType, String refreshToken, String reqClientId, String reqClientSecret) {
        validateClient(reqClientId, reqClientSecret);
        if (!"refresh_token".equalsIgnoreCase(grantType)) {
            throw new IllegalArgumentException("unsupported_grant_type");
        }
        TokenRecord record = refreshIndex.get(refreshToken);
        if (record == null || Instant.now().isAfter(record.refreshExpiresAt())) {
            throw new IllegalArgumentException("invalid_grant");
        }
        refreshIndex.remove(refreshToken);
        return issueTokens(record.subject(), record.scope());
    }

    public boolean isAccessTokenValid(String bearerToken) {
        if (bearerToken == null || bearerToken.isBlank()) {
            return false;
        }
        AccessRecord rec = accessIndex.get(bearerToken);
        if (rec == null) {
            return false;
        }
        return Instant.now().isBefore(rec.expiresAt());
    }

    private Map<String, Object> issueTokens(String subject, String scope) {
        String access = randomToken("at");
        String refresh = randomToken("rt");
        Instant now = Instant.now();
        Instant accessExp = now.plusSeconds(accessTtlSeconds);
        Instant refreshExp = now.plusSeconds(refreshTtlSeconds);
        refreshIndex.put(refresh, new TokenRecord(subject, scope, refreshExp));
        accessIndex.put(access, new AccessRecord(subject, accessExp));

        log.info("Issued simulated OAuth tokens for subject={} scope={}", subject, scope);

        return Map.of(
                "token_type", "Bearer",
                "access_token", access,
                "expires_in", accessTtlSeconds,
                "refresh_token", refresh,
                "refresh_expires_in", refreshTtlSeconds,
                "scope", scope == null ? "" : scope
        );
    }

    private void validateClient(String reqClientId, String reqClientSecret) {
        if (reqClientId == null || reqClientId.isBlank() || reqClientSecret == null || reqClientSecret.isBlank()) {
            throw new IllegalArgumentException("invalid_client");
        }
        if (!clientId.equals(reqClientId) || !clientSecret.equals(reqClientSecret)) {
            throw new IllegalArgumentException("invalid_client");
        }
    }

    private String randomToken(String prefix) {
        byte[] buf = new byte[24];
        secureRandom.nextBytes(buf);
        return prefix + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(buf);
    }

    private record TokenRecord(String subject, String scope, Instant refreshExpiresAt) {
    }

    private record AccessRecord(String subject, Instant expiresAt) {
    }
}
