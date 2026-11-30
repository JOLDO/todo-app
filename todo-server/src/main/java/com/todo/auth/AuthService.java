package com.todo.auth;

import com.todo.auth.dto.LoginRequest;
import com.todo.auth.dto.SignupRequest;
import com.todo.auth.dto.TokenResponse;
import com.todo.auth.jwt.JwtProvider;
import com.todo.auth.jwt.TokenBlacklist;
import com.todo.auth.login.LoginAttemptLimiter;
import com.todo.auth.token.RefreshTokenService;
import com.todo.common.BusinessException;
import com.todo.common.ErrorCode;
import com.todo.common.LoginFailedException;
import com.todo.user.User;
import com.todo.user.UserRepository;
import com.todo.user.dto.UserResponse;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final RefreshTokenService refreshTokenService;
    private final TokenBlacklist tokenBlacklist;
    private final LoginAttemptLimiter loginAttemptLimiter;

    @Transactional
    public UserResponse signup(SignupRequest request) {
        String email = normalize(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
        User user = User.create(email, passwordEncoder.encode(request.password()), request.nickname().trim());
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public LoginResult login(LoginRequest request, String clientIp) {
        String email = normalize(request.email());
        loginAttemptLimiter.checkAllowed(email, clientIp);

        // 이메일 없음/비번 틀림을 같은 에러로 → 가입된 이메일인지 알려주지 않음
        User user = userRepository.findByEmail(email)
                .filter(u -> passwordEncoder.matches(request.password(), u.getPassword()))
                .orElse(null);
        if (user == null) {
            long remaining = loginAttemptLimiter.recordFailure(email, clientIp);
            if (remaining == 0) {
                loginAttemptLimiter.checkAllowed(email, clientIp);  // 이번 실패로 막혔으면 바로 429 + Retry-After (다음 시도까지 기다리지 않게)
            }
            throw new LoginFailedException(ErrorCode.INVALID_CREDENTIALS, remaining);   // 401 + 남은 시도 횟수
        }

        loginAttemptLimiter.reset(email);
        String accessToken = jwtProvider.createAccessToken(user.getId());
        String refreshToken = refreshTokenService.issueNewFamily(user.getId()); //??
        return new LoginResult(toTokenResponse(accessToken), refreshToken);
    }

    /** refreshToken이 null이면 유예 시간 내 재요청 → 컨트롤러가 쿠키를 새로 내리지 않음 */
    @Transactional(noRollbackFor = BusinessException.class)     //해당 예외일땐 롤백하지 않음
    public LoginResult refresh(String rawRefreshToken) {
        RefreshTokenService.Rotation rotation = refreshTokenService.rotate(rawRefreshToken);
        String accessToken = jwtProvider.createAccessToken(rotation.userId());
        return new LoginResult(toTokenResponse(accessToken), rotation.newRefreshToken());
    }

    /** access token은 블랙리스트에, refresh token은 DB에서 삭제. 둘 다 없거나 잘못돼도 로그아웃은 성공 처리 */
    @Transactional
    public void logout(String accessToken, String rawRefreshToken) {
        if (accessToken != null) {
            try {
                Claims claims = jwtProvider.parse(accessToken);
                tokenBlacklist.add(claims.getId(), claims.getExpiration());
            } catch (JwtException | IllegalArgumentException ignored) {
                // 만료/위조 토큰은 어차피 못 쓰므로 블랙리스트 불필요
            }
        }
        refreshTokenService.deleteFamily(rawRefreshToken);
    }

    private TokenResponse toTokenResponse(String accessToken) {
        return TokenResponse.bearer(accessToken, jwtProvider.accessTokenExpiresInSeconds());
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);   //빈칸제거 + 소문자로
    }

    /** body로 줄 access token + 쿠키로 줄 refresh token */
    public record LoginResult(TokenResponse token, String refreshToken) {
    }
}
