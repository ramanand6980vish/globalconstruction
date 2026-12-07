package com.globalconstruction.portal.auth.dto;

public record AuthSession(
        LoginResponse response,
        String refreshToken
) {
}