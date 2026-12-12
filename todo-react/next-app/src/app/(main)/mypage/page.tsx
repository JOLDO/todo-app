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

  // 클래스네임
  // flex flex-col: 세로로 쌓음, gap-2: 사이 간격 8px
  // text-lg: 글씨 18px, mt-1: 위 바깥 여백 4px, text-sm: 글씨 14px
  // mt-4: 위 바깥 여백 16px, rounded-full: 알약 모양, border border-[#79747E]: 회색 테두리(테두리만 있는 버튼)
  // py-2.5: 상하 안쪽 여백 10px, text-center: 글자 가운데 정렬, font-medium: 약간 굵게, text-[#6750A4]: 보라 글자
  // mt-6: 위 바깥 여백 24px, mt-8: 위 바깥 여백 32px
  // self-center: flex-col 부모 안에서 자식은 원래 가로로 꽉 늘어나는데, 이 자식만 안 늘리고 글자 크기만큼만 잡아 가로 가운데에 놓음, bg-transparent: 배경 없음(글자만 있는 버튼), px-3: 좌우 안쪽 여백 12px
  return (
    <div className="flex flex-col">
      <section className="flex flex-col">
        <h2 className="text-lg">{user.email}</h2>
        <p className="mt-1 text-sm">가입일 {formatDateTime(user.createdAt)}</p>
        <Link
          href="/mypage/stats"
          className="mt-4 rounded-full border border-[#79747E] py-2.5 text-center text-sm font-medium text-[#6750A4]"
        >
          통계 보기
        </Link>
      </section>

      <section className="mt-6 flex flex-col gap-2">
        <input
          placeholder="닉네임"
          value={nickname}
          onChange={(event) => setNickname(event.target.value)}
        />
        <button onClick={handleNickname} disabled={loading}>
          닉네임 저장
        </button>
      </section>

      <section className="mt-8 flex flex-col gap-2">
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

      <section className="mt-8 flex flex-col gap-2">
        <input
          type="password"
          placeholder="비밀번호"
          value={withdrawPassword}
          onChange={(event) => setWithdrawPassword(event.target.value)}
        />
        <button
          onClick={handleWithdraw}
          disabled={loading}
          className="self-center bg-transparent px-3 text-[#6750A4]"
        >
          회원 탈퇴
        </button>
      </section>
    </div>
  );
}
