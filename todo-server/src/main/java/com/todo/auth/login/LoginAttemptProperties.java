package com.todo.auth.login;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

// 로그인 실패 제한: window 동안 이메일별/IP별 실패 횟수가 max를 넘으면 window가 끝날 때까지 차단
@ConfigurationProperties(prefix = "auth.login-attempt")
public record LoginAttemptProperties(
        int maxFailuresPerEmail,
        int maxFailuresPerIp,
        Duration window
) {
}
