package com.portal.portal.service;

import com.portal.portal.constant.UserMessage;
import com.portal.portal.redis.RefreshTokenService;
import com.portal.portal.repository.AdminRepository;
import com.portal.portal.security.jwt.JwtService;
import com.portal.portal.models.request.AdminLoginRequest;
import com.portal.portal.models.response.AuthResponse;
import io.jsonwebtoken.Claims;
import java.util.HashMap;
import java.util.Map;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class AdminAuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AdminRepository adminRepository;
    private final RefreshTokenService refreshTokenService;

    public AdminAuthService(AuthenticationManager authenticationManager, JwtService jwtService, 
            AdminRepository adminRepository, RefreshTokenService refreshTokenService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.adminRepository = adminRepository;
        this.refreshTokenService = refreshTokenService;
    }

    public AuthResponse login(AdminLoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );
        Map<String, Object> claims = new HashMap<>();
        String accessToken = jwtService.generateToken(request.getUsername(), claims);
        String refreshToken = jwtService.generateRefreshToken(request.getUsername());
        Claims refreshClaims = jwtService.parseRefreshToken(refreshToken);
        refreshTokenService.saveRefreshToken(refreshToken, request.getUsername(), refreshClaims.getExpiration());
        
        return new AuthResponse(UserMessage.LOGIN_SUCCESS, accessToken, refreshToken);
    }
}



