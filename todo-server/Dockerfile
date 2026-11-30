# 멀티스테이지: 빌드(JDK + Gradle)와 실행(JRE만)을 분리 → 실행 이미지에 소스/빌드 도구가 없어 작고 안전
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

# 의존성 먼저 받아 두기: 소스만 바뀌면 이 레이어는 캐시 재사용
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
RUN chmod +x gradlew && ./gradlew --no-daemon -q dependencies > /dev/null

COPY src src
RUN ./gradlew --no-daemon -q bootJar -x test && cp build/libs/*-SNAPSHOT.jar app.jar


FROM eclipse-temurin:25-jre
WORKDIR /app
ENV TZ=Asia/Seoul

# root가 아닌 사용자로 실행
RUN groupadd --system app && useradd --system --gid app app
COPY --from=build /workspace/app.jar app.jar
USER app

EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
