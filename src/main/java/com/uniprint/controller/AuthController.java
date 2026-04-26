package com.uniprint.controller;

import com.uniprint.dto.LoginRequest;
import com.uniprint.dto.RegisterRequest;
import com.uniprint.dto.UserResponse;
import com.uniprint.entity.User;
import com.uniprint.exception.ApiException;
import com.uniprint.security.JwtTokenProvider;
import com.uniprint.service.AuthService;
import com.uniprint.util.ApiResponse;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Authentication controller handling user authentication endpoints
 * Maps to TypeScript auth.route.ts and auth.controller.ts
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final JwtTokenProvider jwtTokenProvider;

    @Value("${app.client.url}")
    private String clientUrl;

    @Value("${app.cookie.secret}")
    private String cookieSecret;

    /**
     * Register a new user
     * POST /api/auth/register
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletResponse response) {

        UserResponse userResponse = authService.register(request);

        // Send JWT as cookie
        sendJwtCookie(response, userResponse.getToken());

        return ResponseEntity.status(201)
                .body(ApiResponse.success(201, userResponse, "User registered successfully"));
    }

    /**
     * Login user
     * POST /api/auth/login
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<Map<String, String>>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse response) {

        String token = authService.login(request.getEmail(), request.getPassword());

        // Send JWT as cookie
        sendJwtCookie(response, token);

        return ResponseEntity.ok()
                .body(ApiResponse.success(200, Map.of("token", token)));
    }

    /**
     * Logout user
     * POST /api/auth/logout
     */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletResponse response) {
        // Clear JWT cookie
        Cookie cookie = new Cookie("jwt", "");
        cookie.setMaxAge(0);
        cookie.setPath("/");
        response.addCookie(cookie);

        return ResponseEntity.ok()
                .body(ApiResponse.success(200, "User logged out successfully"));
    }

    /**
     * Get current user
     * GET /api/auth/me
     */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> getCurrentUser(
            @AuthenticationPrincipal User user) {

        if (user == null) {
            throw ApiException.unauthorized("User not authenticated");
        }

        UserResponse userResponse = UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .avatar(user.getAvatar())
                .displayName(user.getDisplayName())
                .verified(user.getVerified())
                .plan(user.getPlan().name().toLowerCase())
                .build();

        return ResponseEntity.ok()
                .body(ApiResponse.success(200, userResponse));
    }

    /**
     * Google OAuth callback
     * GET /api/auth/google/callback
     */
    @GetMapping("/google/callback")
    public ResponseEntity<Void> googleCallback(
            @AuthenticationPrincipal User user,
            HttpServletResponse response) throws Exception {

        if (user == null) {
            return ResponseEntity.status(302)
                    .header("Location", clientUrl + "/login")
                    .build();
        }

        String token = jwtTokenProvider.generateToken(user.getId());
        sendJwtCookie(response, token);

        return ResponseEntity.status(302)
                .header("Location", clientUrl + "/")
                .build();
    }

    /**
     * Handle Google OAuth success
     */
    @GetMapping("/google/success")
    public ResponseEntity<Void> googleSuccess(
            @RequestParam String id,
            @RequestParam String email,
            @RequestParam String displayName,
            HttpServletResponse response) throws Exception {

        User user = authService.createOrUpdateGoogleUser(id, email, displayName);
        String token = jwtTokenProvider.generateToken(user.getId());
        sendJwtCookie(response, token);

        return ResponseEntity.status(302)
                .header("Location", clientUrl + "/")
                .build();
    }

    /**
     * Send JWT token as HTTP-only cookie
     */
    private void sendJwtCookie(HttpServletResponse response, String token) {
        Cookie cookie = new Cookie("jwt", "\"" + token + "\"");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(7 * 24 * 60 * 60); // 7 days in seconds
        cookie.setPath("/");
        cookie.setAttribute("SameSite", "Lax");
        response.addCookie(cookie);
    }
}
