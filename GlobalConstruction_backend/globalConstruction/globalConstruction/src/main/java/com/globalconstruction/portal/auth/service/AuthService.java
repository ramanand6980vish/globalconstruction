package com.globalconstruction.portal.auth.service;

import com.globalconstruction.portal.auth.dto.AuthSession;
import com.globalconstruction.portal.auth.dto.AuthUserResponse;
import com.globalconstruction.portal.auth.dto.LoginRequest;
import com.globalconstruction.portal.auth.dto.LoginResponse;
import com.globalconstruction.portal.auth.entity.RefreshToken;
import com.globalconstruction.portal.auth.repository.RefreshTokenRepository;
import com.globalconstruction.portal.common.security.JwtService;
import com.globalconstruction.portal.auth.entity.AuthUser;
import com.globalconstruction.portal.auth.repository.AuthUserRepository;

import jakarta.transaction.Transactional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final AuthUserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;

    private final long refreshExpirationDays;

    private final SecureRandom secureRandom = new SecureRandom();
    
    @Value("${cloudinary.cloud-name}")
    private String cloudinaryCloudName;

    @Value("${cloudinary.api-key}")
    private String cloudinaryApiKey;

    @Value("${cloudinary.api-secret}")
    private String cloudinaryApiSecret;

    public AuthService(
            AuthenticationManager authenticationManager,
            AuthUserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            JwtService jwtService,
            @Value("${app.auth.refresh-expiration-days:7}")
            long refreshExpirationDays) {

        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtService = jwtService;
        this.refreshExpirationDays = refreshExpirationDays;
    }

    @Transactional
    public AuthSession login(LoginRequest request) {

        Authentication authentication =
                authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                        request.getUsernameOrEmail(),
                        request.getPassword()
                    )
                );

        AuthUser user = userRepository.findByUsernameIgnoreCase(
                authentication.getName())
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Account not found"));
        
     

        String accessToken = jwtService.generateAccessToken(user);
        String rawRefreshToken = createRawRefreshToken();

        saveRefreshToken(user, rawRefreshToken);

        LoginResponse response = new LoginResponse(
                accessToken,
                jwtService.getExpirationMillis() / 1000,
                toResponse(user)
        );

        return new AuthSession(response, rawRefreshToken);
    }

    @Transactional
    public AuthSession refresh(String rawRefreshToken) {

        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Refresh token missing");
        }

        RefreshToken oldToken =
                refreshTokenRepository.findByTokenHashAndRevokedFalse(
                        sha256(rawRefreshToken))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid refresh token"));

        if (oldToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            oldToken.setRevoked(true);
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Refresh token expired");
        }

        AuthUser user = oldToken.getUser();

        if (!user.isEnabled() || !user.isAccountNonLocked()) {
            oldToken.setRevoked(true);
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Account is disabled or locked");
        }

        oldToken.setRevoked(true);

        String newRefreshToken = createRawRefreshToken();
        saveRefreshToken(user, newRefreshToken);

        String accessToken = jwtService.generateAccessToken(user);

        LoginResponse response = new LoginResponse(
                accessToken,
                jwtService.getExpirationMillis() / 1000,
                toResponse(user)
        );

        return new AuthSession(response, newRefreshToken);
    }
    
    @Transactional
    public void logout(String rawRefreshToken) {

        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }

        refreshTokenRepository
                .findByTokenHashAndRevokedFalse(sha256(rawRefreshToken))
                .ifPresent(token -> token.setRevoked(true));
    }

    @Transactional
    public String createRefreshTokenForLogin(AuthUser user) {

        String rawToken = createRawRefreshToken();

        saveRefreshToken(user, rawToken);

        return rawToken;
    }

    public AuthUserResponse getCurrentUser(String username) {

        AuthUser user = userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        return toResponse(user);
    }

    private void saveRefreshToken(AuthUser user, String rawToken) {

        RefreshToken token = new RefreshToken();

        token.setUser(user);
        token.setTokenHash(sha256(rawToken));
        token.setExpiresAt(
                LocalDateTime.now().plusDays(refreshExpirationDays));
        token.setRevoked(false);

        refreshTokenRepository.save(token);
    }

    private String createRawRefreshToken() {

        byte[] bytes = new byte[64];
        secureRandom.nextBytes(bytes);

        return HexFormat.of().formatHex(bytes);
    }

    private String sha256(String value) {

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    value.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to hash refresh token", exception);
        }
    }

    private AuthUserResponse toResponse(AuthUser user) {

        AuthUserResponse response = new AuthUserResponse();

        response.setUserId(user.getUserId());
        response.setUsername(user.getUsername());
        response.setEmail(user.getEmail());
        response.setFullName(user.getFullName());
        response.setCompanyId(user.getCompanyId());
        response.setEmployeeId(user.getEmployeeId());
        
        response.setProfilePicUrl(user.getProfilePicUrl());

        Set<String> roles = user.getRoles().stream()
                .map(role -> role.getRoleName())
                .collect(Collectors.toSet());

        response.setRoles(roles);

        return response;
    }
    
    public Map<String, Object> createProfilePictureSignature(String username) {
        AuthUser user = userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        if (!user.isEnabled() || !user.isAccountNonLocked()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Account is disabled or locked");
        }

        long timestamp = System.currentTimeMillis() / 1000;

        Map<String, String> parameters = new TreeMap<>();
        parameters.put("folder", "globalconstruction/profiles");
        parameters.put("timestamp", String.valueOf(timestamp));

        String signature = createCloudinarySignature(parameters);

        return Map.of(
                "cloudName", cloudinaryCloudName,
                "apiKey", cloudinaryApiKey,
                "timestamp", timestamp,
                "folder", "globalconstruction/profiles",
                "signature", signature
        );
    }

    @Transactional
    public AuthUserResponse saveProfilePicture(String username, String imageUrl) {
        AuthUser user = userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        if (!user.isEnabled() || !user.isAccountNonLocked()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Account is disabled or locked");
        }

        if (imageUrl == null || imageUrl.isBlank() || imageUrl.length() > 500) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid profile picture URL");
        }

        try {
            URI uri = URI.create(imageUrl);
            String host = uri.getHost();

            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || host == null
                    || !host.matches("res\\.cloudinary\\.com")) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Profile picture must be a Cloudinary HTTPS URL");
            }
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid profile picture URL");
        }

        user.setProfilePicUrl(imageUrl);

        return toResponse(user);
    }

    private String createCloudinarySignature(Map<String, String> parameters) {
        StringBuilder toSign = new StringBuilder();

        parameters.forEach((key, value) -> {
            if (toSign.length() > 0) {
                toSign.append("&");
            }
            toSign.append(key).append("=").append(value);
        });

        toSign.append(cloudinaryApiSecret);

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] hash = digest.digest(
                    toSign.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));

            return java.util.HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "Unable to create Cloudinary signature", exception);
        }
    }
}