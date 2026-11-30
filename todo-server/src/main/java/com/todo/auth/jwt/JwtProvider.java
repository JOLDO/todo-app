package com.todo.auth.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

// access token 발급/검증 담당. refresh token은 JWT가 아니라 랜덤 문자열(RefreshTokenService)
@Component
public class JwtProvider {

    private final SecretKey key;
    private final Duration accessTokenExpiration;

    public JwtProvider(JwtProperties properties) {
        // .env의 JWT_SECRET은 Base64, HS256은 256bit 이상 필요 (짧으면 여기서 예외로 앱 시작 실패)
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(properties.secret())); //생성자 만들때 한번만 키생성
        this.accessTokenExpiration = properties.accessTokenExpiration();
    }

    public String createAccessToken(Long userId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())   //토큰 pk  // jti: 로그아웃 시 블랙리스트 키로 사용
                .subject(String.valueOf(userId))    //user pk
                .issuedAt(Date.from(now))   //발급시각
                .expiration(Date.from(now.plus(accessTokenExpiration))) //발급시각 + 유효기간 = 만료시각
                .signWith(key)  //해당 비밀키로 서명
                .compact(); //토큰을 문자열로 만듦
    }

    // 서명이 틀리면 JwtException, 만료면 ExpiredJwtException (호출하는 쪽에서 구분)
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)    //해당 비밀키로 검증하겠다고 설정
                .build()
                .parseSignedClaims(token)   //토큰의 서명 검증 + 만료확인
                .getPayload();  //내용 반환
    }

    public long accessTokenExpiresInSeconds() {
        return accessTokenExpiration.toSeconds();
    }
}
