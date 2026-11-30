package com.todo.user;

import com.todo.auth.token.RefreshTokenCookie;
import com.todo.user.dto.ChangePasswordRequest;
import com.todo.user.dto.UpdateProfileRequest;
import com.todo.user.dto.UserResponse;
import com.todo.user.dto.WithdrawRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "User", description = "회원")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final RefreshTokenCookie refreshTokenCookie;

    @Operation(summary = "내 정보")
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal Long userId) {
        return userService.me(userId);
    }

    @Operation(summary = "닉네임 수정")
    @PatchMapping("/me")
    public UserResponse updateProfile(@AuthenticationPrincipal Long userId,
                                      @Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(userId, request);
    }

    @Operation(summary = "비밀번호 변경", description = "성공하면 이 기기를 포함한 모든 기기에서 로그아웃 → 새 비밀번호로 다시 로그인")
    @PatchMapping("/me/password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal Long userId,
                                               @Valid @RequestBody ChangePasswordRequest request,
                                               HttpServletRequest httpRequest) {
        userService.changePassword(userId, request, httpRequest.getRemoteAddr());
        return noContentClearingCookie();
    }

    @Operation(summary = "회원 탈퇴", description = "비밀번호 재확인 후 모든 데이터 완전 삭제 (되돌릴 수 없음)")
    @DeleteMapping("/me")
    public ResponseEntity<Void> withdraw(@AuthenticationPrincipal Long userId,
                                         @Valid @RequestBody WithdrawRequest request,
                                         HttpServletRequest httpRequest) {
        //httpRequest 들어온 요청의 전체(헤더,바디,접속정보), getRemoteAddr()은 이 서버에 직접 연결한 쪽의 IP 주소
        userService.withdraw(userId, request, httpRequest.getRemoteAddr());
        return noContentClearingCookie();
    }

    // refresh 쿠키는 Path=/api/auth지만, 다른 경로의 응답에서도 같은 Path로 지우라고 보낼 수 있음
    private ResponseEntity<Void> noContentClearingCookie() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshTokenCookie.clear().toString())
                .build();
    }
}
