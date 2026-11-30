package com.todo.common;

import lombok.Getter;

// 로그인 실패(401) 응답에 남은 시도 횟수를 같이 내려주기 위한 예외 (0이면 다음 시도부터 429)
@Getter
public class LoginFailedException extends BusinessException {

    private final long remainingAttempts;

    public LoginFailedException(ErrorCode errorCode, long remainingAttempts) {
        super(errorCode);
        this.remainingAttempts = remainingAttempts;
    }
}
