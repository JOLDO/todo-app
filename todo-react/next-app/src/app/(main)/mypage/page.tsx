"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import type { UserResponse } from "@/api/auth";
import { changePassword, getMe, updateNickname, withdraw } from "@/api/user";
import { formatDateTime } from "@/util/formatDateTime";

export default function MyPage() {
  const [user, setUser] = useState<UserResponse | null>(null);
  const [error, setError] = useState("");
  const [nickname, setNickname] = useState("");
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [withdrawPassword, setWithdrawPassword] = useState("");
  const [loading, setLoading] = useState(false);
  const router = useRouter();

  useEffect(() => {
    async function load() {
      try {
        const me = await getMe();
        setUser(me);
        setNickname(me.nickname);
      } catch (e) {
        setError((e as Error).message);
      }
    }
    load();
  }, []);

  async function handleNickname() {
    setLoading(true);
    try {
      setUser(await updateNickname(nickname));
      alert("닉네임을 변경했습니다.");
    } catch (e) {
      alert((e as Error).message);
    } finally {
      setLoading(false);
    }
  }

  async function handlePassword() {
    setLoading(true);
    try {
      await changePassword(currentPassword, newPassword);
      alert("비밀번호를 변경했습니다. 다시 로그인하세요.");
      router.replace("/login");
    } catch (e) {
      alert((e as Error).message);
      setLoading(false);
    }
  }

  async function handleWithdraw() {
    if (
      !confirm(
        "할일, 대화, 알림이 모두 삭제되고 되돌릴 수 없습니다.\n탈퇴할까요?",
      )
    ) {
      return;
    }
    setLoading(true);
    try {
      await withdraw(withdrawPassword);
      alert("탈퇴했습니다.");
      router.replace("/login");
    } catch (e) {
      alert((e as Error).message);
      setLoading(false);
    }
  }

  if (error !== "") {
    return <p>{error}</p>;
  }
  if (user === null) {
    return <p>불러오는 중...</p>;
  }

  return (
    <div className="flex flex-col gap-6">
      <section>
        <h2>{user.email}</h2>
        <p className="text-gray-500">가입일 {formatDateTime(user.createdAt)}</p>
        <Link href="/mypage/stats" className="text-blue-600">
          통계 보기
        </Link>
      </section>

      <section className="flex flex-col gap-2 rounded-lg border border-gray-200 p-4">
        <h3 className="font-bold">닉네임</h3>
        <input
          placeholder="닉네임"
          value={nickname}
          onChange={(event) => setNickname(event.target.value)}
        />
        <button onClick={handleNickname} disabled={loading}>
          닉네임 저장
        </button>
      </section>

      <section className="flex flex-col gap-2 rounded-lg border border-gray-200 p-4">
        <h3 className="font-bold">비밀번호 변경</h3>
        <input
          type="password"
          placeholder="현재 비밀번호"
          value={currentPassword}
          onChange={(event) => setCurrentPassword(event.target.value)}
        />
        <input
          type="password"
          placeholder="새 비밀번호 (8~64자)"
          value={newPassword}
          onChange={(event) => setNewPassword(event.target.value)}
        />
        <button onClick={handlePassword} disabled={loading}>
          비밀번호 변경
        </button>
      </section>

      <section className="flex flex-col gap-2 rounded-lg border border-gray-200 p-4">
        <h3 className="font-bold">회원 탈퇴</h3>
        <input
          type="password"
          placeholder="비밀번호"
          value={withdrawPassword}
          onChange={(event) => setWithdrawPassword(event.target.value)}
        />
        <button
          onClick={handleWithdraw}
          disabled={loading}
          className="bg-red-600"
        >
          회원 탈퇴
        </button>
      </section>
    </div>
  );
}
