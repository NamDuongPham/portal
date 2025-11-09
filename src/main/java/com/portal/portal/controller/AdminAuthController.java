package com.portal.portal.controller;

import com.portal.portal.constant.UserMessage;
import com.portal.portal.exception.BadRequestException;
import com.portal.portal.redis.RefreshTokenService;
import com.portal.portal.redis.TokenBlacklistService;
import com.portal.portal.security.jwt.JwtService;
import com.portal.portal.service.AdminAuthService;
import com.portal.portal.models.request.AdminLoginRequest;
import com.portal.portal.models.request.LogoutRequest;
import com.portal.portal.models.request.RefreshTokenRequest;
import com.portal.portal.models.response.AuthResponse;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth/admin")
@Tag(name = "Admin Authentication", description = "API for admin authentication and token management")
public class AdminAuthController {

    private final AdminAuthService adminAuthService;
    private final JwtService jwtService;
    private final TokenBlacklistService tokenBlacklistService;
    private final RefreshTokenService refreshTokenService;

    public AdminAuthController(AdminAuthService adminAuthService, JwtService jwtService,
            TokenBlacklistService tokenBlacklistService, RefreshTokenService refreshTokenService) {
        this.adminAuthService = adminAuthService;
        this.jwtService = jwtService;
        this.tokenBlacklistService = tokenBlacklistService;
        this.refreshTokenService = refreshTokenService;
    }

    @PostMapping("/login")
    @Operation(summary = "Admin login", description = "Authenticate admin and get JWT tokens")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Login successful"),
        @ApiResponse(responseCode = "400", description = "Invalid credentials")
    })
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody AdminLoginRequest request) {
        return ResponseEntity.ok(adminAuthService.login(request));
    }

    @PostMapping("/logout")
    @Operation(summary = "Admin logout", description = "Logout and revoke JWT tokens")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Logout successful"),
        @ApiResponse(responseCode = "400", description = "Invalid token")
    })
    @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "Bearer Authentication")
    public ResponseEntity<Void> logout(
            @RequestHeader(name = "Authorization") String authorization,
            @Valid @RequestBody LogoutRequest request) {

        // Revoke access token
        if (authorization != null && authorization.startsWith("Bearer ")) {
            String accessToken = authorization.substring(7);
            try {
                Claims accessClaims = jwtService.parseToken(accessToken);
                tokenBlacklistService.revoke(accessClaims.getId(), accessClaims.getExpiration());
            } catch (ExpiredJwtException e) {
            } catch (SignatureException e) {
                throw new BadRequestException("Invalid access token");
            } catch (Exception e) {
                throw new BadRequestException("Failed to revoke access token: " + e.getMessage());
            }
        }
        try {
            Claims refreshClaims = jwtService.parseRefreshToken(request.getRefreshToken());
            String refreshJti = refreshClaims.getId();
            tokenBlacklistService.revoke(refreshJti, refreshClaims.getExpiration());
            refreshTokenService.deleteRefreshToken(request.getRefreshToken());
            
        } catch (ExpiredJwtException e) {
            throw new BadRequestException(UserMessage.REFRESH_TOKEN_IS_INVALID);
        } catch (SignatureException e) {
            throw new BadRequestException(UserMessage.REFRESH_TOKEN_IS_INVALID);
        } catch (Exception e) {
            throw new BadRequestException("Failed to revoke refresh token: " + e.getMessage());
        }

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh token", description = "Get new access token using refresh token")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Token refreshed successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid refresh token")
    })
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken();

        Claims refreshClaims;
        try {
            refreshClaims = jwtService.parseRefreshToken(refreshToken);
        } catch (ExpiredJwtException e) {
            throw new BadRequestException(UserMessage.REFRESH_TOKEN_IS_INVALID);
        } catch (SignatureException e) {
            throw new BadRequestException(UserMessage.REFRESH_TOKEN_IS_INVALID);
        } catch (Exception e) {
            throw new BadRequestException("Invalid refresh token: " + e.getMessage());
        }

        String refreshJti = refreshClaims.getId();
        String username = refreshClaims.getSubject();

        if (!refreshTokenService.exists(refreshToken)) {
            throw new BadRequestException(UserMessage.USED_REFRESH_TOKEN_OR_NOT_EXIST);
        }

        if (tokenBlacklistService.isRevoked(refreshJti)) {
            throw new BadRequestException(UserMessage.REFRESH_TOKEN_IS_INVALID);
        }

        Map<String, Object> claims = new HashMap<>();
        String newAccessToken = jwtService.generateToken(username, claims);
        String newRefreshToken = jwtService.generateRefreshToken(username);
        Claims newRefreshClaims = jwtService.parseRefreshToken(newRefreshToken);
        refreshTokenService.deleteRefreshToken(refreshToken);
        tokenBlacklistService.revoke(refreshJti, refreshClaims.getExpiration());
        refreshTokenService.saveRefreshToken(newRefreshToken, username, newRefreshClaims.getExpiration());
        return ResponseEntity.ok(new AuthResponse(UserMessage.REFRESH_TOKEN_SUCCESS, newAccessToken, newRefreshToken));
    }
}
