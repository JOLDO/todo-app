package com.todo.notification.fcm;

import com.todo.user.event.PasswordChangedEvent;
import com.todo.user.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 계정 이벤트가 오면 그 사용자의 기기 토큰(FID)을 전부 지움 → 그 기기들로 알람이 더 안 감
 * - 둘 다 @EventListener: 비밀번호 변경/탈퇴 트랜잭션 안에서 같이 실행 (실패하면 같이 롤백)
 * - 로그아웃(기기 하나)은 앱이 로그아웃 전에 DELETE /api/devices를 부름 (DeviceTokenController)
 */
@Component
@RequiredArgsConstructor
public class DeviceTokenAccountListener {

    private final DeviceTokenRepository deviceTokenRepository;

    // 비밀번호 변경 = 모든 기기 로그아웃이라 알람도 끊음. 다시 로그인하면 앱이 FID를 다시 등록함
    @EventListener
    public void onPasswordChanged(PasswordChangedEvent event) {
        deviceTokenRepository.deleteAllByUserId(event.userId());
    }

    @EventListener
    public void onWithdrawn(UserWithdrawnEvent event) {
        deviceTokenRepository.deleteAllByUserId(event.userId());
    }
}
