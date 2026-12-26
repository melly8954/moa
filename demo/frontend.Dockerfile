# 시연용 프론트 이미지. 빌드 문맥은 frontend/ 이다 (demo/compose.yaml)
# 제외 목록은 옆의 frontend.Dockerfile.dockerignore 를 쓴다 (.env* 는 이미지에 들어가지 않는다)
FROM node:22-bookworm-slim AS build
WORKDIR /app
ENV NEXT_TELEMETRY_DISABLED=1
COPY package.json package-lock.json ./
# prepare(git hook 켜기)는 컨테이너에서 필요 없다
RUN --mount=type=cache,target=/root/.npm npm ci --ignore-scripts
COPY . .
RUN npm run build && npm prune --omit=dev --ignore-scripts

FROM node:22-bookworm-slim
WORKDIR /app
ENV NODE_ENV=production NEXT_TELEMETRY_DISABLED=1 PORT=3000 HOSTNAME=0.0.0.0
COPY --from=build --chown=node /app /app
USER node
EXPOSE 3000
CMD ["npx", "next", "start", "-H", "0.0.0.0", "-p", "3000"]
