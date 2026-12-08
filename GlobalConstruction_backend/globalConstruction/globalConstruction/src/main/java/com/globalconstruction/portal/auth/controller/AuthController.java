package com.globalconstruction.portal.auth.controller;

import com.globalconstruction.portal.auth.dto.AuthSession;
import com.globalconstruction.portal.auth.dto.AuthUserResponse;
import com.globalconstruction.portal.auth.dto.LoginRequest;
import com.globalconstruction.portal.auth.dto.ProfilePictureRequest;
import com.globalconstruction.portal.auth.service.AuthService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String REFRESH_COOKIE = "gc_refresh";

    private final AuthService authService;
    private final boolean cookieSecure;

    public AuthController(
            AuthService authService,
            @Value("${app.auth.cookie-secure:false}")
            boolean cookieSecure) {
        this.authService = authService;
        this.cookieSecure = cookieSecure;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest request) {

        AuthSession session = authService.login(request);

        return ResponseEntity.ok()
                .header(
                    HttpHeaders.SET_COOKIE,
                    createRefreshCookie(session.refreshToken()).toString()
                )
                .body(session.response());
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(
            @CookieValue(
                name = REFRESH_COOKIE,
                required = false
            ) String refreshToken) {

        AuthSession session = authService.refresh(refreshToken);

        return ResponseEntity.ok()
                .header(
                    HttpHeaders.SET_COOKIE,
                    createRefreshCookie(session.refreshToken()).toString()
                )
                .body(session.response());
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(
            @CookieValue(
                name = REFRESH_COOKIE,
                required = false
            ) String refreshToken) {

        authService.logout(refreshToken);

        return ResponseEntity.noContent()
                .header(
                    HttpHeaders.SET_COOKIE,
                    clearRefreshCookie().toString()
                )
                .build();
    }

    @GetMapping("/me")
    public ResponseEntity<AuthUserResponse> me(
            Authentication authentication) {

        return ResponseEntity.ok(
                authService.getCurrentUser(authentication.getName()));
    }

    private ResponseCookie createRefreshCookie(String token) {

        return ResponseCookie.from(REFRESH_COOKIE, token)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite(cookieSecure ? "None" : "Lax")
                .path("/api/auth")
                .maxAge(Duration.ofDays(7))
                .build();
    }

    private ResponseCookie clearRefreshCookie() {

        return ResponseCookie.from(REFRESH_COOKIE, "")
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite(cookieSecure ? "None" : "Lax")
                .path("/api/auth")
                .maxAge(Duration.ZERO)
                .build();
    }
    @PostMapping("/profile-picture/signature")
    public ResponseEntity<Map<String, Object>> createProfilePictureSignature(
            Authentication authentication) {

        return ResponseEntity.ok(
                authService.createProfilePictureSignature(
                        authentication.getName()));
    }

    @PutMapping("/profile-picture")
    public ResponseEntity<AuthUserResponse> saveProfilePicture(
            Authentication authentication,
            @RequestBody ProfilePictureRequest request) {

        return ResponseEntity.ok(
                authService.saveProfilePicture(
                        authentication.getName(),
                        request.getProfilePicUrl()));
    }
}
