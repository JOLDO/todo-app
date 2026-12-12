"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { deleteConversation, getConversations } from "@/api/chat";
import type { ConversationResponse } from "@/api/chat";
import { formatDateTime } from "@/util/formatDateTime";

export default function ConversationsPage() {
  const [conversations, setConversations] = useState<
    ConversationResponse[] | null
  >(null);
  const [error, setError] = useState("");

  useEffect(() => {
    async function load() {
      try {
        setConversations(await getConversations());
      } catch (e) {
        setError((e as Error).message);
      }
    }
    load();
  }, []); //처음 화면 올때만

  async function handleDelete(id: string) {
    try {
      await deleteConversation(id);
      setConversations((prev) => prev!.filter((c) => c.id !== id));
      alert("삭제했습니다.");
    } catch (e) {
      alert((e as Error).message);
    }
  }

  if (error !== "") {
    return <p>{error}</p>;
  }
  if (conversations === null) {
    return <p>불러오는 중...</p>;
  }
  if (conversations.length === 0) {
    return <p className="p-6 text-center">대화가 없습니다.</p>;
  }

  // 클래스네임
  // p-6: 사방 안쪽 여백 24px, text-center: 글자 가운데 정렬
  // divide-y: 줄마다 사이에 가로선, divide-gray-200: 그 선을 연한 회색으로
  // flex items-center gap-2: 가로로 놓고 세로 가운데 맞춤, 사이 간격 8px
  // py-2: 상하 안쪽 여백 8px, pr-2 pl-4: 오른쪽 8px 왼쪽 16px 안쪽 여백
  // flex-1: 남은 너비를 다 차지, min-w-0: 글자가 길어도 이 칸이 옆으로 밀려 커지지 않게(truncate가 동작하려면 필요)
  // block: 링크가 한 줄을 다 차지, truncate: 한 줄을 넘는 글자는 ...으로 자름, text-base: 글씨 16px
  // mt-0.5: 위 바깥 여백 2px, text-[13px]: 글씨 13px
  // bg-transparent: 배경 없음(글자만 있는 버튼), px-3: 좌우 안쪽 여백 12px, text-[#6750A4]: 보라 글자
  return (
    <ul className="divide-y divide-gray-200">
      {conversations.map((conversation) => (
        <li
          key={conversation.id}
          className="flex items-center gap-2 py-2 pr-2 pl-4"
        >
          <div className="min-w-0 flex-1">
            <Link
              href={`/chat?conversation=${conversation.id}`}
              replace
              className="block truncate text-base"
            >
              {conversation.title}
            </Link>
            <p className="mt-0.5 text-[13px]">
              {formatDateTime(conversation.updatedAt)}
            </p>
          </div>
          <button
            onClick={() => handleDelete(conversation.id)}
            className="bg-transparent px-3 text-[#6750A4]"
          >
            삭제
          </button>
        </li>
      ))}
    </ul>
  );
}
