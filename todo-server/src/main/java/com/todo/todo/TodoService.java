package com.todo.todo;

import com.todo.common.BusinessException;
import com.todo.common.ErrorCode;
import com.todo.todo.dto.TodoRequest;
import com.todo.todo.dto.TodoResponse;
import com.todo.todo.dto.TodoSearchCondition;
import com.todo.todo.dto.TodoStatsResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.todo.todo.event.TodoChangedEvent;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

// 사람(API)이든 챗봇(Tool)이든 할일 변경은 전부 여기를 거침 → 소유자 검사·검증·알람 계산이 한곳
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TodoService {

    private final TodoRepository todoRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public TodoResponse create(Long userId, TodoRequest request, TodoSource source) {
        Todo todo = todoRepository.save(Todo.create(userId, request.title(), request.content(), request.startAt(),
                request.endAt(), request.priority(), request.remindMinutesBefore(), source));
        eventPublisher.publishEvent(new TodoChangedEvent(todo.getId(), userId));   // 커밋 후 임베딩
        return TodoResponse.from(todo);
    }

    public List<TodoResponse> search(Long userId, TodoSearchCondition condition) {
        if (condition.from() != null && condition.to() != null && !condition.to().isAfter(condition.from())) {
            throw new BusinessException(ErrorCode.TODO_INVALID_RANGE);
        }
        return todoRepository.search(userId, condition.from(), condition.to(), condition.priority(), condition.completed())
                .stream()
                .map(TodoResponse::from)
                .toList();
    }

    // 기간(from~to)과 겹치는 할일 통계. from/to는 선택 → 없으면 전체 기간
    public TodoStatsResponse stats(Long userId, LocalDateTime from, LocalDateTime to) {
        if (from != null && to != null && !to.isAfter(from)) {
            throw new BusinessException(ErrorCode.TODO_INVALID_RANGE);
        }
        return TodoStatsResponse.from(todoRepository.countByPriority(userId, from, to));
    }

    public TodoResponse get(Long userId, Long todoId) {
        return TodoResponse.from(findOwned(userId, todoId));
    }

    // 변경 감지(dirty checking)로 저장되므로 save() 호출 불필요
    @Transactional
    public TodoResponse update(Long userId, Long todoId, TodoRequest request) {
        Todo todo = findOwned(userId, todoId);
        todo.update(request.title(), request.content(), request.startAt(), request.endAt(),
                request.priority(), request.remindMinutesBefore()); //값을 객체에 채워 넣기만 함
        eventPublisher.publishEvent(new TodoChangedEvent(todoId, userId));
        return toResponseAfterFlush(todo);  //flush로 디비에 적용
    }

    @Transactional
    public TodoResponse complete(Long userId, Long todoId) {
        Todo todo = findOwned(userId, todoId);
        todo.complete();
        return toResponseAfterFlush(todo);
    }

    @Transactional
    public TodoResponse incomplete(Long userId, Long todoId) {
        Todo todo = findOwned(userId, todoId);
        todo.incomplete();
        return toResponseAfterFlush(todo);
    }

    @Transactional
    public void delete(Long userId, Long todoId) {
        todoRepository.delete(findOwned(userId, todoId));
        eventPublisher.publishEvent(new TodoChangedEvent(todoId, userId));   // 받는 쪽이 "없음"을 보고 벡터 삭제
    }

    /** id 목록 중 본인 것만, 주어진 순서대로 (검색 결과 순위 유지). 삭제됐거나 남의 것은 빠짐 */
    public List<TodoResponse> findOwnedIn(Long userId, List<Long> todoIds) {
        if (todoIds.isEmpty()) {
            return List.of();
        }
        Map<Long, Todo> byId = todoRepository.findAllById(todoIds).stream()
                .filter(t -> t.getUserId().equals(userId))
                .collect(Collectors.toMap(Todo::getId, Function.identity()));   //Function.identity() : Todo그대로
        return todoIds.stream().map(byId::get).filter(Objects::nonNull).map(TodoResponse::from).toList();   //todoIds에서 하나씩 byId에서 값을 읽어내서 null이 아닌것만 todoReponse형태의 리스트로 빼냄
    }

    // @UpdateTimestamp는 flush 시점에 채워짐 → 먼저 flush해야 응답의 updatedAt이 새 값
    private TodoResponse toResponseAfterFlush(Todo todo) {
        todoRepository.flush(); // flush: 변경을 지금 DB에 반영 → @UpdateTimestamp(updatedAt)가 채워진 상태로 응답 만들기
        return TodoResponse.from(todo);
    }

    // 남의 할일이면 403이 아니라 404 → 그 id의 할일이 존재하는지조차 알려주지 않음
    private Todo findOwned(Long userId, Long todoId) {
        return todoRepository.findByIdAndUserId(todoId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.TODO_NOT_FOUND));
    }
}
