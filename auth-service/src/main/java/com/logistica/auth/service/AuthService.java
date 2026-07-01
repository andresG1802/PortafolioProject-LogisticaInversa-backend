package com.logistica.auth.service;

import com.logistica.auth.dto.AuthResponse;
import com.logistica.auth.dto.LoginRequest;
import com.logistica.auth.dto.RegisterRequest;
import com.logistica.auth.dto.ValidateTokenResponse;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    ValidateTokenResponse validateToken(String token);
}
