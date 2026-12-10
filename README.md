# todo-app

할일 관리 + AI 챗봇 앱. 서버 하나에 클라이언트 3개(Android Kotlin, Flutter, Next.js 웹)가 같은 기능으로 붙어 있습니다.

## 기능

### 할일
- 할일 작성·조회·수정·삭제, 완료 체크
- 시작/끝 시간, 중요도(1~5), 시작 몇 분 전 알람
- 완료율·중요도별 통계

### 푸시 알림 (FCM)
- 할일 시작 전 알람을 FCM 푸시 알림으로 발송 (Android, Flutter, 웹)
- 알림을 누르면 해당 할일 상세로 이동, 읽음 처리
- 알림 기록 목록, 안 읽은 개수 배지

### AI 챗봇
- 말로 할일을 만들고, 찾고, 고치고, 완료 처리 (Tool Use)
- 삭제처럼 되돌릴 수 없는 작업은 사용자가 확인 버튼을 눌러야 실행
- RAG: 내 할일을 임베딩해서 키워드 + 벡터 하이브리드 검색으로 찾아 답변
- MCP: 외부 날씨 MCP 서버를 연결해 일정 잡을 때 날씨 확인
- 답변을 실시간 스트리밍(SSE)으로 표시, 대화 목록 저장
- 요청 횟수 제한, 도구 호출 감사 로그(호출 횟수 한도, 성공·실패 DB 기록)

### 계정
- 회원가입·로그인 (JWT, 리프레시 토큰 자동 갱신으로 로그인 유지)
- 닉네임·비밀번호 변경, 회원 탈퇴

### 키오스크 모드 (Android, Flutter)
- 기기 소유자(Device Owner) 권한으로 앱 화면 고정
- 시스템 바(상태 바·내비게이션 바) 숨김 설정

## 기술 스택

| 구분 | 사용 |
|---|---|
| 서버 | Spring Boot 4.2, Java 25, MariaDB |
| AI | Spring AI, Claude(대화), Ollama bge-m3(임베딩), MariaDB 벡터 저장소, MCP 클라이언트 |
| Android | Kotlin, XML |
| Flutter | Dart |
| 웹 | Next.js 16, React, Tailwind CSS |
| 푸시 알림 | Firebase Cloud Messaging |

## 폴더

| 폴더 | 내용 |
|---|---|
| `todo-server` | Spring Boot 서버 |
| `todo-kotlin` | Android 앱 (Kotlin XML) |
| `todo-flutter` | Flutter 앱 |
| `todo-react/next-app` | 웹 (Next.js) |
