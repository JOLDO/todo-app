package com.todo.auth.dto;

// refresh token은 body에 없음 (HttpOnly 쿠키로만 전달)
public record TokenResponse(String accessToken, String tokenType, long expiresIn) {

    public static TokenResponse bearer(String accessToken, long expiresInSeconds) {
        return new TokenResponse(accessToken, "Bearer", expiresInSeconds);
    }
}
