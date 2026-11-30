package com.todo.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ChatRequest(
        @Schema(description = "이어서 할 대화 id. 비우면 새 대화")
        @Pattern(regexp = "^[0-9a-fA-F-]{36}$", message = "대화 id 형식이 올바르지 않습니다.")       //36글자 숫자,영어,하이픈 정규식(uuid)
        String conversationId,

        // 입력 길이 제한: 비용/프롬프트 인젝션 공격 면적 축소
        @Schema(example = "내일 오후 3시부터 4시까지 치과 예약, 중요도 4, 30분 전에 알려줘")
        @NotBlank(message = "메시지를 입력하세요.")
        @Size(max = 2000, message = "메시지는 2000자 이하입니다.")
        String message
) {
}
