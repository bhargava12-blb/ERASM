package com.erasm.service;

import com.erasm.dto.request.LoginRequest;
import com.erasm.dto.request.RefreshTokenRequest;
import com.erasm.dto.request.RegisterRequest;
import com.erasm.dto.response.AuthResponse;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    /**
     * Exchanges a valid, non-expired refresh token for a new access token and
     * a new (rotated) refresh token.
     */
    AuthResponse refreshToken(RefreshTokenRequest request);
}
