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

  // 클래스네임
  // flex flex-col gap-1: 세로로 쌓고 사이 간격 4px
  // text-[22px]: 글씨 22px(h2 기본 24px을 덮음)
  // rounded-full: 알약 모양, bg-[#6750A4]: 보라 배경, py-2.5: 상하 안쪽 여백 10px
  // text-center: 글자 가운데 정렬, font-medium: 약간 굵게, text-white: 흰 글자
  return (
    <div className="flex flex-col gap-1">
      <h2 className="text-[22px]">{todo.title}</h2>
      <p className="mt-1 text-sm">
        {formatDateTime(todo.startAt)} ~ {formatDateTime(todo.endAt)}
      </p>
      <p className="text-sm">중요도 {todo.priority}</p>
      <p className="text-sm">
        {todo.remindMinutesBefore === null
          ? "알람 없음"
          : `${todo.remindMinutesBefore}분 전 알람`}
      </p>
      <p className="text-sm">{todo.completed ? "완료" : "미완료"}</p>
      <p className="text-sm">
        {todo.source === "AI" ? "챗봇이 작성" : "직접 작성"}
      </p>
      {/* whiteSpace: "pre-line"은 \n이 띄어쓰기로 되던걸 줄바꿈으로 변경 */}
      <p style={{ whiteSpace: "pre-line" }} className="mt-3 text-base">
        {todo.content ?? "내용 없음"}
      </p>
      <div className="mt-5 flex flex-col gap-2">
        <Link
          href={`/todos/${id}/edit`}
          className="rounded-full bg-[#6750A4] py-2.5 text-center text-sm font-medium text-white"
        >
          수정
        </Link>
        <button onClick={handleDelete} disabled={deleting}>
          삭제
        </button>
      </div>
    </div>
  );
}
