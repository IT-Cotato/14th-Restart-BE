# 실행 전용 이미지. Gradle 빌드는 CI 러너(또는 로컬)에서 먼저 하고, 여기서는 bootJar 만 복사한다.
#   ./gradlew clean bootJar && docker build -t restart-api .
# 실행 시 SPRING_PROFILES_ACTIVE=prod 와 DB_URL 등 환경 변수를 넘긴다 (application-prod.yaml 참고).
FROM eclipse-temurin:25-jre

WORKDIR /app

RUN groupadd --system app && useradd --system --gid app app

# build.gradle 에서 plain jar 생성을 꺼 두어 build/libs 에는 실행 가능한 jar 하나만 있다
COPY --chown=app:app build/libs/*.jar app.jar

USER app

EXPOSE 8080

ENV SPRING_PROFILES_ACTIVE=prod

# 컨테이너 메모리 한도에 맞춰 힙을 잡는다
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
