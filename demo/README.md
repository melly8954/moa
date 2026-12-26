# 시연 환경 (Docker)

지금 브랜치의 소스로 DB(MariaDB) + 백엔드 + 프론트를 한 번에 띄운다. 개발용 `backend/compose.yaml`(프로젝트 `moa`, 볼륨 `moa_mariadb-data`)과는 프로젝트 이름(`moa-demo`)과 볼륨이 달라 서로 섞이지 않는다.

백엔드는 local 프로필로 뜬다. Flyway가 마이그레이션과 시험 계정(`admin`, `user`)을 넣고, docker compose 자동 실행은 끈다.

## 처음 한 번

따로 준비할 것은 없다. JDK와 Node도 호스트에 없어도 된다(이미지 안에서 빌드한다).

백엔드의 `JWT_SECRET`은 시연 전용 기본값을 쓴다(`compose.yaml`). 다른 값을 쓰려면 띄울 때 `DEMO_JWT_SECRET`(32바이트 이상)을 준다. `backend/.env.local`의 다른 값(메일, 소셜 로그인 등)은 있으면 함께 읽는다.

docker 그룹에 막 넣은 계정이라 `permission denied ... docker.sock`이 나면, 다시 로그인하거나 명령을 `sg docker -c "<명령>"`으로 감싼다.

## 명령

저장소 루트에서 실행한다.

```bash
# 띄우기 (소스를 바꿨으면 --build로 다시 만든다)
docker compose -f demo/compose.yaml up -d --build

# 상태, 로그
docker compose -f demo/compose.yaml ps
docker compose -f demo/compose.yaml logs -f backend

# 내리기 (DB 데이터는 남는다)
docker compose -f demo/compose.yaml down

# 데이터까지 지우고 처음부터
docker compose -f demo/compose.yaml down -v
```

마이그레이션 파일 이름이나 번호가 바뀌면(예: dev를 병합하면서 `V14__party.sql`을 `V15__party.sql`로 옮김) 시연 DB의 Flyway 이력과 맞지 않아 백엔드가 뜨지 않는다. 이때는 `down -v`로 시연 DB를 지운 뒤 `up -d --build`로 다시 띄운다. 개발 DB(`moa_mariadb-data`)는 건드리지 않는다.

## 주소

- 화면: http://localhost:3100 (모집 화면 http://localhost:3100/recruit)
- API: 화면과 같은 주소의 `/api/*`로 부른다. 프론트 서버가 백엔드로 넘긴다
- 백엔드 직접(웹소켓 `/ws`, Swagger): http://localhost:8180, http://localhost:8180/swagger-ui/index.html

3000·8080은 개발 서버가 쓰므로 비켜 두었다. 다른 포트가 필요하면 띄울 때 바꾼다. CORS와 웹소켓 주소도 함께 따라간다.

```bash
DEMO_WEB_PORT=3200 DEMO_API_PORT=8280 docker compose -f demo/compose.yaml up -d
```

DB는 호스트 포트를 열지 않는다. 들여다볼 때는 `docker compose -f demo/compose.yaml exec mariadb mariadb -umoa -pmoa-demo moa`.

## 호스트에 설치하지 않고 검사하기

JDK·Node 없이 빠른 검사(`CLAUDE.md` "로컬 검사")를 컨테이너에서 돌린다. 내려받기 캐시는 `~/.cache/moa-tools`에 남는다.

```bash
demo/check.sh            # 백엔드 build + 프론트 check
demo/check.sh backend    # ./gradlew build 만
demo/check.sh frontend   # npm ci && npm run check 만
```
