# Implementation Plan: 게임 플레이 숏폼 (game-shortform)

**Branch**: `docs/015-game-shortform` (설계), `feat/015-game-shortform` (구현) | **Date**: 2026-12-26 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/015-game-shortform/spec.md`

## Summary

회원이 게임 플레이 영상을 올리면 서버가 ffmpeg로 재생용 MP4 두 화질과 썸네일을 만들어 공개한다. 로그인한 회원의 홈은 공개 숏폼을 9:16 칸으로 넘겨 보는 세로 피드이고(US6), 탐색은 3열 격자, 뷰어는 같은 세로 피드를 고른 숏폼부터 연다. 좋아요와 하루 1회 조회수를 센다.

014(프로필·팔로우)와 009 게임 정보(티어)에 기대는 AC는 이번에 만들지 않는다 (spec.md Clarifications 2026-12-26).

## Technical Context

**Language/Version**: Java 21 (Spring Boot 4.1.2), TypeScript 5 (Next 16, React 19)

**Primary Dependencies**: 더하는 라이브러리는 없다. 영상 처리는 서버에 깔린 `ffmpeg`·`ffprobe` 실행 파일을 부른다 (research R1). 실행 이미지(`demo/backend.Dockerfile`)에 `ffmpeg` 패키지를 더한다

**Storage**: MariaDB 11.4. 새 테이블 4개(`tb_shortform`, `tb_shortform_like`, `tb_shortform_view`, `tb_shortform_daily_upload`), 마이그레이션 `V26__shortform.sql` ([data-model.md](./data-model.md)). 영상 파일은 서버 폴더(`app.shortform.dir`, 기본 `./data/shortforms`)

**Testing**: 기능 코드를 모두 만든 뒤 PR 직전에 쓴다. AC마다 `@DisplayName("US<n>-AC<m> ...")` 인수 테스트(`@Tag("db")`). CI에 ffmpeg가 없어도 돌도록 테스트는 영상 처리기를 가짜(`FakeVideoProcessor`)로 바꾼다. 화면 동작(재생·넘기기)은 e2e로 본다

**Target Platform**: 웹 (넓은 화면, 좁은 화면). 영상은 H.264/AAC MP4라 주요 브라우저가 모두 재생한다

**Constraints**: 영상 3~60초, 200MB, MP4·MOV·WebM. 하루 10개. 처리 10분. 값은 `ShortformProperties`(설정 `app.shortform.*`) 하나에 둔다. 프론트 프록시(`src/proxy.ts`)가 요청 몸통을 10MB까지만 넘기므로 `experimental.proxyClientMaxBodySize`를 210MB로 올린다 (research R5)

## Constitution Check

- I(스펙 먼저): 이 문서와 spec.md가 구현보다 먼저 병합된다
- II(AC마다 테스트): tasks.md 마지막 단계가 이번 범위의 AC 전부를 테스트로 만든다. "[014 구현 때]"·"[009 게임 정보 구현 때]" AC는 그 기능의 tasks에 넣는다
- III(키트 재사용): 게임·포지션 목록(code), 알림(007), 파일 보여 주기 방식(rich-text 헬퍼의 서버 폴더 저장)을 따른다. 키트 파일은 고치지 않는다
- IV(기존 기능은 그 스펙을 고침): 메뉴 표(001), 보관 기간 표(`docs/privacy.md`), 읽기 전용 허용 목록(021)을 그 자리에서 고친다
- V, VI: 해당 없음. 시크릿을 쓰지 않는다

## Project Structure

```text
backend/src/main/java/com/moa/
├── api/controller/v1/shortform/   ApiShortformController (+ request/, response/)
├── api/application/v1/shortform/  ShortformApplication, ShortformProcessingListener, ShortformMediaApplication
├── api/service/shortform/         ShortformService, ShortformReactionService, ShortformFiles, ShortformProperties
├── api/repository/{jpa,reader,writer}/shortform/
├── api/entity/shortform/          Shortform, ShortformLike, ShortformView
├── api/dto/shortform/             ShortformStatus, ShortformTab, ShortformDto 등
├── api/scheduler/                 ShortformCleaner (멈춘 처리 실패, 조회 기록 2일, 파기 회원 파일)
├── api/screen/ShortformScreens.java   연결 화면 EXPLORE
└── common/helper/video/           VideoProcessor, FfmpegVideoProcessor, VideoProbe
backend/src/main/resources/db/migration/V26__shortform.sql

frontend/src/
├── api/shortform.ts, types/shortform.ts, lib/schemas/shortform.ts
├── components/shortform/          shorts-feed(세로 피드), short-slide(칸 하나), upload-dialog, shortform-grid
├── components/home/home-page.tsx  홈 세로 피드 (US6)
├── app/(user)/explore/            탐색 격자
├── app/(user)/shorts/[id]/        뷰어
└── app/(user)/(signed-in)/my-shorts/  내 숏폼
```

## 설계 요점

- 올리기는 한 번의 multipart 요청이다. 서버는 파일을 임시 폴더에 받고 `ffprobe`로 길이·크기·소리를 읽어 규칙(FR-002)을 확인한 뒤 행을 `PROCESSING`으로 만든다. 커밋 뒤 비동기 실행기(스레드 2개)가 `ffmpeg`로 압축하고 `READY`/`FAILED`로 바꾸며 알림을 보낸다 (research R2)
- 재생은 `GET /shortforms/{id}/video?quality=sd|hd`가 파일을 돌려주고, Range 요청을 받는다(Spring의 Resource 응답). 화면은 망 정보(`navigator.connection`)와 화면 크기로 sd·hd를 고른다 (FR-008, research R3)
- 세로 피드는 CSS 스크롤 맞춤(scroll-snap)으로 한 칸씩 멈추고, IntersectionObserver로 가운데 칸만 재생한다. 홈·뷰어가 같은 컴포넌트를 쓴다 (research R4)
- 조회는 화면이 2초 넘게 재생한 뒤 한 번 보낸다. 서버는 (숏폼, 보는 사람 키, 날짜) 고유 키로 하루 1회만 센다. 보는 사람 키는 회원이면 `u:<id>`, 아니면 브라우저가 만든 무작위 값 `b:<uuid>`다 (FR-012)
