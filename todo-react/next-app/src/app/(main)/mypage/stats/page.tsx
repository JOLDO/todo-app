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

  return (
    <div className="flex flex-col gap-3">
      <h2>통계</h2>
      <p className="text-gray-500">
        전체 {stats.total}개 · 완료 {stats.completed}개
      </p>
      <p className="text-lg font-bold">완료율 {stats.completionRate}%</p>
      <progress value={stats.completionRate} max={100} className="w-full" />
      <h3 className="mt-4 font-bold">중요도별</h3>
      {[5, 4, 3, 2, 1].map((priority) => {
        const count = stats.byPriority.find((c) => c.priority === priority);
        return (
          <p key={priority} className="rounded-lg border border-gray-200 p-3">
            중요도 {priority}: 완료 {count?.completed ?? 0} / 전체{" "}
            {count?.total ?? 0}
          </p>
        );
      })}
    </div>
  );
}
