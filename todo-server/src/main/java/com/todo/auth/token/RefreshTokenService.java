package com.todo.auth.token;

import com.todo.auth.jwt.JwtProperties;
import com.todo.common.BusinessException;
import com.todo.common.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Slf4j
@Service
public class RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository refreshTokenRepository;
    private final Duration refreshTokenExpiration;
    private final Duration reuseGrace;

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository, JwtProperties properties) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshTokenExpiration = properties.refreshTokenExpiration();
        this.reuseGrace = properties.refreshReuseGrace();
    }

    /** 로그인: 새 family로 refresh token 발급. 반환값(원본)은 쿠키로만 내려가고 DB엔 해시만 저장 */
    @Transactional
    public String issueNewFamily(Long userId) {
        return issue(userId, UUID.randomUUID().toString());
    }

    /**
     * refresh token 교체(rotation): 기존 토큰은 revokedAt 기록, 같은 family로 새 토큰 발급.
     * noRollbackFor: 재사용 감지 시 "family 삭제"는 예외를 던져도 커밋되어야 함
     */
    @Transactional(noRollbackFor = BusinessException.class)
    public Rotation rotate(String rawToken) {   //access token이 만료되어 새로 받을때 사용
        if (rawToken == null || rawToken.isBlank()) {
            throw new BusinessException(ErrorCode.REFRESH_TOKEN_MISSING);
        }
        RefreshToken token = refreshTokenRepository.findByTokenHashForUpdate(hash(rawToken))
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));
        LocalDateTime now = LocalDateTime.now();

        if (token.isRevoked()) {    //토큰 폐기 되었는지
            if (token.isWithinReuseGrace(now, reuseGrace)) {    //폐기된지 10초가 안되었는지
                // 방금 다른 요청(다른 탭)이 교체함 → access token만 주고 refresh 쿠키는 건드리지 않음
                // (브라우저엔 먼저 끝난 요청이 심은 새 쿠키가 이미 있음)
                return new Rotation(token.getUserId(), null);
            }
            // 교체된 지 한참 지난 토큰이 또 왔다 = 누군가 옛 토큰을 가지고 있음 → 그 기기(family) 세션 종료
            log.warn("리프레시 토큰 재사용 감지: userId={}, familyId={}", token.getUserId(), token.getFamilyId());
            refreshTokenRepository.deleteAllByFamilyId(token.getFamilyId());    //db에서 삭제
            throw new BusinessException(ErrorCode.REFRESH_TOKEN_REUSED);
        }
        if (token.isExpired(now)) { //만료되었는지
            refreshTokenRepository.deleteAllByFamilyId(token.getFamilyId());
            throw new BusinessException(ErrorCode.REFRESH_TOKEN_EXPIRED);
        }

        token.revoke(now);  //지금 폐기 시키고
        return new Rotation(token.getUserId(), issue(token.getUserId(), token.getFamilyId()));  //리프레시 토큰 새로 발급
    }

    /** 로그아웃: 이 기기(family)의 토큰 전부 삭제 (없어도 에러 아님) */
    @Transactional
    public void deleteFamily(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        //ifPresent 토큰이 있다면
        refreshTokenRepository.findByTokenHash(hash(rawToken))
                .ifPresent(token -> refreshTokenRepository.deleteAllByFamilyId(token.getFamilyId()));
    }

    @Transactional
    public int deleteExpired() {
        return refreshTokenRepository.deleteExpired(LocalDateTime.now());
    }

    private String issue(Long userId, String familyId) {
        String rawToken = generate();
        LocalDateTime expiresAt = LocalDateTime.now().plus(refreshTokenExpiration);
        refreshTokenRepository.save(RefreshToken.create(userId, familyId, hash(rawToken), expiresAt));
        return rawToken;
    }

    // 256bit 랜덤 → URL/쿠키에 안전한 Base64URL
    private static String generate() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** newRefreshToken이 null이면 유예 시간 내 재요청 → 쿠키를 새로 내리지 않음 */
    public record Rotation(Long userId, String newRefreshToken) {
    }
}
