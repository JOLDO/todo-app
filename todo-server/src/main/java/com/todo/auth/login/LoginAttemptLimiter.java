package com.todo.auth.login;

import com.todo.common.ErrorCode;
import com.todo.common.RateLimitException;
import com.todo.common.RedisCounter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * 무차별 대입 방어 (Redis 고정 윈도우 카운터)
 * - 이메일별: 한 계정에 비밀번호를 계속 넣어보는 공격
 * - IP별: 한 IP가 여러 계정을 돌아가며 시도하는 공격 (이메일 제한만으론 못 막음)
 * 서버가 여러 대여도 Redis에서 같이 세므로 제한이 공유됨
 */
@Component
@RequiredArgsConstructor
public class LoginAttemptLimiter {

    private static final String EMAIL_KEY = "auth:login-fail:email:";
    private static final String IP_KEY = "auth:login-fail:ip:";

    private final LoginAttemptProperties properties;
    private final RedisCounter redisCounter;

    /** 비밀번호 확인 전에 호출. 차단 중이면 429 (남은 시간은 Retry-After로) */
    public void checkAllowed(String email, String ip) { //이메일과, ip의 제한이 걸렸는지 확인
        checkKey(EMAIL_KEY + email, properties.maxFailuresPerEmail());  //5회
        checkKey(IP_KEY + ip, properties.maxFailuresPerIp());   //20회
    }

    /**
     * 비밀번호가 틀렸을 때 호출. 이메일/IP 실패 횟수를 Redis 한 번 호출로 같이 +1 (처음이면 window 뒤 만료)
     * 남은 시도 횟수를 돌려줌: 이메일/IP 중 하나라도 0이 되면 막히므로 둘 중 작은 값 (0이면 다음 시도부터 429)
     */
    public long recordFailure(String email, String ip) {
        LinkedHashMap<String, Duration> ttlByKey = new LinkedHashMap<>();
        ttlByKey.put(EMAIL_KEY + email, properties.window());   // 결과 0번째
        ttlByKey.put(IP_KEY + ip, properties.window());         // 결과 1번째
        List<Long> counts = redisCounter.incrementAll(ttlByKey);
        long emailRemaining = properties.maxFailuresPerEmail() - counts.get(0);
        long ipRemaining = properties.maxFailuresPerIp() - counts.get(1);
        return Math.max(0, Math.min(emailRemaining, ipRemaining));  // 이미 막힌 상태에서 또 세는 경우는 없지만 음수 방지
    }

    /** 로그인 성공 시 그 계정 카운트만 초기화 (IP 카운트는 유지 → 성공 한 번으로 IP 제한 우회 못 함) */
    public void reset(String email) {
        redisCounter.delete(EMAIL_KEY + email);
    }

    private void checkKey(String key, int maxFailures) {    //지금 제한에 걸려있는지 확인
        long value = redisCounter.get(key);
        if (value >= maxFailures) {
            Duration ttl = redisCounter.timeToLive(key);    //만료까지 남은 시간
            long retryAfter = ttl.isZero() ? properties.window().toSeconds() : ttl.toSeconds();
            throw new RateLimitException(ErrorCode.TOO_MANY_LOGIN_ATTEMPTS, retryAfter);
        }
    }
}
