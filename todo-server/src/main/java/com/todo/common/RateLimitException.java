package com.todo.common;

import lombok.Getter;

// 429 응답에 Retry-After(초) 헤더를 붙이기 위한 예외 (로그인 제한, 나중에 채팅 한도에도 사용)
@Getter
public class RateLimitException extends BusinessException {

    private final long retryAfterSeconds;

    public RateLimitException(ErrorCode errorCode, long retryAfterSeconds) {
        super(errorCode);
        this.retryAfterSeconds = retryAfterSeconds;
    }
}
