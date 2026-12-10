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
  Next 개발 서버(localhost:3000)로 들어온 /api/... 요청을 스프링 부트(172.30.1.75:8080)로 넘긴다.
  :path*는 /api/ 뒤의 나머지 경로(예: auth/login)이고 destination 뒤에 그대로 붙는다.
  스프링이 리프레시 쿠키에 SameSite=Strict를 붙이는데, 같은 사이트인지는 주소로만(포트 무관) 판단하므로
  브라우저가 localhost:3000에 요청하고 그 요청이 http://172.30.1.75:8080에 전달되어야 응답으로 쿠키가 실린다.
*/
  async rewrites() {
    //프록시
    return [
      {
        source: "/api/:path*",
        destination: "http://172.30.1.75:8080/api/:path*",
      },
    ];
  },
};

export default nextConfig;
