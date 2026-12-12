import type { NextConfig } from "next";

//프로젝트 생성시 reactCompiler를 사용한다고 체크함
//package.json의 dependencies 패키지 쓸거 추가하고 npm install이라고 치면됨
const nextConfig: NextConfig = {
  /* config options here */
  reactCompiler: true,

  /* tailwind 설치 */
  turbopack: {
    rules: {
      "*.css": {
        loaders: ["@tailwindcss/turbopack"],
      },
    },
  },
  /*
  Next 개발 서버(localhost:3000)로 들어오거나 나가는 것은 아래 rewrite(프록시)를 거쳐 /api/... 요청을 스프링 부트(localhost:8080)로 넘긴다.
  :path*는 /api/ 뒤의 나머지 경로(예: auth/login)이고 destination 뒤에 그대로 붙는다.
  스프링이 준 쿠키는 브라우저가 요청한 주소(localhost) 이름으로 저장되고, 다음에 localhost로 요청할 때 실려 간다.
  SameSite=Strict라서 지금 보고 있는 페이지도 localhost일 때만 실린다.
  만약 서버에서  응답쿠키 설정에 .domain(사이트 주소)를 넘겼으면 실제 브라우저에 와서 문제가 생기겠지만 없으므로 상관없다.
*/
  async rewrites() {
    //프록시
    return [
      {
        source: "/api/:path*",
        destination: "http://localhost:8080/api/:path*",
      },
    ];
  },
};

export default nextConfig;
