package com.todo.ai.action.dto;

import com.todo.ai.action.PendingAction;
import com.todo.ai.action.PendingActionType;

import java.time.LocalDateTime;

// 프론트는 이걸로 "삭제할까요? [확인]" 버튼을 띄우고, 누르면 POST /api/chat/actions/{id}/confirm
public record PendingActionResponse(String id, PendingActionType type, Long targetId, String summary,
                                    LocalDateTime expiresAt) {

    public static PendingActionResponse from(PendingAction a) {
        return new PendingActionResponse(a.getId(), a.getType(), a.getTargetId(), a.getSummary(), a.getExpiresAt());
    }
}
