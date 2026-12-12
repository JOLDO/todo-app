"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { complete, getTodos, incomplete } from "@/api/todo";
import type { TodoResponse } from "@/api/todo";
import { formatDateTime } from "@/util/formatDateTime";

export default function TodosPage() {
  const [todos, setTodos] = useState<TodoResponse[] | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    async function load() {
      try {
        setTodos(await getTodos());
      } catch (e) {
        setError((e as Error).message);
      }
    }
    load();
  }, []); //화면 그려지고 딱 한번만 쓰임

  async function handleToggle(todo: TodoResponse) {
    try {
      const updated = todo.completed
        ? await incomplete(todo.id)
        : await complete(todo.id);
      setTodos((prev) => prev!.map((t) => (t.id === updated.id ? updated : t)));
    } catch (e) {
      alert((e as Error).message);
    }
  }

  if (error !== "") {
    return <p>{error}</p>;
  }
  if (todos === null) {
    return <p>불러오는 중...</p>;
  }
  // 클래스네임
  // size-5: 가로·세로 20px, line-through: 글자 가운데 줄 긋기
  // p-6: 사방 안쪽 여백 24px, text-center: 글자 가운데 정렬
  // divide-y: 줄마다 사이에 가로선, divide-gray-200: 그 선을 연한 회색으로
  // px-4 py-3: 좌우 16px 상하 12px 안쪽 여백, accent-[#6750A4]: 체크박스 색을 보라로
  // text-base: 글씨 16px, text-[13px]: 글씨 13px, mt-0.5: 위 바깥 여백 2px
  // fixed: 스크롤해도 화면 그 자리에 고정, right-6 bottom-24: 화면 오른쪽 24px, 아래 96px(하단 탭 80px 위)
  // size-14: 가로·세로 56px, rounded-2xl: 둥근 모서리 16px, bg-[#EADDFF]: 연보라 배경, text-[#21005D]: 진보라 아이콘
  // shadow-md: 중간 그림자, size-6: 가로·세로 24px, fill-current: 아이콘을 글자색으로 채움
  return (
    <>
      {todos.length === 0 && (
        <p className="p-6 text-center">할일이 없습니다.</p>
      )}
      <ul className="divide-y divide-gray-200">
        {todos.map((todo) => (
          <li key={todo.id} className="flex items-center gap-2 px-4 py-3">
            <input
              type="checkbox"
              checked={todo.completed}
              onChange={() => handleToggle(todo)}
              className="size-5 accent-[#6750A4]"
            />
            <div className="flex-1">
              <Link
                href={`/todos/${todo.id}`}
                className={`text-base ${todo.completed ? "text-gray-400 line-through" : ""}`}
              >
                {todo.title}
              </Link>
              <p className="mt-0.5 text-[13px] text-gray-500">
                {formatDateTime(todo.startAt)} ~ {formatDateTime(todo.endAt)}
              </p>
            </div>
            <span className="text-[13px] text-gray-500">
              중요도 {todo.priority}
            </span>
          </li>
        ))}
      </ul>
      <Link
        href="/todos/new"
        aria-label="할일 추가"
        className="fixed right-6 bottom-24 flex size-14 items-center justify-center rounded-2xl bg-[#EADDFF] text-[#21005D] shadow-md"
      >
        <svg viewBox="0 0 24 24" className="size-6 fill-current">
          <path d="M19,13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z" />
        </svg>
      </Link>
    </>
  );
}
