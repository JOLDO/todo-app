package com.todo.user;

import com.todo.auth.login.LoginAttemptLimiter;
import com.todo.common.BusinessException;
import com.todo.common.ErrorCode;
import com.todo.user.dto.ChangePasswordRequest;
import com.todo.user.dto.UpdateProfileRequest;
import com.todo.user.dto.UserResponse;
import com.todo.user.dto.WithdrawRequest;
import com.todo.user.event.PasswordChangedEvent;
import com.todo.user.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptLimiter loginAttemptLimiter;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public UserResponse me(Long userId) {
        return UserResponse.from(find(userId));
    }

    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = find(userId);
        user.changeNickname(request.nickname().trim()); //JPA트랜젝션 안에서는 더터체크로 변화를 체크해서 변경 점 update됨?? 엔티티만 되는지
        /*
        엔티티(JPA가 관리중인)
          - 새로 만들기(insert): save() 필수
          - 읽어온 객체 값 바꾸기(update): @Transactional 안이면 자동, 밖이면 save()
          - 삭제(delete): delete() 직접 호출
        */
        return UserResponse.from(user);
    }

    /**
     * 비밀번호 변경 → 모든 기기 로그아웃 (이 기기 포함, 새 비밀번호로 다시 로그인)
     * 비밀번호를 바꾸는 이유가 "누가 내 계정을 쓰는 것 같아서"일 수 있으므로 다른 기기의 세션도 전부 끊음
     */
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request, String clientIp) {
        User user = find(userId);
        verifyPassword(user, request.currentPassword(), clientIp);
        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.SAME_PASSWORD);
        }
        user.changePassword(passwordEncoder.encode(request.newPassword()));
        eventPublisher.publishEvent(new PasswordChangedEvent(userId));   // refresh 삭제 + 커밋 후 access 무효화
        log.info("비밀번호 변경: userId={}", userId);
    }

    /**
     * 회원 탈퇴 (완전 삭제). 데이터가 여러 저장소에 흩어져 있어 각 모듈이 이벤트를 받아 자기 것을 지움:
     *  - 같은 트랜잭션: 할일, 벡터(임베딩), 알람, 대화/대화 기억, 확인 대기, 도구/사용량 로그, refresh token
     *  - 커밋 후: access token 무효화, Redis 카운터, 열린 SSE 연결 종료
     */
    @Transactional
    public void withdraw(Long userId, WithdrawRequest request, String clientIp) {
        User user = find(userId);
        verifyPassword(user, request.password(), clientIp);
        eventPublisher.publishEvent(new UserWithdrawnEvent(userId, user.getEmail()));
        userRepository.delete(user);
        log.info("회원 탈퇴: userId={}", userId);
    }

    // 로그인과 같은 실패 횟수 제한 적용: 탈취한 access token으로 비밀번호를 무차별 대입하는 것 방지
    private void verifyPassword(User user, String rawPassword, String clientIp) {
        loginAttemptLimiter.checkAllowed(user.getEmail(), clientIp);
        if (!passwordEncoder.matches(rawPassword, user.getPassword())) {
            loginAttemptLimiter.recordFailure(user.getEmail(), clientIp);
            throw new BusinessException(ErrorCode.INVALID_CURRENT_PASSWORD);
        }
    }

    private User find(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }
}
