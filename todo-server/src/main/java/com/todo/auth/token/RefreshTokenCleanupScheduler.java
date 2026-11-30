package com.todo.auth.token;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// 만료된 refresh token(교체되어 revoked된 것 포함) 정리. 매일 새벽 4시
@Slf4j
@Component
@RequiredArgsConstructor
public class RefreshTokenCleanupScheduler {

    private final RefreshTokenService refreshTokenService;

    //cron = "초 분 시 일 월 요일"
    @Scheduled(cron = "0 0 4 * * *", zone = "Asia/Seoul")
    public void cleanup() {
        int deleted = refreshTokenService.deleteExpired();
        log.info("만료된 리프레시 토큰 {}건 삭제", deleted);
    }
}
