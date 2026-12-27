#!/usr/bin/env bash
# JDK·Node를 호스트에 설치하지 않고 컨테이너에서 빠른 검사를 돌린다 (CLAUDE.md "로컬 검사"와 같은 범위)
#   백엔드: ./gradlew build (포맷·lint·테스트, DB 테스트 제외)
#   프론트: npm ci 뒤 npm run check (포맷·lint·타입·색·문구 검사·단위 테스트)
# 사용법: demo/check.sh [backend|frontend|all] (기본 all). 저장소 어디서 불러도 된다
# Gradle·npm 내려받기 캐시는 ~/.cache/moa-tools에 두어 두 번째부터 빠르다. 컨테이너는 호스트 사용자로 돌아 만든 파일의 주인이 바뀌지 않는다
set -euo pipefail

root=$(cd "$(dirname "$0")/.." && pwd)
cache=${MOA_TOOLS_CACHE:-$HOME/.cache/moa-tools}
target=${1:-all}
mkdir -p "$cache/gradle" "$cache/npm" "$cache/home"

run() {
	docker run --rm \
		--user "$(id -u):$(id -g)" \
		-e HOME=/tools/home \
		-v "$cache":/tools \
		-v "$root":/work \
		"$@"
}

backend() {
	echo "== 백엔드: ./gradlew build"
	run -e GRADLE_USER_HOME=/tools/gradle -w /work/backend eclipse-temurin:21-jdk \
		./gradlew --no-daemon --console=plain build
}

frontend() {
	echo "== 프론트: npm ci && npm run check"
	run -e npm_config_cache=/tools/npm -e NEXT_TELEMETRY_DISABLED=1 -w /work/frontend node:22-bookworm-slim \
		sh -c "npm ci --ignore-scripts && npm run check"
}

case "$target" in
	backend) backend ;;
	frontend) frontend ;;
	all) backend && frontend ;;
	*)
		echo "사용법: $0 [backend|frontend|all]" >&2
		exit 2
		;;
esac
