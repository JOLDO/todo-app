"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import {
  deleteNotification,
  getNotifications,
  markAllRead,
  markRead,
} from "@/api/notification";
import type { NotificationResponse } from "@/api/notification";
import { formatDateTime } from "@/util/formatDateTime";

export default function NotificationsPage() {
  const [notifications, setNotifications] = useState<
    NotificationResponse[] | null
  >(null);
  const [error, setError] = useState("");
  const router = useRouter();

  useEffect(() => {
    async function load() {
      try {
        setNotifications(await getNotifications());
      } catch (e) {
        setError((e as Error).message);
      }
    }
    load();
  }, []);

  async function handleOpen(notification: NotificationResponse) {
    if (!notification.read) {
      //알림을 안읽었다면
      try {
        const updated = await markRead(notification.id);
        setNotifications((prev) =>
          prev!.map((n) => (n.id === updated.id ? updated : n)),
        );
      } catch (e) {
        alert((e as Error).message);
      }
    }
    if (notification.todoId !== null) {
      router.push(`/todos/${notification.todoId}`);
    }
  }

  async function handleMarkAllRead() {
    try {
      await markAllRead();
      setNotifications((prev) => prev!.map((n) => ({ ...n, read: true }))); //notifications가 null이 될수도 있기 때문에 prev!로 null이 아니라고 해줌
    } catch (e) {
      alert((e as Error).message);
    }
  }

  async function handleDelete(id: number) {
    try {
      await deleteNotification(id);
      setNotifications((prev) => prev!.filter((n) => n.id !== id));
    } catch (e) {
      alert((e as Error).message);
    }
  }

  if (error !== "") {
    return <p>{error}</p>;
  }
  if (notifications === null) {
    return <p>불러오는 중...</p>;
  }

  // 클래스네임
  // opacity-60: 60%만 보이게 흐리게(읽은 알림), text-left: 글자 왼쪽 정렬 (기본 파란 버튼 모양을 글자처럼 바꿈)
  // text-base: 글자 16px
  // justify-end: 오른쪽 끝으로 붙임, bg-transparent: 배경 없음(글자만 있는 버튼), px-3: 좌우 안쪽 여백 12px, text-[#6750A4]: 보라 글자
  // p-6: 사방 안쪽 여백 24px, text-center: 글자 가운데 정렬
  // divide-y: 줄마다 사이에 가로선, divide-gray-200: 그 선을 연한 회색으로
  // py-2: 상하 안쪽 여백 8px, pr-2 pl-4: 오른쪽 8px 왼쪽 16px 안쪽 여백
  // mt-0.5: 위 바깥 여백 2px, text-sm: 글씨 14px, text-xs: 글씨 12px
  return (
    <>
      <div className="flex justify-end">
        <button
          onClick={handleMarkAllRead}
          className="bg-transparent px-3 text-[#6750A4]"
        >
          모두 읽음
        </button>
      </div>
      {notifications.length === 0 && (
        <p className="p-6 text-center">알림이 없습니다.</p>
      )}
      <ul className="divide-y divide-gray-200">
        {notifications.map((notification) => (
          <li
            key={notification.id}
            className={`flex items-center gap-2 py-2 pr-2 pl-4 ${notification.read ? "opacity-60" : ""}`}
          >
            <div className="flex-1">
              <button
                onClick={() => handleOpen(notification)}
                className={`bg-transparent p-0 text-left text-base text-gray-900 ${notification.read ? "font-normal" : "font-bold"}`}
              >
                {notification.title}
              </button>
              <p style={{ whiteSpace: "pre-line" }} className="mt-0.5 text-sm">
                {notification.message}
              </p>
              <p className="mt-0.5 text-xs">
                {formatDateTime(notification.sentAt)}
              </p>
            </div>
            <button
              onClick={() => handleDelete(notification.id)}
              className="bg-transparent px-3 text-[#6750A4]"
            >
              삭제
            </button>
          </li>
        ))}
      </ul>
    </>
  );
}
