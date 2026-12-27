# Implementation Plan: 금칙어 관리 (forbidden-words)

**Branch**: `feat/025-forbidden-words` | **Date**: 2026-12-27 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/025-forbidden-words/spec.md`

## Summary

새 도메인 `forbiddenword`에 금칙어 표 `tb_forbidden_word`(욕설·예약어·예외 단어, 맞춘 값 유일)를 두고, 관리 화면 "금칙어 관리"(운영 > 작업 이력 다음, 권한 `FORBIDDEN_WORD_MANAGE`)에서 추가·수정·삭제(하드 삭제)·일괄 등록(500줄)·txt 내려받기를 한다. 검사는 `ForbiddenWordFilterService`가 메모리 묶음으로 한다. 묶음은 시작할 때 읽고, 관리 작업 커밋 뒤 바로, 그리고 30초마다 다시 읽는다. 맞추기는 순수 클래스 `ForbiddenWordMatcher`가 단순 반복으로 한다(우회, 숫자 키워드, 영문 앞쪽 경계, 예외 단어, 가리기). 회원 글을 받는 Application 일곱 곳(가입 둘, 닉네임, 소개, 관리자 이름, 파티, 채팅)이 자기 Service보다 먼저 부른다. 예약어는 `NicknamePolicy`에서 금칙어 표로 옮긴다. 관리 작업은 023 작업 이력에 남기고, 그 표의 `target_user_id`를 NULL 허용으로 바꾸고 금칙어 칸을 더한다. 마이그레이션은 `V29` 하나에 처음 목록 84줄을 넣는다 ([research.md](./research.md) R1~R13).

## Technical Context

**Language/Version**: Java 21 (Spring Boot 4.1.2), TypeScript 5 (Next 16)

**Primary Dependencies**: moa 작업 이력(`AdminActionHistoryService`, 023), 프로필(009), 가입(019·010·022), 사용자 관리(002, haily), 파티(008, hyeonchang), 키트 rbac(`PermissionSource`, `PermissionGuard`), 연결 화면(`ScreenSource`), 프론트 키트 관리 화면 부품(`ListPage`, `SearchPanel`, `DataTable`, `useListSearch`)

**Storage**: MariaDB 새 테이블 `tb_forbidden_word`, `tb_admin_action_history` 열 더하기, `tb_menu` 행 하나 ([data-model.md](./data-model.md))

**Testing**: 인수 테스트 `ForbiddenWordAcceptanceTest` (MockMvc + Testcontainers MariaDB, `@Tag("db")`, PR CI). 단위 테스트(`ForbiddenWordMatcherTest`, `ForbiddenWordSeedTest`). 화면 dom 테스트(vitest + testing-library)

**Target Platform**: 웹 (백오피스 + 사용자 화면)

**Project Type**: 웹 서비스 (모노레포 `backend/`, `frontend/`)

**Performance Goals**: 채팅마다 검사한다. 키워드 2,000개 × 1,000자 글에서 1회 평균 20ms 미만(단위 테스트, research R7). 반영은 1분 안(SC-003)

**Constraints**: 다른 담당 파일은 더하기만(haily `UserAdminApplication`, hyeonchang 파티 백엔드 2·프론트 3, research R12). 걸린 키워드는 응답·로그에 넣지 않는다(SC-004). 이미 저장된 글은 다시 보지 않는다(FR-007)

**Scale/Scope**: 백엔드 새 도메인 한 벌(엔터티, enum 2, 저장소, Reader, Writer, Service 2, 맞추기 1, Application, 리스너, 스케줄러, 컨트롤러, DTO), 권한·연결 화면 각 1, 마이그레이션 1, 기존 Application 7곳에 검사 줄, 023 기록 4종. 프론트 화면 1(창 2), 기존 폼 3곳 안내, 작업 이력 화면 종류 4, API·타입, 문구. 테스트 인수 1 클래스 + 단위 2 + dom 1(+기존 dom 줄 더하기)

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| 원칙 | 판정 | 근거 |
|---|---|---|
| I. 스펙이 먼저다 | 통과 | spec.md에 `[NEEDS CLARIFICATION]`이 없다. plan 때 정한 닉네임 안내(결정 1)는 이 PR에서 spec FR-003과 Clarifications에 먼저 적었다 |
| II. AC마다 테스트 하나 | 통과 | AC 38개마다 테스트 하나 이상 (research R13, tasks.md "AC ↔ 테스트") |
| III. 키트를 따른다 | 통과 | 키트 rbac·menu·관리 화면 부품을 그대로 쓴다 |
| IV. 기존 기능은 제자리에서 고친다 | 통과 | 새 기능이라 새 폴더다. `001`·`003`·`023`·`008`·`009`·`002`·`010`·`019`·`022`는 구현 PR에서 제자리에서 고친다 (spec "다른 스펙 영향") |
| V. 테스트를 고쳐서 통과시키지 않는다 | 통과 | 메뉴·권한 목록 단언은 `001`·`003` spec을 먼저 고친 뒤 맞춘다. `MyPageAcceptanceTest`는 단언을 바꾸지 않고 처음 목록 되돌리기 한 줄만 더한다 (research R6) |
| VI. 시크릿을 다루지 않는다 | 통과 | 시크릿을 쓰지 않는다 |
| 기술 제약: `docs/db.md` | 통과 | 단수 `tb_forbidden_word`, `BaseEntity` + `@HardDelete(reason)`, 이름 붙인 유일 키·인덱스, 모든 열 COMMENT, 외래 키 없음, 마이그레이션 번호는 PR 직전 (data-model.md) |
| 기술 제약: 목록 | 통과 | 업무 목록 (FR-009): 서버 페이징, 쪽 번호, 조건과 쪽은 주소 |

Phase 1 설계 뒤 다시 확인했다. 위반이 없다.

## Project Structure

### Documentation (this feature)

```text
specs/025-forbidden-words/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/forbidden-words-api.md
├── contracts/screens.md
└── tasks.md
```

### Source Code (repository root)

```text
backend/src/main/java/com/moa/
├── api/entity/forbiddenword/           ForbiddenWord                                              (새)
├── api/repository/jpa/forbiddenword/   ForbiddenWordRepository                                    (새)
├── api/repository/reader/forbiddenword/ ForbiddenWordReader                                       (새)
├── api/repository/writer/forbiddenword/ ForbiddenWordWriter                                       (새)
├── api/service/forbiddenword/          ForbiddenWordService, ForbiddenWordFilterService, ForbiddenWordMatcher, ForbiddenWordSet (새)
├── api/service/user/                   NicknamePolicy (예약어 줄 지움)
├── api/dto/forbiddenword/              ForbiddenWordType, ForbiddenWordAction, ForbiddenWordDto, ForbiddenWordFilter, ForbiddenWordBulkResult, ForbiddenWordsChangedEvent, CheckedText, FilterResult (새)
├── api/dto/actionhistory/              AdminActionType (값 4), AdminActionRecord (생성 메서드 4, 대상 @Nullable), AdminActionDetails (변경)
├── api/entity/actionhistory/           AdminActionHistory (열 8, target_user_id NULL)          (변경)
├── api/application/v1/forbiddenword/   ForbiddenWordAdminApplication, ForbiddenWordReloadListener (새)
├── api/application/v1/auth/            EmailSignupApplication, SocialLoginApplication         (검사 줄)
├── api/application/v1/user/            ProfileApplication (검사 줄), UserAdminApplication (haily, 더하기만)
├── api/application/v1/party/           PartyApplication, PartyMessageApplication (hyeonchang, 더하기만)
├── api/controller/v1/admin/forbiddenword/ ApiAdminForbiddenWordController + 요청·응답 DTO        (새)
├── api/controller/v1/admin/actionhistory/ 응답 DTO에 금칙어 칸                                  (변경)
├── api/permission/                     ForbiddenWordPermissions                                   (새)
├── api/screen/                         ForbiddenWordScreens                                       (새)
├── api/scheduler/                      ForbiddenWordReloader                                      (새)
└── common/exception/                   ErrorCode.FORBIDDEN_WORD_DUPLICATE (B901)                 (값 추가)
backend/src/main/resources/
├── application.yaml                    app.forbidden-word.reload-delay (끝에 문서 추가)
└── db/migration/V29__forbidden_words.sql                                                         (새)
backend/src/test/java/com/moa/
├── api/ForbiddenWordAcceptanceTest.java                                                          (새)
├── api/service/forbiddenword/ForbiddenWordMatcherTest.java, ForbiddenWordSeedTest.java           (새)
├── support/ForbiddenWordSeed.java                                                                (새)
└── api/MyPageAcceptanceTest.java, AdminMenusAcceptanceTest.java, AdminRolesAcceptanceTest.java (설정 줄, 목록 단언)

frontend/
├── src/app/(admin)/admin/forbidden-words/page.tsx, forbidden-word-dialog.tsx, bulk-dialog.tsx  (새)
├── src/app/(admin)/admin/action-histories/page.tsx                                              (종류·대상 칸)
├── src/components/profile/profile-form.tsx                                                      (금칙어 안내)
├── src/app/(user)/recruit/create-party-dialog.tsx, src/app/(user)/parties/[id]/edit-party-dialog.tsx, chat-panel.tsx (hyeonchang, 금칙어 안내)
├── src/lib/forbidden-word.ts                                                                    (새, isForbiddenWordError)
├── src/api/forbidden-word.ts, src/api/index.ts                                                  (새, 한 줄 추가)
├── src/types/forbidden-word.ts, src/types/admin-action-history.ts                               (새, 값 추가)
├── messages/ko.json                                                                             (문구 추가)
└── tests/unit/admin-forbidden-words.dom.test.tsx (새), 기존 dom 3개 (줄 추가)
```

**Structure Decision**: 모노레포의 기존 백엔드 계층(Controller·Scheduler → Application → Service → Reader/Writer → Repository)과 도메인 패키지를 따른다. 금칙어는 새 도메인 `forbiddenword`이고, 검사 Service는 Application에서만 부른다(다른 도메인 Service는 부르지 않는다, ArchitectureTest). 커밋 뒤 다시 읽기는 기존 리스너들처럼 application 패키지에 둔다(`PartyWithdrawalListener` 등).

## 다른 담당 파일

[research.md](./research.md) R12 표가 정본이다. 요약:

| 담당 | 파일 | 바뀌는 줄 |
|---|---|---|
| haily | `UserAdminApplication` `rename` | 추가만 |
| hyeonchang | `PartyApplication` `create`·`modify`, `PartyMessageApplication` `send` | 추가만 (2026-12-27 승인) |
| hyeonchang | `create-party-dialog.tsx`, `edit-party-dialog.tsx` | 추가만 (2026-12-27 승인) |
| hyeonchang | `chat-panel.tsx` | 기존 줄 1 변경: 칸 오류면 `t("invalid")`를 고르는 줄에 금칙어 갈래를 넣는다 (2026-12-27 승인) |
| 공용 | `application.yaml`, `api/index.ts`, `ko.json` | 추가만 |

`chat-panel.tsx`의 기존 줄 변경은 더하기만이 아닌 유일한 다른 담당 코드 변경이라 구현 PR 설명에도 따로 적는다. 구현 PR에서 `.review/025-forbidden-words.patch`로 보인다.

## plan 질문 결정 (2026-12-27)

1. 닉네임 칸은 지금 안내 그대로. spec FR-003에 한 줄, Clarifications에 적었다(이 PR). `nickname-field.dom.test` US2-AC3 그대로 (research R1)
2. 처음 목록: 추천에서 "꺼져"·"닥쳐"·"개년"·"개새"를 빼고(일부러 뺀 말 표에 이유), 예외 단어 "등신대"·"졸라매"·"보존나"·"dickens"를 더하고, 영어 예외 단어는 어간으로(assem·assum·associat·assur 등). "you ass um" 통과는 알려진 한계. 오탐·우회 단위 테스트 목록을 정했다 (research R3)
8. hyeonchang 프론트 파일 3개(`create-party-dialog.tsx`, `edit-party-dialog.tsx`, `chat-panel.tsx`)도 승인 범위. `chat-panel.tsx` 기존 줄 1 변경은 따로 적는다 (research R12)
9. 처음 목록 되돌리기(`ForbiddenWordSeed`), 겹침 오류 `B901`, 고정 칸 오류 문구로 금칙어 판별(백엔드·프론트 각각 상수 한곳) (research R2·R6)
3. 키워드 30자, 일괄 등록 500줄 (R4)
4. 하드 삭제 (R5)
5. 메모리 묶음 + 커밋 뒤 즉시 + 30초 다시 읽기 (R6)
6. 단순 반복 + 규모 단위 테스트 (R7)
7. 023 표에 칸을 더하고(바뀌기 전 값도 칸), `target_user_id` NULL 허용, `V29` (R9)
- 정해 둔 것도 그대로: 권한 `FORBIDDEN_WORD_MANAGE`, 화면 키 `ADMIN_FORBIDDEN_WORDS`, 경로 `/admin/forbidden-words`, `@Order(47)`, 메뉴 `sort_order` 60, 클래스 배치(R10), 부르는 자리(R11)

## Complexity Tracking

위반이 없어 비운다.
