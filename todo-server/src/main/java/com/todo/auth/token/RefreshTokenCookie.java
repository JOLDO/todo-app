package com.todo.auth.token;

import com.todo.auth.jwt.JwtProperties;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

// HttpOnly: JS(XSS)로 못 읽음 / Path=/api/auth: 인증 API에만 전송 / SameSite=Strict: 다른 사이트 요청엔 안 실림(CSRF 방어)
//리프레시토큰 쿠키 처리 클래스
@Component
public class RefreshTokenCookie {

    private final JwtProperties.RefreshCookie cookie;
    private final Duration maxAge;

    public RefreshTokenCookie(JwtProperties properties) {
        this.cookie = properties.refreshCookie();
        this.maxAge = properties.refreshTokenExpiration();
    }

    public String name() {
        return cookie.name();
    }

    public ResponseCookie create(String rawToken) {
        return build(rawToken, maxAge);
    }

    public ResponseCookie clear() {
        return build("", Duration.ZERO);
    }

    private ResponseCookie build(String value, Duration maxAge) {
        return ResponseCookie.from(cookie.name(), value)
                .httpOnly(true)
                .secure(cookie.secure())
                .sameSite(cookie.sameSite())
                .path(cookie.path())
                .maxAge(maxAge)
                .build();
    }
}
