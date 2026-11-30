package com.todo.auth;

import com.todo.auth.jwt.TokenBlacklist;
import com.todo.auth.login.LoginAttemptLimiter;
import com.todo.auth.token.RefreshTokenRepository;
import com.todo.user.event.PasswordChangedEvent;
import com.todo.user.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 비밀번호 변경 / 탈퇴 시 모든 기기 로그아웃
 * - refresh token(DB): 변경/탈퇴 트랜잭션 안에서 삭제 → 롤백되면 같이 되돌아감
 * - access token(Redis): 커밋 후 무효화 → 변경이 실패했는데 로그아웃만 되는 일 없음
 */
@Component
@RequiredArgsConstructor
public class AccountSessionListener {

    private final RefreshTokenRepository refreshTokenRepository;
    private final TokenBlacklist tokenBlacklist;
    private final LoginAttemptLimiter loginAttemptLimiter;

    @EventListener
    public void deleteRefreshTokens(PasswordChangedEvent event) {
        refreshTokenRepository.deleteAllByUserId(event.userId());
    }

    @TransactionalEventListener
    public void revokeAccessTokens(PasswordChangedEvent event) {
        tokenBlacklist.revokeAllForUser(event.userId());
    }


    //eventPublisher.publishEvent(new UserWithdrawnEvent(userId, user.getEmail())); 이렇게 사용하면
    //@EventListener와 @TransactionalEventListener를 찾아 UserWithdrawnEvent인 함수들을 찾아서 실행됨
    @EventListener  //발행한 쪽의 트랜잭션 안에서 즉시 실행됨, 발행한 쪽이 롤백되면 같이 롤백
    public void deleteRefreshTokens(UserWithdrawnEvent event) {
        refreshTokenRepository.deleteAllByUserId(event.userId());
    }

    @TransactionalEventListener //발행한 쪽의 트랜잭션이 커밋이 끝난 후 실행, 발행한 쪽이 롤백되면 실행을 안함
    public void revokeAccessTokens(UserWithdrawnEvent event) {
        tokenBlacklist.revokeAllForUser(event.userId());
        loginAttemptLimiter.reset(event.email());   // 같은 이메일로 재가입했을 때 이전 실패 횟수가 남지 않게
    }
}
