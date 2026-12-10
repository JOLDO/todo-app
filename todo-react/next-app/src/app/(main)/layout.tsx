"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { isLoggedIn, refreshAccessToken } from "@/api/client";
import { logout } from "@/api/auth";
import { unregisterPush } from "@/api/device";
import { listenPush } from "@/firebase";
import { getUnreadCount } from "@/api/notification";

const tabs = [
  { key: "todos", href: "/todos", label: "할일" },
  { key: "chat", href: "/chat", label: "챗봇" },
  { key: "notifications", href: "/notifications", label: "알림" },
  { key: "mypage", href: "/mypage", label: "내 정보" },
];

export default function MainLayout({ children }: LayoutProps<"/">) {
  const pathname = usePathname(); //주소가 http://localhost:3000/chat이면 pathname = "/chat"
  const router = useRouter();
  const [loggedIn, setLoggedIn] = useState(isLoggedIn());
  const [unreadCount, setUnreadCount] = useState(0);

  /*
  useEffect(() => {...}, [loggedIn, router])  처음 한 번 + 목록 값이 바뀔 때마다
  useEffect(() => {...}, [])  처음 한 번만 (빈 목록이라 바뀔 값이 없음)
  useEffect(() => {...})  화면을 다시 그릴 때마다 매번
  */
  //화면을 그린 후 처음 무조건 한번 실행
  useEffect(() => {
    if (loggedIn) {
      return;
    }
    async function tryRefresh() {
      if (await refreshAccessToken()) {
        //리프레시 했을때 성공하면 로그인상태로
        setLoggedIn(true);
      } else {
        router.replace("/login");
      }
    }
    tryRefresh();
    //탭끼리 이동할 때는 layout이 그대로라 다시 실행 안 함(처음에 한번은 들어가니깐 새로고침이나 로그인해서 main쪽으로 처음 넘어오면 실행됨)
    //두가지중 변경점이 있을때 다시 진입함, 근데 router는 바뀌질 않는데
    //적은 이유는 이 컴포넌트안의 값은 목록으로 적어야 하기 때문
  }, [loggedIn, router]);

  useEffect(() => {
    if (!loggedIn) {
      return;
    }
    async function load() {
      try {
        setUnreadCount(await getUnreadCount());
      } catch {}
    }
    load();
  }, [loggedIn, pathname]); //주소나 로그인 상태가 바뀌면 한번더 진행

  useEffect(() => {
    if (!loggedIn) {
      return;
    }
    return listenPush(async () => {
      try {
        setUnreadCount(await getUnreadCount()); //안읽은 알림 읽는 함수로 unreadCount을 계산해 알림탭에 안읽은 수 표시
      } catch {}
    });
  }, [loggedIn]);

  async function handleLogout() {
    await unregisterPush(); //로그아웃 시 FCM등록 해제
    try {
      await logout();
    } catch {
    } finally {
      router.replace("/login");
    }
  }

  //여기서 children을 넣는 화면을 그리면 todos의 화면을 그리면서 todos의 useEffect가 돌기때문에 401이 나온다.
  if (!loggedIn) {
    return null;
  }

  //헤더는 위쪽에 뷰를 넣어놓는곳, children은 화면이 들어가는 위치이고,
  //(main)폴더에 넣은 이유는 경로에 main이라는 글자가 안들어가게 하려고(레이아웃은 함께 써야해서)
  return (
    //태그마다 클래스네임 추가
    // flex: 가로로 배치, flex-col: 세로로 배치치, justify-*: 줄세운 방향, items-*: 줄세운 직각 방향
    // flex-1: flex를 사용한 태그 안에서만 사용 가능하고 남은 여백을 가득 채우거나, 여러개에 같이 쓰면 똑같은 크기로 나눠 배치
    // min-h-screen: 박스의 최소 높이를 화면 높이로 지정해서 리스트가 적어도 화면 끝까지 채우는 기능
    // mx-auto: 좌우 여백 자동으로 하는데, 좌우 최대를 정해 놓으면 거기에 맞게 생겼다가 없앨수 있음
    // border: border-t(위쪽 테두리)처럼 r,l,b이렇게 우좌밑을 지정하여 그릴수 있고 border만 하면 사방을 다그림
    //         border-t-2는 위쪽 테두리에 2px선두께로 그림
    // sticky: 박스 안에 그대로 있으면서 스크롤해도 위치가 고정되도록(bottom-0과 같이 쓰면 가장 아래쪽에 고정 시킬수 있음)
    // max-w-5xl: 최대 너비 1024px
    <div className="mx-auto flex min-h-screen max-w-5xl flex-col bg-white">
      <header className="flex justify-end border-b border-gray-200 px-6 py-3">
        <button onClick={handleLogout} className="bg-gray-100 text-gray-700">
          로그아웃
        </button>
      </header>
      <main className="flex-1 p-6">{children}</main>
      <nav className="sticky bottom-0 flex border-t border-gray-200 bg-white">
        {tabs.map((tab) => (
          <Link
            key={tab.key}
            href={tab.href}
            className={`flex-1 py-4 text-center text-base ${
              pathname.startsWith(tab.href)
                ? "font-bold text-blue-600"
                : "text-gray-500"
            }`}
          >
            {tab.label}
            {/* 탭의 key가 notification이고 안읽은갯수가 0보다 클때 노티 탭에 글자를 적는다. */}
            {tab.key === "notifications" &&
              unreadCount > 0 &&
              ` (${unreadCount})`}
          </Link>
        ))}
      </nav>
    </div>
  );
}
