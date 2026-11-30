package com.todo.ai.action;

import com.todo.common.BusinessException;
import com.todo.common.ErrorCode;
import com.todo.todo.TodoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

// 확인 절차의 서버 쪽 규칙: 모델이 속아서 confirmAction을 불러도 여기서 막혀야 함
class PendingActionServiceTest {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final LocalDateTime CREATED = LocalDateTime.of(2026, 11, 25, 10, 0);

    private final PendingActionRepository repository = mock(PendingActionRepository.class);
    private final TodoService todoService = mock(TodoService.class);

    private PendingActionService serviceAt(LocalDateTime now) {
        Clock clock = Clock.fixed(now.atZone(SEOUL).toInstant(), SEOUL);
        return new PendingActionService(repository, todoService, clock);
    }

    private PendingAction stored() {
        PendingAction action = PendingAction.create(1L, "conv-1", PendingActionType.DELETE_TODO, 9L, "'치과' 삭제", CREATED);
        when(repository.findForUpdate(action.getId(), 1L)).thenReturn(Optional.of(action));
        return action;
    }

    @Test
    @DisplayName("다음 요청(이전에 만든 확인 대기)에서 실행하면 삭제되고 실행 표시")
    void confirmInLaterTurn() {
        PendingAction action = stored();
        LocalDateTime nextTurn = CREATED.plusSeconds(30);

        Long target = serviceAt(nextTurn.plusSeconds(1)).confirm(1L, action.getId(), "conv-1", nextTurn);

        assertThat(target).isEqualTo(9L);
        verify(todoService).delete(1L, 9L);
        assertThat(action.isExecuted()).isTrue();
    }

    @Test
    @DisplayName("같은 요청 안에서 만들고 바로 실행 → 거부 (사용자 응답 기회 없음, 인젝션 방어)")
    void rejectSameTurn() {
        PendingAction action = stored();

        assertThatThrownBy(() -> serviceAt(CREATED.plusSeconds(1)).confirm(1L, action.getId(), "conv-1", CREATED))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.ACTION_NEEDS_USER_CONFIRMATION);
        verify(todoService, never()).delete(anyLong(), anyLong());
    }

    @Test
    @DisplayName("5분 지나면 만료, 다른 대화에서 실행 불가, 두 번 실행 불가")
    void expiredOtherConversationAndTwice() {
        PendingAction action = stored();
        LocalDateTime nextTurn = CREATED.plusSeconds(30);

        assertThatThrownBy(() -> serviceAt(CREATED.plusMinutes(5)).confirm(1L, action.getId(), "conv-1", nextTurn))
                .extracting("errorCode").isEqualTo(ErrorCode.ACTION_EXPIRED);
        assertThatThrownBy(() -> serviceAt(nextTurn).confirm(1L, action.getId(), "conv-OTHER", nextTurn))
                .extracting("errorCode").isEqualTo(ErrorCode.ACTION_NOT_FOUND);

        serviceAt(nextTurn).confirm(1L, action.getId(), "conv-1", nextTurn);
        assertThatThrownBy(() -> serviceAt(nextTurn).confirm(1L, action.getId(), "conv-1", nextTurn))
                .extracting("errorCode").isEqualTo(ErrorCode.ACTION_ALREADY_EXECUTED);
        verify(todoService, times(1)).delete(1L, 9L);
    }

    @Test
    @DisplayName("남의 확인 대기 id → 찾을 수 없음")
    void otherUser() {
        PendingAction action = stored();
        when(repository.findForUpdate(action.getId(), 2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> serviceAt(CREATED).confirm(2L, action.getId(), null, null))
                .extracting("errorCode").isEqualTo(ErrorCode.ACTION_NOT_FOUND);
    }
}
