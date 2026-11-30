package com.todo.user.event;

// 비밀번호 변경 → 커밋 후 모든 기기 로그아웃 (access token 무효화)
public record PasswordChangedEvent(Long userId) {
}
