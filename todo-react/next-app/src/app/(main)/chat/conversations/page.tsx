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
    return <p>대화가 없습니다.</p>;
  }

  return (
    <ul className="flex flex-col gap-2">
      {conversations.map((conversation) => (
        <li
          key={conversation.id}
          className="flex items-center gap-3 rounded-lg border border-gray-200 p-4"
        >
          <div className="flex-1">
            <Link
              href={`/chat?conversation=${conversation.id}`}
              replace
              className="font-medium"
            >
              {conversation.title}
            </Link>
            <p className="text-sm text-gray-500">
              {formatDateTime(conversation.updatedAt)}
            </p>
          </div>
          <button
            onClick={() => handleDelete(conversation.id)}
            className="bg-red-600"
          >
            삭제
          </button>
        </li>
      ))}
    </ul>
  );
}
