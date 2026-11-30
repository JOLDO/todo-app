package com.todo.auth.token;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Duration;
import java.time.LocalDateTime;

// DB에는 원본이 아니라 SHA-256 해시만 저장 → DB가 털려도 토큰으로 못 씀.
// family: 로그인 1번 = 계열 1개(기기 1대). rotation으로 받은 토큰은 같은 family를 이어받음
// 교체된 토큰은 바로 지우지 않고 revokedAt을 남김 → 다시 들어오면 재사용 감지(유예 시간 이후라면 탈취로 판단)
@Entity
@Table(name = "refresh_token", indexes = {
        @Index(name = "idx_refresh_token_family_id", columnList = "family_id"),
        @Index(name = "idx_refresh_token_expires_at", columnList = "expires_at")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "family_id", nullable = false, length = 36)
    private String familyId;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    // null이면 사용 가능, 값이 있으면 그 시각에 새 토큰으로 교체됨
    @Column(name = "revoked_at")
    private LocalDateTime revokedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public static RefreshToken create(Long userId, String familyId, String tokenHash, LocalDateTime expiresAt) {
        RefreshToken token = new RefreshToken();
        token.userId = userId;
        token.familyId = familyId;
        token.tokenHash = tokenHash;
        token.expiresAt = expiresAt;
        return token;
    }

    public boolean isExpired(LocalDateTime now) {
        return expiresAt.isBefore(now);
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    // 교체 직후 grace 안에 들어온 옛 토큰 = 여러 탭 동시 refresh 같은 정상 경합
    public boolean isWithinReuseGrace(LocalDateTime now, Duration grace) {
        return isRevoked() && !now.isAfter(revokedAt.plus(grace));  //폐기된 토큰 && 폐기 시각 + 10초가 안 넘었으면
    }

    public void revoke(LocalDateTime now) {
        this.revokedAt = now;
    }
}
