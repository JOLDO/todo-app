package com.todo.todo.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

// 생성(POST)과 전체 수정(PUT)에 같이 사용. 끝 > 시작 검증은 엔티티(Todo)에서 (챗봇 경로도 같은 규칙)
public record TodoRequest(
        @NotBlank(message = "제목을 입력하세요.")
        @Size(max = 100, message = "제목은 100자 이하입니다.")
        String title,

        @Size(max = 5000, message = "내용은 5000자 이하입니다.")
        String content,

        @Schema(example = "2026-11-25T15:00:00")
        @NotNull(message = "시작 시간을 입력하세요.")
        LocalDateTime startAt,

        @Schema(example = "2026-11-25T16:00:00")
        @NotNull(message = "끝 시간을 입력하세요.")
        LocalDateTime endAt,

        @Schema(description = "1(낮음) ~ 5(매우 중요)", example = "3")
        @NotNull(message = "중요도를 입력하세요.")
        @Min(value = 1, message = "중요도는 1~5입니다.")
        @Max(value = 5, message = "중요도는 1~5입니다.")
        Integer priority,

        @Schema(description = "시작 몇 분 전에 알람 (없으면 알람 안 함, 최대 7일)", example = "30")
        @PositiveOrZero(message = "알람 시간은 0분 이상입니다.")
        @Max(value = 1440, message = "알람은 최대 1일(1440분) 전까지입니다.")
        Integer remindMinutesBefore
) {
}
