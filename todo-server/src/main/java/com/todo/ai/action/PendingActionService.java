package com.todo.ai.action;

import com.todo.ai.action.dto.PendingActionResponse;
import com.todo.common.BusinessException;
import com.todo.common.ErrorCode;
import com.todo.todo.TodoService;
import com.todo.todo.dto.TodoResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PendingActionService {

    private static final DateTimeFormatter SUMMARY_TIME = DateTimeFormatter.ofPattern("M/d(E) HH:mm", Locale.KOREAN);   //12/2(수) 12:00

    private final PendingActionRepository repository;
    private final TodoService todoService;
    private final Clock clock;

    /** 삭제 "요청"만 만든다. 실제 삭제는 confirm에서 */
    @Transactional
    public PendingActionResponse requestDelete(Long userId, String conversationId, Long todoId) {
        TodoResponse todo = todoService.get(userId, todoId);   // 남의 할일이면 여기서 404
        String summary = "'%s' %s 삭제".formatted(todo.title(), todo.startAt().format(SUMMARY_TIME));
        PendingAction action = repository.save(PendingAction.create(userId, conversationId,
                PendingActionType.DELETE_TODO, todoId, summary, LocalDateTime.now(clock)));
        log.info("확인 대기 생성: id={} userId={} {}", action.getId(), userId, summary);
        return PendingActionResponse.from(action);
    }

    /**
     * 확인 대기 실행.
     * @param requestStartedAt 챗봇 경유면 이번 채팅 요청의 시작 시각 → 그 전에 만든 요청만 실행 가능
     *                         (같은 요청 안에서 "요청 + 실행"을 한 번에 하는 것 차단). 앱의 확인 버튼(REST)이면 null
     * @return 실행된 대상 id
     */
    @Transactional
    public Long confirm(Long userId, String actionId, String conversationId, LocalDateTime requestStartedAt) {
        PendingAction action = repository.findForUpdate(actionId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ACTION_NOT_FOUND));
        LocalDateTime now = LocalDateTime.now(clock);

        if (action.isExecuted()) {
            throw new BusinessException(ErrorCode.ACTION_ALREADY_EXECUTED);
        }
        if (action.isExpired(now)) {
            throw new BusinessException(ErrorCode.ACTION_EXPIRED);
        }
        if (requestStartedAt != null) { //대화로 컨펌했을때(ai 요청했을때)   //버튼으로 컨펌 했을때(requestStartedAt == null)
            // 다른 대화에서 만든 요청을 이 대화에서 실행 금지
            if (action.getConversationId() == null || !action.getConversationId().equals(conversationId)) {
                throw new BusinessException(ErrorCode.ACTION_NOT_FOUND);
            }
            if (!action.getCreatedAt().isBefore(requestStartedAt)) {
                throw new BusinessException(ErrorCode.ACTION_NEEDS_USER_CONFIRMATION);
            }
        }

        switch (action.getType()) {
            case DELETE_TODO -> todoService.delete(userId, action.getTargetId());
        }
        action.markExecuted(now);   //실행했다는 표시
        log.info("확인 대기 실행: id={} userId={} {}", actionId, userId, action.getSummary());
        return action.getTargetId();    //어느 아이디를 컨펌했는데 리턴
    }

    @Transactional(readOnly = true)
    public Optional<PendingAction> find(Long userId, String actionId) { //자기께 맞는 삭제 대기를 찾음
        return repository.findById(actionId).filter(a -> a.getUserId().equals(userId));
    }

    @Transactional(readOnly = true)
    public List<PendingActionResponse> active(Long userId, String conversationId) {
        return repository.findActive(userId, conversationId, LocalDateTime.now(clock)).stream()
                .map(PendingActionResponse::from)
                .toList();
    }

    // 만료되고 하루 지난 기록 정리 (감사용으로 잠깐 남겨 둠)
    @Scheduled(cron = "0 30 4 * * *", zone = "Asia/Seoul")
    @Transactional
    public void cleanup() {
        int deleted = repository.deleteExpiredBefore(LocalDateTime.now(clock).minusDays(1));    //매 4시30분에 만료된지 하루넘은 이력들을 삭제 하고 삭제한 갯수를 빼냄
        if (deleted > 0) {
            log.info("만료된 확인 대기 {}건 삭제", deleted);
        }
    }
}
