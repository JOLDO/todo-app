package com.todo.ai.dto;

import com.todo.ai.action.dto.PendingActionResponse;
import com.todo.todo.dto.TodoResponse;

import java.util.List;

/**
 * changedTodos: 이번 대화로 생성/수정/완료된 할일 → 프론트는 이걸로 목록/캘린더를 바로 갱신
 * deletedTodoIds: 이번 대화로 삭제된 할일
 * pendingActions: 확인이 필요한 작업(삭제) 목록. 한 번에 여러 개 지워 달라고 하면 여러 개. 없으면 빈 리스트
 *                 프론트는 항목마다 [확인] 버튼 → POST /api/chat/actions/{id}/confirm, 또는 사용자가 "응"이라고 답장
 * remaining: 이번 요청까지 센 뒤 오늘 남은 채팅 횟수 (0이면 다음 요청은 429)
 */
public record ChatReply(String conversationId, String reply, List<TodoResponse> changedTodos,
                        List<Long> deletedTodoIds, List<PendingActionResponse> pendingActions, long remaining) {
}
