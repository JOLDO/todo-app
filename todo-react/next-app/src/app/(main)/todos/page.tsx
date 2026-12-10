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
  // mb-4: 아래 바깥 여백 16px, size-5: 가로·세로 20px, line-through: 글자 가운데 줄 긋기
  return (
    <>
      <div className="mb-4 flex items-center justify-between">
        <h2>할일</h2>
        <Link
          href="/todos/new"
          className="rounded-md bg-blue-600 px-4 py-2.5 text-white"
        >
          새 할일
        </Link>
      </div>
      {todos.length === 0 && <p className="text-gray-500">할일이 없습니다.</p>}
      <ul className="flex flex-col gap-2">
        {todos.map((todo) => (
          <li
            key={todo.id}
            className="flex items-center gap-3 rounded-lg border border-gray-200 p-4"
          >
            <input
              type="checkbox"
              checked={todo.completed}
              onChange={() => handleToggle(todo)}
              className="size-5"
            />
            <div className="flex-1">
              <Link
                href={`/todos/${todo.id}`}
                className={`font-medium ${todo.completed ? "text-gray-400 line-through" : ""}`}
              >
                {todo.title}
              </Link>
              <p className="text-sm text-gray-500">
                {formatDateTime(todo.startAt)} ~ {formatDateTime(todo.endAt)} ·
                중요도 {todo.priority}
              </p>
            </div>
          </li>
        ))}
      </ul>
    </>
  );
}
