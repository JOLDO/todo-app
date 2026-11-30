package com.todo.notification.fcm;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class DeviceTokenService {

    private final DeviceTokenRepository repository;
    private final Clock clock;

    /**
     * 앱이 켜질 때 / 로그인할 때 / Firebase가 토큰을 새로 줬을 때 호출
     * - 처음 보는 토큰이면 새로 저장
     * - 이미 있는 토큰이면(같은 기기) 주인과 시각만 갱신 → 다른 계정으로 로그인한 기기면 알람도 새 계정 것만 감
     */
    @Transactional
    public void register(Long userId, String token) {
        LocalDateTime now = LocalDateTime.now(clock);
        repository.findByToken(token).ifPresentOrElse(
                existing -> existing.reassign(userId, now),   // 변경 감지로 update
                () -> repository.save(DeviceToken.create(userId, token, now)));
    }

    /**
     * 로그아웃할 때 앱이 호출 → 이 기기로는 더 이상 알람이 안 감
     * 내 계정에 등록된 토큰일 때만 지움 (남의 토큰을 알아내서 지우는 것 방지). 없으면 그냥 무시
     */
    @Transactional
    public void unregister(Long userId, String token) {
        repository.findByToken(token)
                .filter(deviceToken -> deviceToken.getUserId().equals(userId))
                .ifPresent(repository::delete);
    }
}
