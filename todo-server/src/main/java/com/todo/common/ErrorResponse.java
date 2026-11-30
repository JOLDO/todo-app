package com.todo.common;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

// fieldErrors는 검증 실패일 때만, remainingAttempts는 로그인 실패(401)일 때만 내려감 (null이면 JSON에서 빠짐)
/*
뜻: 응답 객체를 JSON으로 바꿀 때 값이 null인 필드는 아예 빼라는 설정이에요. Jackson(스프링이 쓰는 JSON 변환 라이브러리)이 이걸 보고 처리해요.

  없으면: 모든 에러에 빈 칸이 다 따라붙어요.
  {"code": "TODO_001", "message": "할일을 찾을 수 없습니다.", "fieldErrors": null, "remainingAttempts": null}

  있으면: 값이 있는 칸만 나가요.
  {"code": "TODO_001", "message": "할일을 찾을 수 없습니다."}
*/
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(String code, String message, Map<String, String> fieldErrors, Long remainingAttempts) {

    public static ErrorResponse of(ErrorCode errorCode) {
        return new ErrorResponse(errorCode.getCode(), errorCode.getMessage(), null, null);
    }

    public static ErrorResponse of(ErrorCode errorCode, Map<String, String> fieldErrors) {
        return new ErrorResponse(errorCode.getCode(), errorCode.getMessage(), fieldErrors, null);
    }

    public static ErrorResponse withRemainingAttempts(ErrorCode errorCode, long remainingAttempts) {
        return new ErrorResponse(errorCode.getCode(), errorCode.getMessage(), null, remainingAttempts);
    }
}
