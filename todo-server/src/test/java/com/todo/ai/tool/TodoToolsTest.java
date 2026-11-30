package com.todo.ai.tool;

import com.todo.common.BusinessException;
import com.todo.common.ErrorCode;
import com.todo.notification.NotificationService;
import com.todo.todo.TodoService;
import com.todo.todo.TodoSource;
import com.todo.todo.dto.TodoRequest;
import com.todo.todo.dto.TodoResponse;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

// LLM 없이 도구만 검증: 모델이 무엇을 보내든 userId는 서버가 넣은 ToolContext 값만 쓰는지
class TodoToolsTest {

    private final TodoService todoService = mock(TodoService.class);
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
    private final TodoTools tools = new TodoTools(todoService, mock(NotificationService.class), validator,
            mock(com.todo.ai.rag.HybridSearchService.class), mock(com.todo.ai.action.PendingActionService.class));

    private static ToolContext contextOf(long userId) {
        return new ToolContext(new ChatTurn(userId, "conv-1", LocalDateTime.now()).asToolContext());
    }

    @Test
    @DisplayName("남의 할일 id로 수정 요청 → 로그인한 사용자 id로 조회되어 '찾을 수 없음', 수정 안 됨")
    void cannotUpdateOthersTodo() {
        when(todoService.get(2L, 9L)).thenThrow(new BusinessException(ErrorCode.TODO_NOT_FOUND));

        assertThatThrownBy(() -> tools.updateTodo(9L, "해킹됨", null, null, null, null, null, null, contextOf(2L)))
                .isInstanceOf(BusinessException.class)
                .hasMessage(ErrorCode.TODO_NOT_FOUND.getMessage());
        verify(todoService, never()).update(anyLong(), anyLong(), any());
    }

    @Test
    @DisplayName("생성은 ToolContext의 userId + source=CHAT, 바뀐 할일이 ChatTurn에 기록됨")
    void createUsesContextUser() {
        TodoResponse created = response(5L);
        when(todoService.create(eq(7L), any(TodoRequest.class), eq(TodoSource.CHAT))).thenReturn(created);
        ToolContext context = contextOf(7L);

        tools.createTodo("치과", "2026-11-25T15:00", "2026-11-25T16:00", 4, null, 30, context);

        verify(todoService).create(eq(7L), any(TodoRequest.class), eq(TodoSource.CHAT));
        assertThat(ChatTurn.from(context).changedTodos()).containsExactly(created);
    }

    @Test
    @DisplayName("시간 형식이 틀리면 LLM이 고칠 수 있게 형식을 알려 주는 오류")
    void invalidTimeFormat() {
        assertThatThrownBy(() -> tools.createTodo("치과", "내일 3시", "2026-11-25T16:00", 3, null, null, contextOf(1L)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("startAt 형식이 잘못됐습니다")
                .hasMessageContaining("yyyy-MM-ddTHH:mm");
        verifyNoInteractions(todoService);
    }

    @Test
    @DisplayName("API와 같은 검증 규칙(제목 필수, 중요도 1~5)을 도구에도 적용")
    void validatesLikeApi() {
        assertThatThrownBy(() -> tools.createTodo(" ", "2026-11-25T15:00", "2026-11-25T16:00", 9, null, null, contextOf(1L)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("title")
                .hasMessageContaining("priority");
        verifyNoInteractions(todoService);
    }

    @Test
    @DisplayName("ToolContext가 없으면(서버 버그) 실행 거부")
    void requiresContext() {
        assertThatThrownBy(() -> tools.completeTodo(1L, true, new ToolContext(java.util.Map.of())))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(todoService);
    }

    private static TodoResponse response(Long id) {
        LocalDateTime start = LocalDateTime.of(2026, 11, 25, 15, 0);
        return new TodoResponse(id, "치과", null, start, start.plusHours(1), 4, 30, start.minusMinutes(30),
                false, TodoSource.CHAT, start, start);
    }
}
