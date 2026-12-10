import { api, setAccessToken } from "./client";
import type { UserResponse } from "./auth";

export async function getMe() {
  return await api<UserResponse>("GET", "/api/users/me");
}

export async function updateNickname(nickname: string) {
  return await api<UserResponse>("PATCH", "/api/users/me", { nickname });
}

export async function changePassword(
  currentPassword: string,
  newPassword: string,
) {
  await api<void>("PATCH", "/api/users/me/password", {
    currentPassword,
    newPassword,
  });
  setAccessToken(null);
}

export async function withdraw(password: string) {
  await api<void>("DELETE", "/api/users/me", { password });
  setAccessToken(null);
}
