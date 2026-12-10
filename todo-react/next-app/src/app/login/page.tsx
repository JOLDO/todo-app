"use client"; //상태와 훅(use...), 이벤트, 브라우저 기능을 쓸때 넣어야 함

import { useState } from "react";
import type { SubmitEvent } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { login } from "@/api/auth";
import { registerPush } from "@/api/device";

export default function LoginPage() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const router = useRouter();

  //SubmitEvent<HTMLFormElement>이기 때문에 아래 화면의 <form> </form> 태그에서 사용할 함수
  //event는 onSubmit으로 등록했기 때문에 submit 버튼을 클릭하면 이 함수가 작동함
  async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault(); //onSubmit의 기본 동작을 막음
    setLoading(true);
    setError("");
    try {
      await login(email, password); //auth.tsx 파일의 login을 사용
      registerPush(); //로그인 시 권한 묻고 FCM등록
      router.replace("/todos"); //성공하면 화면으로 이동
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setLoading(false);
    }
  }

  //onChange={(event) => setEmail(event.target.value)}은
  //해당 input의 값이 변할때  event.target.value(해당 이벤트가 일어나는 input의 value)를
  //useState의 email에 넣는다
  //<Link href="/signup"></Link>는 누르면 새로고침 없이 signup경로로 이동함
  // 클래스네임
  // max-w-sm: 최대 너비 384px, w-full: 그 안에서 가로 꽉 채움, flex-col gap-3: 세로로 쌓고 사이 간격 12px
  // rounded-lg: 둥근 모서리(8px), shadow: 박스 아래 그림자, text-center: 글자 가운데 정렬
  return (
    <div className="flex min-h-screen items-center justify-center">
      <form
        onSubmit={handleSubmit}
        className="flex w-full max-w-sm flex-col gap-3 rounded-lg bg-white p-8 shadow"
      >
        <h2 className="text-center">로그인</h2>
        <input
          type="email"
          placeholder="이메일"
          value={email}
          onChange={(event) => setEmail(event.target.value)}
        />
        <input
          type="password"
          placeholder="비밀번호"
          value={password}
          onChange={(event) => setPassword(event.target.value)}
        />
        {/* 조건 && (참인 경우) , whiteSpace: "pre-line은 \n을 기본 띄어쓰기 한칸에서 줄바꿈으로 바꿈*/}
        {error !== "" && (
          <p style={{ color: "red", whiteSpace: "pre-line" }}>{error}</p>
        )}
        <button type="submit" disabled={loading}>
          로그인
        </button>
        <Link href="/signup" className="text-center text-sm text-blue-600">
          회원가입
        </Link>
      </form>
    </div>
  );
}
