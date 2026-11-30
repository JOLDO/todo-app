package com.todo.auth.jwt;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * access token 무효화 (Redis). JWT는 서명만으로 검증되므로 만료 전에 막으려면 서버에 기록이 필요
 *
 * 1) 토큰 하나 (로그아웃): jti를 저장, TTL = 그 토큰의 남은 유효시간
 * 2) 사용자의 모든 토큰 (비밀번호 변경 / 탈퇴): "이 시각 이전에 발급된 토큰은 무효"를 사용자당 하나 저장
 *    → 기기가 몇 대든 키 하나로 끝. TTL = access token 수명 (그 뒤엔 옛 토큰이 어차피 전부 만료)
 * 만료되면 Redis에서 자동 삭제되어 쌓이지 않음
 */
@Component
@RequiredArgsConstructor
public class TokenBlacklist {

    private static final String KEY_PREFIX = "auth:blacklist:";
    private static final String USER_KEY_PREFIX = "auth:revoked-before:";

    private final StringRedisTemplate redisTemplate;    //Redis에 값을 저장하고 꺼내는 도구
    private final JwtProperties properties;

    public void add(String jti, Date expiration) {
        Duration ttl = Duration.between(Instant.now(), expiration.toInstant()); //만료시간 - 지금 시간을 해서 남은 시간을 구함
        if (ttl.isNegative() || ttl.isZero()) { //남은 시간이 음수이거나 0이면 만료
            return;   // 이미 만료된 토큰은 막을 필요 없음
        }
        //키값 형태로 redis에 저장함 그리고 만료기간을 지정할수 있어서 자동 삭제 가능
        redisTemplate.opsForValue().set(KEY_PREFIX + jti, "1", ttl);    //키 auth:blacklist:토큰uuid, 값 1(그냥 넣어야 되서 아무거나 넣음), 남은시간(이 시간 후에 자동후에 삭제)
    }

    public boolean contains(String jti) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(KEY_PREFIX + jti));
    }   //키가 같은게 있는지 확인

    /**
     * 지금까지 발급된 이 사용자의 access token 전부 무효화.
     * JWT의 발급 시각(iat)은 초 단위라 "같은 초에 발급된 토큰"도 무효로 봄 (안전한 쪽으로)
     * → 변경 직후 같은 초 안에 다시 로그인하면 그 토큰도 거절될 수 있음 (1초 뒤 재시도하면 정상)
     */
    public void revokeAllForUser(Long userId) {
        long nowSeconds = Instant.now().getEpochSecond();   //현재 시간을 숫자로 만듦
        redisTemplate.opsForValue().set(USER_KEY_PREFIX + userId, String.valueOf(nowSeconds), properties.accessTokenExpiration());
    }

    public boolean isRevokedForUser(Long userId, Date issuedAt) {   //무효화되었는지 유무
        String revokedBefore = redisTemplate.opsForValue().get(USER_KEY_PREFIX + userId);   //값 읽어옴
        return revokedBefore != null && issuedAt != null    //무효화된 기록이 있는지, 인자로 발급날짜를받아왔고
                && issuedAt.toInstant().getEpochSecond() <= Long.parseLong(revokedBefore);  //토큰발급시각을 숫자로 만듦 <= 무효화 기록 만들때 값으로 넣은 현재시각을 숫자로 만듦, 무효화 됨
    }
}
