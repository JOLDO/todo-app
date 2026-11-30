package com.todo.todo;

import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.CaseBuilder;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import com.todo.todo.dto.PriorityCount;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

import static com.todo.todo.QTodo.todo;

@RequiredArgsConstructor
public class TodoRepositoryCustomImpl implements TodoRepositoryCustom {

    private final JPAQueryFactory queryFactory;   // QuerydslConfig에서 등록한 Bean

    @Override
    public List<PriorityCount> countByPriority(Long userId, LocalDateTime from, LocalDateTime to) {
        // 완료된 할일만 1로 세서 더함 → sum(case when completed then 1 else 0 end)
        // (OpenFeign 포크 7.x는 sum() 대신 결과 타입별 sumLong()/sumDouble() 등을 씀)
        // NumberExpression<Long>는 쿼리 안에 넣을 값을 만들 쿼리(결과가 long)를 담음
        NumberExpression<Long> completedCount = new CaseBuilder()
                .when(todo.completed.isTrue()).then(1L)
                .otherwise(0L)
                .sumLong();

        // 예) 내 할일이 [중요도5 완료, 중요도5 미완료, 중요도3 완료] 이면
        //   DB 결과(group by priority)        →  Projections.constructor가 한 줄씩 생성자 호출
        //   priority | count | completed
        //   5        | 2     | 1               →  new PriorityCount(5, 2L, 1L)
        //   3        | 1     | 1               →  new PriorityCount(3, 1L, 1L)
        //   최종 반환: List.of(PriorityCount[5, 2, 1], PriorityCount[3, 1, 1])
        return queryFactory
                .select(Projections.constructor(PriorityCount.class,   // 결과 한 줄 → PriorityCount 생성자로
                        todo.priority,
                        todo.count(),
                        completedCount))
                .from(todo)
                // where에 null이 들어가면 QueryDSL이 그 조건을 무시 → 값이 있는 조건만 SQL에 붙음
                .where(
                        todo.userId.eq(userId),   // 소유자 조건은 항상
                        endAfter(from),
                        startBefore(to)
                )
                .groupBy(todo.priority)
                .orderBy(todo.priority.desc())   // 중요한 것(5)부터
                .fetch();
    }

    // 기간과 겹치는 할일: end > from AND start < to (기존 search와 같은 기준)
    private BooleanExpression endAfter(LocalDateTime from) {
        return from != null ? todo.endAt.gt(from) : null;
    }

    private BooleanExpression startBefore(LocalDateTime to) {
        return to != null ? todo.startAt.lt(to) : null;
    }
}
