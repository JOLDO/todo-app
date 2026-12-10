"use client";

import { use, useEffect, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { markRead } from "@/api/notification";
import { deleteTodo, getTodo } from "@/api/todo";
import type { TodoResponse } from "@/api/todo";
import { formatDateTime } from "@/util/formatDateTime";

//[id] = id부분만 갈아 키운다
export default function TodoDetailPage({
  //  경로 추가된 정보를 읽거나 쿼리 파람의 정보를 읽음
  params,
  searchParams,
}: PageProps<"/todos/[id]">) {
  ///todos/1이렇게 확정으로 id를 받는 경우는 params로 받음, nullable로 받아야 해서 쿼리 파람으로 받을 경우 searchParams으로 받음
  const id = Number(use(params).id); // use(params) = 목록에서 선택하고 이 페이지로 올때 넘겨받은 값을 받아옴(null일수 없을땐 [id]이런식으로 props에 붙여서 보내줌)
  const [todo, setTodo] = useState<TodoResponse | null>(null);
  const [error, setError] = useState(""); //이 값이 변하면 화면을 렌더함
  const [deleting, setDeleting] = useState(false);
  const router = useRouter();

  useEffect(() => {
    async function load() {
      try {
        setTodo(await getTodo(id));
      } catch (e) {
        setError((e as Error).message);
      }
    }
    load();
  }, [id]);

  const notificationId = use(searchParams).notification; //이 화면으로 올때 notification을 붙여주면(알림 눌렀을때) 값을 받아옴
  useEffect(() => {
    if (typeof notificationId !== "string") {
      return;
    }
    async function read(id: number) {
      try {
        await markRead(id); //해당 알림을 읽음 표시 해줌
      } catch {}
    }
    read(Number(notificationId)); //Number(string) : 글자를 숫자로 바꾸는 함수
  }, [notificationId]);

  async function handleDelete() {
    setDeleting(true);
    try {
      await deleteTodo(id);
      alert("삭제했습니다.");
      router.back();
    } catch (e) {
      alert((e as Error).message);
      setDeleting(false);
    }
  }

  if (error !== "") {
    return <p>{error}</p>;
  }
  if (todo === null) {
    return <p>불러오는 중...</p>;
  }

  return (
    <div className="flex flex-col gap-3">
      <h2>{todo.title}</h2>
      <p className="text-gray-500">
        {formatDateTime(todo.startAt)} ~ {formatDateTime(todo.endAt)}
      </p>
      <p>중요도 {todo.priority}</p>
      <p>
        {todo.remindMinutesBefore === null
          ? "알람 없음"
          : `${todo.remindMinutesBefore}분 전 알람`}
      </p>
      <p>{todo.completed ? "완료" : "미완료"}</p>
      <p>{todo.source === "AI" ? "챗봇이 작성" : "직접 작성"}</p>
      {/* whiteSpace: "pre-line"은 \n이 띄어쓰기로 되던걸 줄바꿈으로 변경 */}
      <p
        style={{ whiteSpace: "pre-line" }}
        className="rounded-lg bg-gray-50 p-4"
      >
        {todo.content ?? "내용 없음"}
      </p>
      <div className="flex gap-2">
        <Link
          href={`/todos/${id}/edit`}
          className="rounded-md bg-gray-100 px-4 py-2.5 text-gray-700"
        >
          수정
        </Link>
        <button
          onClick={handleDelete}
          disabled={deleting}
          className="bg-red-600"
        >
          삭제
        </button>
      </div>
    </div>
  );
}
