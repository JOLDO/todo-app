package com.todo.todo;

import com.todo.todo.dto.TodoRequest;
import com.todo.todo.dto.TodoResponse;
import com.todo.todo.dto.TodoSearchCondition;
import com.todo.todo.dto.TodoStatsResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;

// userId는 요청값이 아니라 JWT에서 꺼냄 (JwtAuthenticationFilter가 principal에 넣어 둠)
@Tag(name = "Todo", description = "할일 (본인 것만)")
@RestController
@RequestMapping("/api/todos")
@RequiredArgsConstructor
public class TodoController {

    private final TodoService todoService;

    @Operation(summary = "할일 생성")
    @PostMapping
    public ResponseEntity<TodoResponse> create(@AuthenticationPrincipal Long userId,
                                               @Valid @RequestBody TodoRequest request) {   //요청 바디에 옴
        TodoResponse response = todoService.create(userId, request, TodoSource.MANUAL);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(response.id()).toUri();   // /api/todos/{response.id}이런 형식의 uri를 만 안넣어줘도 됨 그냥 헤더에 보내주는 관례
        return ResponseEntity.created(location).body(response);
    }

    /*
      GET /api/todos                                  → 내 할일 전체
      GET /api/todos?completed=true                   → 완료한 것만
      GET /api/todos?priority=3                       → 중요도 3만
      GET /api/todos?from=2026-11-28T00:00:00&to=2026-11-29T00:00:00   → 오늘 하루
     */
    @Operation(summary = "할일 목록", description = "from~to 기간과 겹치는 할일. 조건은 전부 선택, 시작 시간순")
    @GetMapping
    public List<TodoResponse> search(@AuthenticationPrincipal Long userId,
                                     @Valid @ParameterObject TodoSearchCondition condition) {   //쿼리 파라미터(객체 하나로) 그래서 parameterobject
        return todoService.search(userId, condition);
    }

    // "/stats"처럼 고정 경로가 "/{id}" 같은 변수 경로보다 우선 → stats가 id로 잘못 해석되지 않음
    //requestparam도 쿼리 파라미터로 오는데 객체가 아닌 따로따로 하나씩  받을때
    @Operation(summary = "할일 통계", description = "from~to 기간과 겹치는 할일의 전체/완료 개수, 완료율(%), 중요도별 개수. 기간은 선택(없으면 전체)")
    @GetMapping("/stats")
    public TodoStatsResponse stats(@AuthenticationPrincipal Long userId,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return todoService.stats(userId, from, to);
    }

    @Operation(summary = "할일 상세")
    @GetMapping("/{id}")
    public TodoResponse get(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return todoService.get(userId, id);
    }

    @Operation(summary = "할일 수정", description = "전체 수정. 시작 시간/알람 분이 바뀌면 알람 시각 다시 계산")
    @PutMapping("/{id}")
    public TodoResponse update(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                               @Valid @RequestBody TodoRequest request) {
        return todoService.update(userId, id, request);
    }

    @Operation(summary = "완료 처리")
    @PatchMapping("/{id}/complete")
    public TodoResponse complete(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return todoService.complete(userId, id);
    }

    @Operation(summary = "완료 취소")
    @PatchMapping("/{id}/incomplete")
    public TodoResponse incomplete(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return todoService.incomplete(userId, id);
    }

    @Operation(summary = "할일 삭제")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        todoService.delete(userId, id);
        return ResponseEntity.noContent().build();
    }
}
