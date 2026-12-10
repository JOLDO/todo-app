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
  return (
    <>
      <div className="mb-4 flex items-center justify-between">
        <h2>알림</h2>
        <button
          onClick={handleMarkAllRead}
          className="bg-gray-100 text-gray-700"
        >
          모두 읽음
        </button>
      </div>
      {notifications.length === 0 && (
        <p className="text-gray-500">알림이 없습니다.</p>
      )}
      <ul className="flex flex-col gap-2">
        {notifications.map((notification) => (
          <li
            key={notification.id}
            className={`flex items-start gap-3 rounded-lg border border-gray-200 p-4 ${notification.read ? "opacity-60" : ""}`}
          >
            <div className="flex-1">
              <button
                onClick={() => handleOpen(notification)}
                className={`bg-transparent p-0 text-left text-base text-gray-900 ${notification.read ? "font-normal" : "font-bold"}`}
              >
                {notification.title}
              </button>
              <p
                style={{ whiteSpace: "pre-line" }}
                className="text-sm text-gray-500"
              >
                {`${notification.message}\n${formatDateTime(notification.sentAt)}`}
              </p>
            </div>
            <button
              onClick={() => handleDelete(notification.id)}
              className="bg-red-600"
            >
              삭제
            </button>
          </li>
        ))}
      </ul>
    </>
  );
}
