"use client";

import { useEffect, useState } from "react";
import { getStats } from "@/api/todo";
import type { TodoStatsResponse } from "@/api/todo";

export default function StatsPage() {
  const [stats, setStats] = useState<TodoStatsResponse | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    async function load() {
      try {
        setStats(await getStats());
      } catch (e) {
        setError((e as Error).message);
      }
    }
    load();
  }, []);

  if (error !== "") {
    return <p>{error}</p>;
  }
  if (stats === null) {
    return <p>불러오는 중...</p>;
  }

  // 클래스네임
  // flex flex-col: 세로로 쌓음
  // text-lg: 글씨 18px, font-bold: 굵게, text-base: 글씨 16px
  // mt-4: 위 바깥 여백 16px, mt-2: 8px, mt-6: 24px, mt-1.5: 6px
  // h-2: 높이 8px, w-full: 가로 꽉 채움, rounded-full: 양 끝 둥글게
  // bg-[#E8DEF8]: 연보라 바탕 막대, bg-[#6750A4]: 보라 채움 막대(너비는 style의 width로 완료율만큼)
  // text-[15px]: 글씨 15px
  return (
    <div className="flex flex-col">
      <p className="text-lg font-bold">
        전체 {stats.total}개 · 완료 {stats.completed}개
      </p>
      <p className="mt-4 text-base">완료율 {stats.completionRate}%</p>
      <div className="mt-2 h-2 w-full rounded-full bg-[#E8DEF8]">
        <div
          className="h-2 rounded-full bg-[#6750A4]"
          style={{ width: `${stats.completionRate}%` }}
        />
      </div>
      <h3 className="mt-6 text-base font-bold">중요도별</h3>
      {[5, 4, 3, 2, 1].map((priority) => {
        const count = stats.byPriority.find((c) => c.priority === priority);
        return (
          <p key={priority} className="mt-1.5 text-[15px]">
            중요도 {priority}: 완료 {count?.completed ?? 0} / 전체{" "}
            {count?.total ?? 0}
          </p>
        );
      })}
    </div>
  );
}
