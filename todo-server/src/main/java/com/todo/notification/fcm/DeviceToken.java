package com.todo.notification.fcm;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * FCM 기기 토큰: 앱이 Firebase에서 받은 "이 기기 주소". 서버는 이 토큰으로 푸시를 보냄
 * - 한 사용자가 폰, 태블릿을 쓰면 토큰이 여러 개 (user_id로 전부 찾아서 각각 보냄)
 * - 토큰은 기기마다 하나라 unique. 같은 기기에서 다른 계정으로 로그인하면 user_id만 바꿈 (reassign)
 * - updatedAt: 앱이 마지막으로 등록한 시각. 오래 갱신 안 된 토큰은 앱이 지워졌을 가능성이 큼
 */
@Entity
@Table(name = "device_token", indexes = @Index(name = "idx_device_token_user_id", columnList = "user_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)  //entity(JPA)는 기본 생성자가 필요하고, JPA는 상속 받지 않아도 접근 가능. protected라 밖에서 new로 빈 객체를 못 만들고 create()로만 생성
public class DeviceToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    // 기기 식별자: Firebase Installation ID(FID, 보통 22자). 예전 FCM 등록 토큰(150자 안팎)도 받을 수 있게 넉넉하게
    @Column(nullable = false, unique = true, length = 512)
    private String token;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public static DeviceToken create(Long userId, String token, LocalDateTime now) {
        DeviceToken deviceToken = new DeviceToken();
        deviceToken.userId = userId;
        deviceToken.token = token;
        deviceToken.updatedAt = now;
        return deviceToken;
    }

    // 이미 등록된 기기가 다시 등록할 때: 주인(로그인한 계정)과 마지막 등록 시각만 갱신
    public void reassign(Long userId, LocalDateTime now) {
        this.userId = userId;
        this.updatedAt = now;
    }
}
