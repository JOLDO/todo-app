# 멀티스테이지: 빌드(JDK + Gradle)와 실행(JRE만)을 분리 → 실행 이미지에 소스/빌드 도구가 없어 작고 안전
# 주의: Dockerfile은 줄 끝 주석이 안 됨(명령의 일부로 읽힘) → 주석은 항상 명령 윗줄에

# ───── 1단계: 빌드용 (jar 파일 만들기) ─────
# Java 25 JDK(컴파일 도구 포함)가 깔린 리눅스에서 시작, 이 단계 이름은 build
FROM eclipse-temurin:25-jdk AS build
# 리눅스에 작업 폴더를 /workspace로 (없으면 만들고 들어감, cd와 같음)
WORKDIR /workspace

# 라이브러리 먼저 받아 두기: 소스만 바뀌면 이 단계는 지난번 결과를 재사용해서 빨라짐
# 내 폴더의 Gradle 파일들과 gradle 폴더(wrapper)를 이미지 안 /workspace로 복사
# Gradle을 실행하는 데 필요한 파일만 넣음
# 앞의 3개 폴더를 ./(현재위치 =  /workspace)로 옮김
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
# chmod +x: gradlew에 실행 권한 / --no-daemon: 백그라운드 Gradle 안 띄움(한 번 쓰고 끝이라)
# -q: 로그 에러만 나오게 / dependencies: 라이브러리만 다운로드 / > /dev/null: 출력 버림
RUN chmod +x gradlew && ./gradlew --no-daemon -q dependencies > /dev/null

# 소스 코드 복사 todo-server/src에서 /workspace/src로 복사
COPY src src
# bootJar: 실행 가능한 jar 하나로 묶기 / -x test: 테스트는 건너뜀(CI에서 따로 함)
# cp: 만들어진 jar를 app.jar라는 이름으로 복사
RUN ./gradlew --no-daemon -q bootJar -x test && cp build/libs/*-SNAPSHOT.jar app.jar


# ───── 2단계: 실행용 (jar만 들고 실행) ─────
# 실행만 하는 Java 25 JRE에서 새로 시작 (1단계의 JDK, Gradle, 소스는 안 가져옴 → 작고 안전)
FROM eclipse-temurin:25-jre
# 작업 폴더 /app
WORKDIR /app
# 컨테이너 시간대를 한국으로
ENV TZ=Asia/Seoul

# 관리자(root)가 아닌 일반 사용자 app 만들기 (서버가 뚫려도 할 수 있는 게 적게)
# groupadd --system app(app이라는 "그룹"을 만듦)
# useradd  --system --gid app app(app이라는 "사용자"를 만들고, app 그룹에 넣음)
# - --system: 사람이 로그인하는 계정이 아니라 프로그램 실행용 계정으로 만들어요(홈 폴더, 비밀번호 없음).
# - --gid app: 이 사용자가 속할 그룹이 app
# - 마지막 app: 만들 사용자 이름
RUN groupadd --system app && useradd --system --gid app app
# 1단계(build)에서 만든 app.jar만 가져오기
COPY --from=build /workspace/app.jar app.jar
# 이후 실행은 app 사용자로
USER app

# 이 컨테이너는 8080 포트를 쓴다고 표시
EXPOSE 8080
# 컨테이너가 켜질 때 실행할 명령: java(자바로 실행), -jar /app/app.jar(1단계에서 만들어 가져온 jar 파일을 실행=서버켜짐)
# -XX:MaxRAMPercentage=75: 컨테이너 메모리의 75%까지 Java가 쓰게
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
