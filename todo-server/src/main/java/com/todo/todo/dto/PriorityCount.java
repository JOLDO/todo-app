package com.todo.todo.dto;

// 중요도 하나에 대한 집계 결과 (group by priority 한 줄)
public record PriorityCount(Integer priority, Long total, Long completed) {
}
