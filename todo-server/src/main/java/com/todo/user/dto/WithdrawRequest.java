package com.todo.user.dto;

import jakarta.validation.constraints.NotBlank;

// 탈퇴는 되돌릴 수 없으므로 로그인 상태여도 비밀번호를 한 번 더 확인 (토큰이 탈취된 경우 대비)
public record WithdrawRequest(
        @NotBlank(message = "비밀번호를 입력하세요.")
        String password
) {
}
