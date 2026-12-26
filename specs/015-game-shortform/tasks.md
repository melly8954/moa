# Tasks: 게임 플레이 숏폼

**Input**: plan.md, research.md, data-model.md, contracts/shortform-api.md

**Tests**: 원칙 II에 따라 이번 범위의 AC마다 테스트를 하나 둔다. 이름은 `@DisplayName("US<n>-AC<m> ...")`이다. "[014 구현 때]"·"[009 게임 정보 구현 때]" AC는 이번에 만들지 않는다. 테스트는 기능 코드를 모두 만든 뒤 PR 직전에 쓴다(맨 끝 Phase 6).

**검사**: 로컬에서는 `./gradlew build`, `npm run check`만 돌린다.

경로 줄임: `BE` = `backend/src/main/java/com/moa`, `BT` = `backend/src/test/java/com/moa`, `FE` = `frontend/src`, `MIG` = `backend/src/main/resources/db/migration`

## Phase 1: 기반

- [x] T001 `MIG/V26__shortform.sql`: 테이블 4개(하루 올린 수 포함), 메뉴 "탐색", 알림 종류 COMMENT
- [x] T002 [P] `BE/api/entity/shortform/`, `BE/api/dto/shortform/`, `BE/api/repository/{jpa,reader,writer}/shortform/`
- [x] T003 [P] `ErrorCode` A701·A702·B701~B704, `NotificationType` `SHORTFORM_READY`·`SHORTFORM_FAILED`, `ShortformScreens`(EXPLORE)
- [x] T004 [P] `BE/common/helper/video/`: `VideoProcessor`, `FfmpegVideoProcessor`(ffprobe·ffmpeg 호출), `VideoProbe`
- [x] T005 `ShortformProperties`(`app.shortform.*`), 업로드 크기 설정, `demo/backend.Dockerfile`에 ffmpeg

## Phase 2: 올리기와 처리 (US1)

- [x] T010 [US1] `ShortformService.upload`: 형식·크기·길이 확인, 하루 한도, 행 만들기, 파일 옮기기 (`ShortformFiles`)
- [x] T011 [US1] `ShortformProcessingListener`: 커밋 뒤 비동기 압축, READY/FAILED, 알림 2종, 처리 중 지운 숏폼
- [x] T012 [US1] `ShortformCleaner`: 10분 넘은 처리 중 실패, 조회 기록 2일, 파기 회원 숏폼 지우기
- [x] T013 [US1] 관리자 계정 막기 (`MemberActivityPolicy.requireShortformAllowed`)

## Phase 3: 목록·상세·재생 (US2, US3, US6)

- [x] T020 [US2] 목록: 최신(ID 커서), 인기(7일 좋아요, offset 커서), 게임·포지션 거르기, 탈퇴 회원 빼기
- [x] T021 [US3] 상세, 영상(Range)·썸네일 보여 주기
- [x] T022 [US5] 내 숏폼, 고치기, 지우기(파일 함께)

## Phase 4: 반응 (US4)

- [x] T030 [US4] 좋아요 누르기·취소(몇 번 불러도 같은 결과), 조회 남기기(하루 1회, 본인 제외)
- [x] T031 `ReadOnlyAllowList`: 지우기·조회 허용, 나머지 쓰기는 `ReadOnlyAllowListTest.BLOCKED`

## Phase 5: 화면

- [x] T040 `FE/types/shortform.ts`, `FE/api/shortform.ts`, `npm run gen:api`
- [x] T041 [US6] `ShortsFeed`·`ShortSlide`: 스크롤 맞춤, 가운데 칸 재생, 소리 단추, 좋아요, 조회 2초, 흐린 배경, 화질 고르기
- [x] T042 [US6] 홈(`components/home/home-page.tsx`)을 세로 피드로, 빈 상태와 올리기·탐색·내 숏폼 길
- [x] T043 [US1] 올리기 창: 파일 미리보기·길이 확인, 게임→포지션, 설명 글자 수, 진행률. `next.config.ts` 프록시 몸통 크기
- [x] T044 [US2] 탐색 `/explore`: 탭, 게임·포지션 거르기(주소), 3열 3:4 격자, 이어 불러오기
- [x] T045 [US3] 뷰어 `/shorts/[id]`: 고른 숏폼부터 세로 피드, 닫기·Esc
- [x] T046 [US5] 내 숏폼 `/my-shorts`: 상태, 고치기 창, 지우기
- [x] T047 메뉴 아이콘 `compass`, 알림 종류, `ko.json` 문구·오류 코드

## Phase 6: 테스트 (PR 직전)

- [x] T050 `BT/support/FakeVideoProcessor`: 테스트에서 ffmpeg 없이 처리 결과를 흉내 낸다
- [x] T051 `BT/api/shortform/ShortformUploadAcceptanceTest`: US1 AC
- [x] T052 `BT/api/shortform/ShortformBrowseAcceptanceTest`: US2(AC3 뺌), US3-AC7, US6-AC1·AC2(목록 순서·묶음)
- [x] T053 `BT/api/shortform/ShortformReactionAcceptanceTest`: US4 AC
- [x] T054 `BT/api/shortform/ShortformManageAcceptanceTest`: US5-AC1~AC3, AC5
- [x] T055 메뉴·연결 화면 테스트(`AdminMenusAcceptanceTest`)를 001 표에 맞춘다
- [x] T056 [P] `frontend/e2e/shortform.spec.ts`: 홈 세로 피드(US6, US3-AC1~AC4), 올리기 창(US1), 탐색에서 뷰어 열기(US2-AC1, US3-AC7)
