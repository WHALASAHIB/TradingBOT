package com.tradingbot.controller;

import com.tradingbot.service.AuthTokenService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/oauth")
public class OAuthController {
    private final AuthTokenService authTokenService;

    public OAuthController(AuthTokenService authTokenService) {
        this.authTokenService = authTokenService;
    }

    @PostMapping("/token")
    public ResponseEntity<?> token(@RequestBody Map<String, Object> body) {
        try {
            String grantType = String.valueOf(body.getOrDefault("grant_type", ""));
            String clientId = String.valueOf(body.getOrDefault("client_id", ""));
            String clientSecret = String.valueOf(body.getOrDefault("client_secret", ""));

            if ("password".equalsIgnoreCase(grantType)) {
                String username = String.valueOf(body.getOrDefault("username", ""));
                String password = String.valueOf(body.getOrDefault("password", ""));
                String scope = body.get("scope") == null ? "" : String.valueOf(body.get("scope"));
                return ResponseEntity.ok(authTokenService.passwordGrant(grantType, username, password, scope, clientId, clientSecret));
            }

            if ("refresh_token".equalsIgnoreCase(grantType)) {
                String refreshToken = String.valueOf(body.getOrDefault("refresh_token", ""));
                return ResponseEntity.ok(authTokenService.refreshGrant(grantType, refreshToken, clientId, clientSecret));
            }

            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "unsupported_grant_type"));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", ex.getMessage()));
        }
    }
}
