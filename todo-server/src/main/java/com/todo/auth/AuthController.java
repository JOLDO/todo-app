package com.todo.auth;

import com.todo.auth.dto.LoginRequest;
import com.todo.auth.dto.SignupRequest;
import com.todo.auth.dto.TokenResponse;
import com.todo.auth.jwt.JwtAuthenticationFilter;
import com.todo.auth.token.RefreshTokenCookie;
import com.todo.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.WebUtils;

@Tag(name = "Auth", description = "회원가입 / 로그인 / 토큰 재발급 / 로그아웃")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final RefreshTokenCookie refreshTokenCookie;

    @Operation(summary = "회원가입")
    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED) //성공응답 상태 created (201) //이게 없으면 responseEntity로 반환해서 상태, 해더, 바디를 조립해서 사용
    public UserResponse signup(@Valid @RequestBody SignupRequest request) {
        return authService.signup(request);
    }

    @Operation(summary = "로그인", description = "access token은 body, refresh token은 HttpOnly 쿠키")
    // LoginRequest: 요청 body 내용 (JSON → 객체 변환 + @Valid 검증)
    // HttpServletRequest: 요청 전체 내용, 여기선 클라이언트 IP용
    //   (body도 stream으로 읽을 수는 있지만, 서블릿이 제공하는 객체라 검증 어노테이션이 없어서 @Valid를 못 씀)
    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        // 프록시(내 서버 앞에 붙이는 aws같은거)뒤에 배포하면 server.forward-headers-strategy=native(X-Forwarded-For를 원래 사용자 ip로 넣음) 설정 필요 (X-Forwarded-For(사용자가 마음대로 붙여줄수 있음)를 직접 믿으면 IP 위조 가능)
        return withRefreshCookie(authService.login(request, httpRequest.getRemoteAddr()));
    }

    @Operation(summary = "토큰 재발급", description = "refresh token 쿠키로 새 access token 발급 + refresh token 교체")
    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(HttpServletRequest request) {
        return withRefreshCookie(authService.refresh(readRefreshCookie(request)));
    }

    @Operation(summary = "로그아웃", description = "access token 블랙리스트 등록 + refresh token 삭제 + 쿠키 제거")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        authService.logout(JwtAuthenticationFilter.resolveToken(request), readRefreshCookie(request));
        return ResponseEntity.noContent()   //nocontent -> body없음
                .header(HttpHeaders.SET_COOKIE, refreshTokenCookie.clear().toString())
                .build();
    }

    private ResponseEntity<TokenResponse> withRefreshCookie(AuthService.LoginResult result) {
        //ResponseEntity<body 타입>
        if (result.refreshToken() == null) {
            // 유예 시간 내 동시 refresh: 쿠키는 먼저 끝난 요청이 이미 교체함
            return ResponseEntity.ok(result.token());
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshTokenCookie.create(result.refreshToken()).toString())
                .body(result.token());
    }

    // 쿠키 이름이 설정값이라 @CookieValue 대신 직접 읽음
    private String readRefreshCookie(HttpServletRequest request) {
        var cookie = WebUtils.getCookie(request, refreshTokenCookie.name());    // 요청에 실려 온 쿠키 중 refresh token 쿠키를 찾음
        return cookie != null ? cookie.getValue() : null;
    }
}
