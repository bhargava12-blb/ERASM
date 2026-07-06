package com.erasm.dto.request;

import jakarta.validation.constraints.NotBlank;

/**
 * Payload for POST /auth/refresh-token. The client exchanges a previously
 * issued refresh token for a brand new access token (and a rotated refresh
 * token) without having to send the email/password again.
 */
public class RefreshTokenRequest {

    @NotBlank(message = "Refresh token is required")
    private String refreshToken;

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }
}
