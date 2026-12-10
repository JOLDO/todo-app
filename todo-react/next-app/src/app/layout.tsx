import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "할일", //탭에 보일 글자
};

//기본적 공용으로 지정할거 넣고 children(page나 아래 layout)으로 화면은 바디에 집어 넣음
//파일 경로에 맞게 "/"를 넣음, Next가 넘겨주는 { children }의 타입
export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="ko">
      {/* 연한 회색 배경, 진한 회색 글자 */}
      <body className="bg-gray-100 text-gray-900">{children}</body>
    </html>
  );
}
