package com.todo.auth.jwt;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

// application.properties의 jwt.* 값을 묶어서 받음 (숫자만 쓰면 Duration은 ms 단위, 10s 같은 표기도 가능)
@ConfigurationProperties(prefix = "jwt")
public record JwtProperties(
        String secret,
        Duration accessTokenExpiration,
        Duration refreshTokenExpiration,
        Duration refreshReuseGrace,
        RefreshCookie refreshCookie
) {
    public record RefreshCookie(String name, String path, boolean secure, String sameSite) {
    }
}
