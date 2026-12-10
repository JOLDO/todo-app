import { api } from "./client";

export type NotificationResponse = {
  id: number;
  todoId: number | null;
  title: string;
  message: string;
  remindAt: string;
  read: boolean;
  sentAt: string;
};

export async function getNotifications() {
  return await api<NotificationResponse[]>("GET", "/api/notifications?size=100");
}

export async function getUnreadCount() {
  const response = await api<{ count: number }>(
    "GET",
    "/api/notifications/unread-count",
  );
  return response.count;
}

export async function markRead(id: number) {
  return await api<NotificationResponse>(
    "PATCH",
    `/api/notifications/${id}/read`,
  );
}

export async function markAllRead() {
  await api<void>("PATCH", "/api/notifications/read-all");
}

export async function deleteNotification(id: number) {
  await api<void>("DELETE", `/api/notifications/${id}`);
}
