package com.todo.todo.dto;

import java.util.List;

// 할일 통계 응답: 전체/완료 개수, 완료율(%), 중요도별 개수
public record TodoStatsResponse(
        long total,
        long completed,
        double completionRate,
        List<PriorityCount> byPriority
) {

    // 중요도별 집계 결과를 더해서 전체 합계와 완료율 계산 (DB 쿼리는 중요도별 1번만)
    // 예) [PriorityCount[5, 2, 1], PriorityCount[3, 1, 1]] → total=3, completed=2, completionRate=66.7
    // from을 사용해서 레코드에 값을 담음
    public static TodoStatsResponse from(List<PriorityCount> byPriority) {
        long total = byPriority.stream().mapToLong(PriorityCount::total).sum(); //PriorityCount::total는 p -> p.total()로 표현 가능
        long completed = byPriority.stream().mapToLong(PriorityCount::completed).sum(); //PriorityCount::completed는 p -> p.completed()로 표현 가능
        // 할일이 0개면 0으로 나누지 않도록 0.0, 소수점 첫째 자리까지 반올림
        double rate = total == 0 ? 0.0 : Math.round(completed * 1000.0 / total) / 10.0;
        return new TodoStatsResponse(total, completed, rate, byPriority);
    }
}
