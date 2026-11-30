package com.todo.ai.guard;

/**
 * 도구 호출 하드 한도 초과 → 대화 요청 자체를 중단
 * ToolExecutionException이 아니라서 Spring AI가 메시지로 바꿔 LLM에 돌려주지 않고 그대로 던짐 (루프 강제 종료)
 */
public class ToolCallLimitExceededException extends RuntimeException {

    public ToolCallLimitExceededException(int calls) {
        super("도구 호출 하드 한도 초과: " + calls + "회");
    }
}
