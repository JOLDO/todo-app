package com.todo.notification.fcm;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// 앱이 Firebase에서 받은 기기 식별자 = Firebase Installation ID(FID)
// (예전 FCM "등록 토큰"은 deprecated. 앱 쪽 FCM SDK에서 FID 방식을 켜서 받은 값을 보내면 됨)
public record DeviceTokenRequest(
        @NotBlank(message = "토큰을 입력하세요.")
        @Size(max = 512, message = "토큰이 너무 깁니다.")
        String token
) {
}
