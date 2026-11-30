package com.todo.common;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

// 프론트가 code로 분기할 수 있게 상태코드 + 고유 코드 + 메시지를 한곳에서 관리
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 공통
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "COMMON_001", "입력값이 올바르지 않습니다."),
    DUPLICATE_RESOURCE(HttpStatus.CONFLICT, "COMMON_002", "이미 존재하는 데이터입니다."),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "COMMON_003", "요청한 경로를 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "COMMON_004", "지원하지 않는 HTTP 메서드입니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "COMMON_999", "서버 오류가 발생했습니다."),

    // 인증 (access token)
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "AUTH_001", "로그인이 필요합니다."),
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "AUTH_002", "유효하지 않은 토큰입니다."),
    TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "AUTH_003", "토큰이 만료되었습니다."),   // 프론트는 이 코드면 /refresh 호출
    TOKEN_REVOKED(HttpStatus.UNAUTHORIZED, "AUTH_004", "로그아웃된 토큰입니다."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "AUTH_005", "이메일 또는 비밀번호가 올바르지 않습니다."),
    TOO_MANY_LOGIN_ATTEMPTS(HttpStatus.TOO_MANY_REQUESTS, "AUTH_006", "로그인 시도가 너무 많습니다. 잠시 후 다시 시도하세요."),

    // 인증 (refresh token)
    REFRESH_TOKEN_MISSING(HttpStatus.UNAUTHORIZED, "AUTH_101", "리프레시 토큰이 없습니다."),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "AUTH_102", "유효하지 않은 리프레시 토큰입니다."),
    REFRESH_TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "AUTH_103", "리프레시 토큰이 만료되었습니다."),
    REFRESH_TOKEN_REUSED(HttpStatus.UNAUTHORIZED, "AUTH_104", "토큰 재사용이 감지되어 이 기기의 로그인이 해제되었습니다."),

    // 회원
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "USER_001", "이미 가입된 이메일입니다."),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "USER_002", "회원을 찾을 수 없습니다."),
    // 401이 아니라 400: 프론트가 401을 "토큰 만료 → refresh"로 처리하므로 헷갈리지 않게
    INVALID_CURRENT_PASSWORD(HttpStatus.BAD_REQUEST, "USER_003", "비밀번호가 올바르지 않습니다."),
    SAME_PASSWORD(HttpStatus.BAD_REQUEST, "USER_004", "새 비밀번호가 현재 비밀번호와 같습니다."),

    // 할일
    TODO_NOT_FOUND(HttpStatus.NOT_FOUND, "TODO_001", "할일을 찾을 수 없습니다."),
    TODO_INVALID_TIME(HttpStatus.BAD_REQUEST, "TODO_002", "끝 시간은 시작 시간보다 뒤여야 합니다."),
    TODO_INVALID_PRIORITY(HttpStatus.BAD_REQUEST, "TODO_003", "중요도는 1~5입니다."),
    TODO_INVALID_REMIND(HttpStatus.BAD_REQUEST, "TODO_004", "알람 시간은 0분 이상입니다."),
    TODO_INVALID_RANGE(HttpStatus.BAD_REQUEST, "TODO_005", "조회 기간의 to는 from보다 뒤여야 합니다."),

    // 알람
    NOTIFICATION_NOT_FOUND(HttpStatus.NOT_FOUND, "NOTI_001", "알람을 찾을 수 없습니다."),

    // 챗봇
    CONVERSATION_NOT_FOUND(HttpStatus.NOT_FOUND, "CHAT_001", "대화를 찾을 수 없습니다."),
    AI_UNAVAILABLE(HttpStatus.BAD_GATEWAY, "CHAT_002", "AI 응답을 받지 못했습니다. 잠시 후 다시 시도하세요."),
    CHAT_DAILY_LIMIT(HttpStatus.TOO_MANY_REQUESTS, "CHAT_003", "오늘 사용할 수 있는 채팅 횟수를 모두 사용했습니다."),
    CHAT_TOOL_LIMIT(HttpStatus.UNPROCESSABLE_CONTENT, "CHAT_004", "요청을 처리하는 데 너무 많은 작업이 필요합니다. 나눠서 요청해 주세요."),

    // 확인 절차 (삭제 등)
    ACTION_NOT_FOUND(HttpStatus.NOT_FOUND, "ACTION_001", "확인 요청을 찾을 수 없습니다."),
    ACTION_EXPIRED(HttpStatus.GONE, "ACTION_002", "확인 요청이 만료되었습니다. 다시 요청해 주세요."),
    ACTION_ALREADY_EXECUTED(HttpStatus.CONFLICT, "ACTION_003", "이미 처리된 요청입니다."),
    ACTION_NEEDS_USER_CONFIRMATION(HttpStatus.CONFLICT, "ACTION_004", "사용자의 확인 답변을 받은 뒤에 실행할 수 있습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
