package com.todo.todo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

// GET /api/todos?from=&to=&priority=&completed= (전부 선택)
public record TodoSearchCondition(
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
        @Min(value = 1, message = "중요도는 1~5입니다.") @Max(value = 5, message = "중요도는 1~5입니다.") Integer priority,
        Boolean completed
) {
}
