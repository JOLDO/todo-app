package com.todo.notification.fcm;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Device", description = "FCM 기기 토큰 (알람 푸시 받을 기기 등록)")
@RestController
@RequestMapping("/api/devices")
@RequiredArgsConstructor
public class DeviceTokenController {

    private final DeviceTokenService deviceTokenService;

    @Operation(summary = "기기 토큰 등록", description = "앱 시작/로그인 때, Firebase가 토큰을 새로 줬을 때(onNewToken) 호출. 같은 토큰을 다시 보내도 됨")
    @PostMapping
    public ResponseEntity<Void> register(@AuthenticationPrincipal Long userId,
                                         @Valid @RequestBody DeviceTokenRequest request) {
        deviceTokenService.register(userId, request.token());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "기기 토큰 삭제", description = "로그아웃 전에 호출 → 이 기기로 알람이 더 안 감. 내 계정에 없는 토큰이면 아무 일도 안 함")
    @DeleteMapping
    public ResponseEntity<Void> unregister(@AuthenticationPrincipal Long userId,
                                           @Valid @RequestBody DeviceTokenRequest request) {
        deviceTokenService.unregister(userId, request.token());
        return ResponseEntity.noContent().build();
    }
}
