import { api } from "./client";

export type TodoResponse = {
  id: number;
  title: string;
  content: string | null;
  startAt: string;
  endAt: string;
  priority: number;
  remindMinutesBefore: number | null;
  remindAt: string | null;
  completed: boolean;
  source: string;
  createdAt: string;
  updatedAt: string;
};

export type TodoRequest = {
  title: string;
  content: string | null;
  startAt: string | null;
  endAt: string | null;
  priority: number;
  remindMinutesBefore: number | null;
};

export type PriorityCount = {
  priority: number;
  total: number;
  completed: number;
};

export type TodoStatsResponse = {
  total: number;
  completed: number;
  completionRate: number;
  byPriority: PriorityCount[];
};

export async function getTodos() {
  return await api<TodoResponse[]>("GET", "/api/todos");
}

export async function getTodo(id: number) {
  return await api<TodoResponse>("GET", `/api/todos/${id}`);
}

export async function createTodo(request: TodoRequest) {
  return await api<TodoResponse>("POST", "/api/todos", request);
}

export async function updateTodo(id: number, request: TodoRequest) {
  return await api<TodoResponse>("PUT", `/api/todos/${id}`, request);
}

export async function deleteTodo(id: number) {
  await api<void>("DELETE", `/api/todos/${id}`);
}

export async function complete(id: number) {
  return await api<TodoResponse>("PATCH", `/api/todos/${id}/complete`);
}

export async function incomplete(id: number) {
  return await api<TodoResponse>("PATCH", `/api/todos/${id}/incomplete`);
}

export async function getStats() {
  return await api<TodoStatsResponse>("GET", "/api/todos/stats");
}
