"use client"; //상태와 훅(use...), 이벤트, 브라우저 기능을 쓸때 넣어야 함

import { useState } from "react";
import type { SubmitEvent } from "react";
import { useRouter } from "next/navigation";
import { signup } from "@/api/auth";

export default function SignupPage() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [nickname, setNickname] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const router = useRouter();

  async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault();
    setLoading(true);
    setError("");
    try {
      await signup(email, password, nickname);
      alert("회원가입 완료. 로그인하세요.");
      router.back();
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="flex min-h-screen items-center justify-center">
      <form
        onSubmit={handleSubmit}
        className="flex w-full max-w-sm flex-col gap-3 rounded-lg bg-white p-8 shadow"
      >
        <h2 className="text-center">회원가입</h2>
        <input
          type="email"
          placeholder="이메일"
          value={email}
          onChange={(event) => setEmail(event.target.value)}
        />
        <input
          type="password"
          placeholder="비밀번호 (8~64자)"
          value={password}
          onChange={(event) => setPassword(event.target.value)}
        />
        <input
          placeholder="닉네임"
          value={nickname}
          onChange={(event) => setNickname(event.target.value)}
        />
        {/* 조건 && (참인 경우) , whiteSpace: "pre-line은 \n을 기본 띄어쓰기 한칸에서 줄바꿈으로 바꿈*/}
        {error !== "" && (
          <p style={{ color: "red", whiteSpace: "pre-line" }}>{error}</p>
        )}
        <button type="submit" disabled={loading}>
          회원가입
        </button>
      </form>
    </div>
  );
}
