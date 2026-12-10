package com.app.ticketly.auth.service;

import com.app.ticketly.auth.dto.LoginRequest;
import com.app.ticketly.auth.dto.RegisterRequest;
import com.app.ticketly.auth.dto.RegisterResponse;
import com.app.ticketly.auth.dto.TokenResponse;

public interface IServiceAuth {
    RegisterResponse register(RegisterRequest request);
    TokenResponse login(LoginRequest request);
}
