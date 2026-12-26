# 시연용 백엔드 이미지. 빌드 문맥은 backend/ 이다 (demo/compose.yaml)
# 제외 목록은 옆의 backend.Dockerfile.dockerignore 를 쓴다 (.env* 는 이미지에 들어가지 않는다)
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY gradlew settings.gradle build.gradle gradle.properties ./
COPY gradle gradle
RUN chmod +x gradlew && ./gradlew --no-daemon --version
COPY config config
COPY src src
RUN --mount=type=cache,target=/root/.gradle ./gradlew --no-daemon bootJar -x test \
    && cp build/libs/*-SNAPSHOT.jar /src/app.jar

FROM eclipse-temurin:21-jre
WORKDIR /app
# 숏폼 영상 압축에 ffmpeg·ffprobe를 쓴다 (specs/015-game-shortform research R1)
RUN apt-get update && apt-get install -y --no-install-recommends ffmpeg && rm -rf /var/lib/apt/lists/*
# 볼륨을 붙일 폴더를 미리 만들어 둔다. 새 볼륨은 이 폴더의 주인(moa)을 물려받는다
RUN useradd --system --create-home moa && mkdir -p /app/data/rich-text-images /app/data/shortforms && chown -R moa /app
COPY --from=build /src/app.jar /app/app.jar
USER moa
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
