package com.todo.todo;

import com.todo.todo.dto.PriorityCount;

import java.time.LocalDateTime;
import java.util.List;

// Spring Data가 자동으로 못 만드는 쿼리(QueryDSL 동적 쿼리)를 직접 구현하기 위한 인터페이스
// 구현 클래스 이름은 반드시 "TodoRepositoryCustom + Impl" → Spring이 찾아서 TodoRepository에 합쳐줌
public interface TodoRepositoryCustom {

    /**
     * 중요도별 전체/완료 개수 (통계용).
     * 기간(from~to)과 겹치는 할일만 집계, from/to가 null이면 그 조건은 where에서 빠짐
     */
    List<PriorityCount> countByPriority(Long userId, LocalDateTime from, LocalDateTime to);
}
