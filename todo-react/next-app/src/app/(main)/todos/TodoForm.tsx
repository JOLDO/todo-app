"use client";

import { useEffect, useState } from "react";
import type { SubmitEvent } from "react";
import { useRouter } from "next/navigation";
import { createTodo, getTodo, updateTodo } from "@/api/todo";
import type { TodoRequest } from "@/api/todo";

type Props = {
  todoId?: number;
};

// 컴포넌트이기 때문에 Props를 직접 만들어서 써야 함
// 레이아웃, 페이지는 Next가 넘겨주는 props라 LayoutProps<"파일 경로">,
// PageProps<"/todos/[id]">처럼 파일 위치의 경로를 적음
export default function TodoForm({ todoId }: Props) {
  const [title, setTitle] = useState("");
  const [content, setContent] = useState("");
  const [startAt, setStartAt] = useState("");
  const [endAt, setEndAt] = useState("");
  const [priority, setPriority] = useState(3);
  const [remind, setRemind] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const [loaded, setLoaded] = useState(todoId === undefined);
  const router = useRouter();

  useEffect(() => {
    if (todoId === undefined) {
      return;
    }
    async function load(id: number) {
      try {
        const todo = await getTodo(id);
        setTitle(todo.title);
        setContent(todo.content ?? "");
        setStartAt(todo.startAt.substring(0, 16));
        setEndAt(todo.endAt.substring(0, 16));
        setPriority(todo.priority);
        setRemind(todo.remindMinutesBefore?.toString() ?? "");
        setLoaded(true);
      } catch (e) {
        setError((e as Error).message);
      }
    }
    load(todoId);
  }, [todoId]);

  async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault();
    setLoading(true);
    setError("");
    const request: TodoRequest = {
      title,
      content: content === "" ? null : content,
      startAt: startAt === "" ? null : startAt,
      endAt: endAt === "" ? null : endAt,
      priority,
      remindMinutesBefore: remind === "" ? null : Number(remind),
    };
    try {
      if (todoId === undefined) {
        await createTodo(request);
      } else {
        await updateTodo(todoId, request);
      }
      alert("저장했습니다.");
      router.back();
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setLoading(false);
    }
  }

  if (!loaded && error !== "") {
    return <p>{error}</p>;
  }
  if (!loaded) {
    return <p>불러오는 중...</p>;
  }

  // 클래스네임
  // flex flex-col gap-3: 세로로 쌓고 사이 간격 12px
  // gap-1: 글자와 입력칸 사이 간격 4px, text-sm: 글씨 14px, text-gray-600: 회색 글자
  // accent-[#6750A4]: 슬라이더 색을 보라로
  // mt-3: 위 바깥 여백 12px(gap 12px과 합쳐 24px)
  return (
    <form onSubmit={handleSubmit} className="flex flex-col gap-3">
      <input
        placeholder="제목"
        value={title}
        onChange={(event) => setTitle(event.target.value)}
      />
      <textarea
        placeholder="내용 (선택)"
        rows={3}
        value={content}
        onChange={(event) => setContent(event.target.value)}
      />
      <label className="flex flex-col gap-1 text-sm text-gray-600">
        시작
        <input
          type="datetime-local"
          value={startAt}
          onChange={(event) => setStartAt(event.target.value)}
        />
      </label>
      <label className="flex flex-col gap-1 text-sm text-gray-600">
        끝
        <input
          type="datetime-local"
          value={endAt}
          onChange={(event) => setEndAt(event.target.value)}
        />
      </label>
      <label className="flex flex-col gap-1 text-sm text-gray-600">
        중요도 (1~5): {priority}
        <input
          type="range"
          min={1}
          max={5}
          value={priority}
          onChange={(event) => setPriority(Number(event.target.value))}
          className="accent-[#6750A4]"
        />
      </label>
      <input
        type="number"
        placeholder="알람 (시작 몇 분 전, 비우면 없음)"
        value={remind}
        onChange={(event) => setRemind(event.target.value)}
      />
      {error !== "" && (
        <p style={{ color: "red", whiteSpace: "pre-line" }}>{error}</p>
      )}
      <button type="submit" disabled={loading} className="mt-3">
        저장
      </button>
    </form>
  );
}
