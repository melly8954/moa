---
description: "Task list for 025-forbidden-words"
---

# Tasks: 금칙어 관리 (forbidden-words)

**Input**: Design documents from `specs/025-forbidden-words/`

**Prerequisites**: [plan.md](./plan.md), [spec.md](./spec.md), [research.md](./research.md), [data-model.md](./data-model.md), [contracts/forbidden-words-api.md](./contracts/forbidden-words-api.md), [contracts/screens.md](./contracts/screens.md), [quickstart.md](./quickstart.md)

**Tests**: 원칙 II(AC마다 테스트 하나)에 따라 둔다. 저장소 규칙(`CLAUDE.md`)대로 기능 코드를 먼저 끝내고 테스트 작업은 맨 끝(Phase 11)에 둔다.

**Organization**: 사용자 스토리별로 나눈다. 경로는 저장소 루트 기준이다. 백엔드 패키지 루트 `backend/src/main/java/com/moa/`는 아래에서 `…/moa/`로 줄인다.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: 다른 파일이고 끝나지 않은 작업에 기대지 않아 함께 할 수 있다
- **[Story]**: 그 작업이 속한 사용자 스토리 (US1~US7)

---

## Phase 1: Setup

- [x] T001 backend/src/main/resources/db/migration/V29__forbidden_words.sql을 만든다. 번호는 dev 마지막 + 1(2026-12-27 dev 병합 뒤 V28. 처음에 V26으로 만들었다가 올림)로 두고 PR 직전에 다시 본다(research R9). 머리 주석 `-- moa: 금칙어 표와 처음 목록, 관리 메뉴, 작업 이력 표 넓히기. 스펙 specs/025-forbidden-words (FR-001·FR-008·FR-014·FR-015)`. 내용: `tb_forbidden_word`(data-model.md), 처음 목록 84줄(research R3, `compare_key` 포함, `created_by`·`updated_by` 1), `tb_menu` 행(운영 아래 sort_order 60), `tb_admin_action_history`의 `target_user_id` NULL 허용·`action_type` COMMENT·새 열 8개(`restore_lock` 뒤)
- [x] T002 [P] backend/src/main/resources/application.yaml 끝 문서에 `app.forbidden-word.reload-delay: 30s`(주석 "금칙어 묶음 다시 읽는 간격, SC-003 1분 안. specs/025-forbidden-words research R6")를 더한다(공용, 더하기만)

---

## Phase 2: Foundational (모든 스토리가 기대는 것)

- [x] T003 [P] …/moa/api/dto/forbiddenword/ForbiddenWordType.java(`PROFANITY`, `RESERVED`, `EXCEPTION`), ForbiddenWordAction.java(`BLOCK`, `MASK`)
- [x] T004 …/moa/api/entity/forbiddenword/ForbiddenWord.java: `@Entity @Table(name = "tb_forbidden_word")`, `extends BaseEntity`, `@HardDelete(reason = "지운 키워드는 작업 이력(023)에 키워드·종류·처리 방식이 남는다")`. 생성 메서드 `create(keyword, compareKey, type, action)`, `change(…)`
- [x] T005 [P] …/moa/api/repository/jpa/forbiddenword/ForbiddenWordRepository.java(목록 검색 `keyword` 포함·`type`·`action`, `updated_at desc, id desc`; `existsByCompareKey`, `findAllCompareKeys`), reader/forbiddenword/ForbiddenWordReader.java(목록, 전체, 내려받기용 키워드 목록), writer/forbiddenword/ForbiddenWordWriter.java(저장, 지우기, `saveAll`)
- [x] T006 …/moa/api/service/forbiddenword/ForbiddenWordMatcher.java: 순수 클래스(research R8). `compareKey(type, keyword)`, `check(ForbiddenWordSet, text)` → 막기 여부와 가린 글, `isReserved(set, nickname)`. 코드 포인트 단위, 두 보기, 원래 자리 기억, 숫자 키워드 경계, 영문 앞쪽 경계, 예외 단어 원래 범위 포함, 가리기 범위 합치기, 줄바꿈 남기기
- [x] T007 [P] …/moa/api/service/forbiddenword/ForbiddenWordSet.java: 불변 묶음(data-model.md "메모리 묶음"). `ForbiddenWordSet.of(List<ForbiddenWordDto>, matcher)`
- [x] T008 …/moa/api/service/forbiddenword/ForbiddenWordFilterService.java: `AtomicReference<ForbiddenWordSet>`, `reload()`(Reader로 전체를 읽어 바꾼다, 실패하면 이전 묶음 유지·경고 로그, 키워드는 로그에 넣지 않는다), `checkNickname(String field, String value)`(예약어 + 욕설, 가리기도 막기), `filter(List<CheckedText>)` → 걸린 칸 모두 모아 V001 `ServiceException`(칸마다 상수 `BLOCKED_MESSAGE` = "사용할 수 없는 말이 있습니다.". 백엔드에서 이 문구는 이 상수 한곳에만 둔다. 바꾸면 T016 프론트 상수도 함께 바꾼다, 계약 "검사 오류"), 통과면 칸별 가린 글 `FilterResult`
- [x] T009 [P] …/moa/api/dto/forbiddenword/CheckedText.java(`field`, `value`), FilterResult.java(`valueOf(field)`)
- [x] T010 …/moa/api/application/v1/forbiddenword/ForbiddenWordReloadListener.java: `ApplicationReadyEvent`에서 `reload()`, `@TransactionalEventListener(phase = AFTER_COMMIT) ForbiddenWordsChangedEvent`에서 `reload()`. …/moa/api/scheduler/ForbiddenWordReloader.java: `@Scheduled(fixedDelayString = "${app.forbidden-word.reload-delay:30s}")` → `ForbiddenWordAdminApplication.reload()`
- [x] T011 …/moa/api/service/user/NicknamePolicy.java: `RESERVED`와 예약어 검사 줄, 클래스 주석의 예약어 설명을 지운다(FR-015·FR-016). 형식 검사는 그대로

**Checkpoint**: 묶음이 처음 목록으로 읽히고 맞추기가 된다. 아직 아무도 부르지 않는다

---

## Phase 3: User Story 1 - 막기 욕설이 들어간 글은 저장되지 않는다 (Priority: P1) 🎯 MVP

- [x] T012 [US1] …/moa/api/application/v1/user/ProfileApplication.java: `saveProfile`에서 `filter([bio])`를 먼저 부르고 가린 소개를 넘긴다. `changeNickname`에서 `NicknamePolicy` 형식 검사 뒤 `checkNickname("nickname", …)`
- [x] T013 [P] [US1] …/moa/api/application/v1/auth/EmailSignupApplication.java, SocialLoginApplication.java: 가입 닉네임에 형식 검사 뒤 `checkNickname("nickname", …)`(research R11)
- [x] T014 [US1] …/moa/api/application/v1/party/PartyApplication.java(hyeonchang, 더하기만): `create`·`modify`에서 `filter([title, description])` 뒤 가린 값으로 요청을 다시 만들어 넘긴다
- [x] T015 [US1] …/moa/api/application/v1/party/PartyMessageApplication.java(hyeonchang, 더하기만): `send`에서 저장 전에 `filter([content])`, 가린 글을 저장·전달한다
- [x] T016 [P] [US1] frontend/src/lib/forbidden-word.ts: `FORBIDDEN_WORD_MESSAGE = "사용할 수 없는 말이 있습니다."`(프론트에서 이 문구는 이 상수 한곳에만 둔다. 백엔드 `BLOCKED_MESSAGE`와 같아야 한다), `isForbiddenWordError(fieldError)`. 화면 세 곳(T017·T018)은 이 도우미만 쓴다. messages/ko.json `forbiddenWord.blocked`
- [x] T017 [US1] frontend/src/components/profile/profile-form.tsx: 서버 칸 오류가 금칙어면 소개 칸에 `forbiddenWord.blocked`(길이 오류는 그대로)
- [x] T018 [US1] frontend/src/app/(user)/recruit/create-party-dialog.tsx, src/app/(user)/parties/[id]/edit-party-dialog.tsx, chat-panel.tsx(hyeonchang, 2026-12-27 승인): 칸 오류가 금칙어면 그 칸 아래 `forbiddenWord.blocked`, 입력은 남긴다. 두 창은 더하기만, chat-panel.tsx는 `t("invalid")`를 고르는 기존 줄 1을 바꾼다(plan.md "다른 담당 파일", 구현 PR 설명에 따로 적기)

**Checkpoint**: 처음 목록의 막기 욕설이 다섯 칸에서 막힌다

---

## Phase 4: User Story 2 - 가리기 욕설은 그 부분만 가려 저장된다 (Priority: P1)

- [x] T019 [US2] T008·T012·T014·T015의 가린 글이 저장·응답·채팅 전달에 그대로 쓰이는지 점검한다. 닉네임은 `checkNickname`이 가리기도 막는다(US2-AC4). 막기와 가리기가 함께면 막는다(US2-AC5)

---

## Phase 5: User Story 3 - 예약어는 닉네임에서만 막는다 (Priority: P1)

- [x] T020 [US3] …/moa/api/application/v1/user/UserAdminApplication.java(haily, 더하기만): `rename`에서 `checkNickname("name", name)`을 `userAdminService.rename` 앞에 부른다
- [x] T021 [US3] `filter`가 예약어를 보지 않는지(소개·채팅의 "admin" 통과), `checkNickname`이 닉네임 전체 일치만 보는지("admin_kim" 통과) 점검한다

---

## Phase 6: User Story 4 - 잘못 걸리는 말은 예외 단어로 통과시킨다 (Priority: P2)

- [x] T022 [US4] T006의 예외 단어·영문 앞쪽 경계·숫자 키워드 규칙을 research R3 오탐·우회 목록으로 점검한다(테스트는 Phase 11)

---

## Phase 7: User Story 5 - 관리자가 금칙어 목록을 관리한다 (Priority: P2)

- [x] T023 [P] [US5] …/moa/api/permission/ForbiddenWordPermissions.java(`FORBIDDEN_WORD_MANAGE`, "금칙어 관리", 묶음 "금칙어"), …/moa/api/screen/ForbiddenWordScreens.java(`@Order(47)`, `ScreenDefinition.admin("ADMIN_FORBIDDEN_WORDS", "금칙어 관리", "/admin/forbidden-words", FORBIDDEN_WORD_MANAGE)`)
- [x] T024 [P] [US5] …/moa/common/exception/ErrorCode.java: `FORBIDDEN_WORD_DUPLICATE("B601", CONFLICT, "이미 있는 키워드입니다.")`
- [x] T025 [P] [US5] …/moa/api/dto/forbiddenword/ForbiddenWordDto.java, ForbiddenWordFilter.java, ForbiddenWordsChangedEvent.java
- [x] T026 [US5] …/moa/api/service/forbiddenword/ForbiddenWordService.java: 목록, `create`, `update`, `delete`(종류별 처리 방식 규칙 V001 칸 `action`, 키워드 30자·맞춘 뒤 빈 값 V001 칸 `keyword`, 겹침 B601. 저장 때 유일 키 위반도 B601로 바꾼다)
- [x] T027 [US5] …/moa/api/application/v1/forbiddenword/ForbiddenWordAdminApplication.java: `@Transactional` 목록·추가·수정·삭제, `reload()`, 이벤트 발행. 작업 이력은 Phase 9에서 더한다
- [x] T028 [US5] …/moa/api/controller/v1/admin/forbiddenword/ApiAdminForbiddenWordController.java + 요청·응답 DTO(`OffsetDateTime`): GET 목록, POST, PUT, DELETE (contracts/forbidden-words-api.md)
- [x] T029 [P] [US5] frontend/src/types/forbidden-word.ts, src/api/forbidden-word.ts, src/api/index.ts 한 줄
- [x] T030 [US5] frontend/src/app/(admin)/admin/forbidden-words/page.tsx(검색·표·쪽, 줄마다 수정·삭제), forbidden-word-dialog.tsx(종류별 처리 방식, B601 칸 안내, 숫자만 있는 키워드 안내 `forbiddenWord.numberOnlyHint`). messages/ko.json 문구(contracts/screens.md)

---

## Phase 8: User Story 6 - 여러 줄을 한 번에 등록하고 목록을 내려받는다 (Priority: P3)

- [x] T031 [US6] ForbiddenWordService `bulkCreate(text, type, action)` → `ForbiddenWordBulkResult(created, skipped)`(500줄 초과 V001 칸 `text`, 줄 규칙은 계약 그대로), `downloadKeywords(filter)`. Application·컨트롤러에 POST `/bulk`, GET `/download`(`text/plain; charset=UTF-8`, 파일 이름)
- [x] T032 [US6] frontend/src/app/(admin)/admin/forbidden-words/bulk-dialog.tsx(줄 수 안내, 숫자 안내, 결과 알림), page.tsx 내려받기 단추

---

## Phase 9: User Story 7 - 금칙어 작업은 작업 이력에 남는다 (Priority: P3)

- [x] T033 [US7] …/moa/api/entity/actionhistory/AdminActionHistory.java: 열 8개, `targetUserId` `@Nullable`. …/moa/api/dto/actionhistory/AdminActionType.java 값 4, AdminActionRecord.java 생성 메서드 4(`forbiddenWordCreate`·`Update`·`Delete`·`BulkCreate`, 대상 없음), AdminActionDetails·목록 DTO에 금칙어 칸
- [x] T034 [US7] ForbiddenWordAdminApplication: 추가·수정(바뀐 것이 있을 때)·삭제·일괄 등록(하나도 등록하지 않았어도. spec US7-AC2) 성공 뒤 같은 트랜잭션에서 `AdminActionHistoryService.record`
- [x] T035 [US7] `AdminActionHistoryService.eraseAccount`·목록 검색이 `target_user_id` NULL 행에서 그대로 맞는지 점검한다(research R9). 바꿀 줄이 있으면 고친다
- [x] T036 [US7] frontend/src/types/admin-action-history.ts 값 4·칸, src/app/(admin)/admin/action-histories/page.tsx 종류 거르기, 대상 칸(키워드 또는 "N개 등록, M개 건너뜀"), 세부 칸. ko.json 종류 이름

---

## Phase 10: Polish (문서·다른 스펙)

- [x] T037 [P] 다른 스펙을 제자리에서 고친다(원칙 IV, spec "다른 스펙 영향"): specs/001-admin-menus/spec.md(메뉴 12개 → 13개 세 곳, 운영 메뉴 목록), specs/003(권한 목록), specs/023-admin-action-history/spec.md·data-model.md(대상 없는 행, 금칙어 종류 넷과 칸, 목록 대상 칸), specs/008·009·002·010·019·022(검사 한 줄, spec 영향 표대로)
- [x] T038 [P] specs/README.md 025 상태를 "구현됨 (담당: jeonggi4007)"으로
- [x] T039 frontend/에서 local 백엔드를 띄운 채 `npm run gen:api`로 frontend/src/types/schema.d.ts를 다시 만든다(8080은 사용자가 쓰므로 8081에 띄우고 끝나면 내가 띄운 것만 끈다)
- [x] T040 .review/025-forbidden-words.patch(커밋하지 않음): 다른 담당 파일(research R12) 변경만 모은다. 구현 PR 설명에 `chat-panel.tsx` 기존 줄 1 변경을 따로 적는다

---

## Phase 11: Tests (맨 끝, `CLAUDE.md`)

**Purpose**: AC마다 테스트 하나 (원칙 II). 인수 테스트(`dbTest`)·e2e는 PR CI가 돌린다

- [x] T041 backend/src/test/java/com/moa/support/ForbiddenWordSeed.java: `MenuSeed`처럼 시작 직후 `tb_forbidden_word`를 찍어 두고 `restore()`로 되돌린 뒤 묶음을 다시 읽는다(research R6)
- [x] T042 [US1] backend/src/test/java/com/moa/api/ForbiddenWordAcceptanceTest.java(`@Tag("db")`): `"US1-AC1 …"`~`"US1-AC6 …"`(소개, 파티 제목·설명 두 칸 오류, 채팅 저장·전달 없음, 가입 둘·닉네임 바꾸기, 우회형, 형식 먼저)
- [x] T043 [US2] 같은 파일 `"US2-AC1 …"`~`"US2-AC5 …"`(채팅 가림 저장·전달, "존 나 좋아" → "*** 좋아", 파티 가림, 닉네임은 막기, 막기 우선)
- [x] T044 [US3] 같은 파일 `"US3-AC1 …"`~`"US3-AC5 …"`(처음 목록 예약어 9, 대소문자, admin_kim·소개 통과, 추가·삭제 반영, 관리자 이름 바꾸기 `name`)
- [x] T045 [US4] 같은 파일 `"US4-AC1 …"`, `"US4-AC2 …"`(저장 경로로 예외 단어 확인). AC3~AC7은 T049
- [x] T046 [US5] 같은 파일 `"US5-AC1 …"`~`"US5-AC7 …"`(목록 칸·순서·거르기, 추가 뒤 바로 막힘, 가리기로 바꾸기, 삭제 뒤 통과, B601과 "!!" V001·"18" 등록, 예약어 막기만, 권한 없음 A005·메뉴 흐리게(accessible=false))
- [x] T047 [US6] 같은 파일 `"US6-AC1 …"`~`"US6-AC3 …"`(결과 수, 501줄 V001·아무것도 없음, 내려받기 줄·순서·조건·헤더)
- [x] T048 [US7] 같은 파일 `"US7-AC1 …"`~`"US7-AC4 …"`(종류별 칸, 일괄 등록 한 줄, 실패는 없음, 처음 목록은 없음). 대상 없는 행이 대상 아이디 검색에 안 나오고 파기 지우기에 안 걸리는지 함께 본다
- [x] T049 [P] [US4] backend/src/test/java/com/moa/api/service/forbiddenword/ForbiddenWordMatcherTest.java 단위: `"US4-AC3 …"`~`"US4-AC7 …"`, 우회(US1-AC5 형), 가리기 범위·줄바꿈·겹침·코드 포인트, 맞춘 값(`compareKey`), 규모 확인(키워드 2,000 × 1,000자 100회, 1회 평균 20ms 미만, research R7)
- [x] T050 [P] backend/src/test/java/com/moa/api/service/forbiddenword/ForbiddenWordSeedTest.java 단위: V29 SQL의 처음 목록을 읽어 `compare_key`가 Java 맞추기와 같고 겹침이 없으며 숫자만 있는 키워드가 없는지, research R3 오탐·우회 목록(안 걸림 16개, 걸림 3개)
- [x] T051 [P] frontend/tests/unit/admin-forbidden-words.dom.test.tsx: `"US5-AC1 …"`(표 칸), `"US5-AC5 …"`(B601 칸 안내), `"US5-AC6 …"`(예약어면 막기 고정), `"US5-AC8 …"`(숫자 안내, 숫자 섞인 키워드는 안내 없음), `"US6-AC1 …"`(결과 알림), `"US6-AC2 …"`(줄 수 안내)
- [x] T052 [P] 기존 dom에 줄을 더한다: frontend/tests/unit/의 프로필 폼(소개 금칙어 안내, 길이 안내는 그대로), 파티 창·채팅(hyeonchang 파일, 금칙어 안내), admin-action-histories.dom.test.tsx(`"US7-AC1 …"` 대상 칸 키워드, `"US7-AC2 …"` 일괄 등록 수)
- [x] T053 [P] 메뉴·권한 목록을 단언하는 기존 테스트(backend/src/test/java/com/moa/api/AdminMenusAcceptanceTest.java US1-AC1·US1-AC2, AdminRolesAcceptanceTest.java, frontend/e2e 운영 메뉴 확인)를 T037의 001·003 spec에 맞춘다. MyPageAcceptanceTest.java `@BeforeEach`에 `forbiddenWordSeed.restore()` 한 줄(단언은 그대로)
- [x] T054 backend/에서 `./gradlew spotlessApply`, `./gradlew build`, frontend/에서 `npm run format`, `npm run check`. dev를 병합해 T001 번호를 정하고 `bash scripts/check-migration-numbers.sh`
- [ ] T055 quickstart.md를 사람이 직접 한다. 시험 계정 비밀번호가 필요하므로 에이전트는 하지 않는다(원칙 VI)

---

## AC ↔ 테스트

| AC | 테스트 |
|---|---|
| US1-AC1~AC6 | T042 (+T049 AC5 우회형, T052 화면) |
| US2-AC1~AC5 | T043 (+T049 가리기 범위) |
| US3-AC1~AC5 | T044 |
| US4-AC1~AC2 | T045 |
| US4-AC3~AC7 | T049 (+T050 처음 목록) |
| US5-AC1~AC7 | T046 (+T051 AC1·AC5·AC6 화면) |
| US5-AC8 | T051 |
| US6-AC1~AC3 | T047 (+T051 AC1·AC2 화면) |
| US7-AC1~AC4 | T048 (+T052 AC1·AC2 화면) |

38개 AC가 모두 테스트를 하나 이상 가진다.

## Dependencies & Execution Order

- Phase 1 → Phase 2 → US1 → (US2, US3, US4) → US5 → US6 → US7 → Phase 10 → Phase 11
- US2~US4는 US1의 부르는 자리와 T006 맞추기에 기댄다
- US5의 관리 API는 Phase 2에만 기대지만, 반영 확인(US5-AC2)은 T010 다시 읽기에 기댄다
- US7은 US5·US6의 Application에 기록 줄을 더한다
- Phase 11 테스트는 기능 코드가 다 끝난 뒤에 쓴다(`CLAUDE.md`)

## Parallel Example

```text
Phase 2: T003, T005, T007, T009
US1:    T013, T016 (T012와 함께)
US5:    T023, T024, T025, T029
Phase 10: T037, T038
Phase 11: T049, T050, T051, T052, T053
```

## Implementation Strategy

1. Phase 1~2와 US1로 처음 목록의 막기 욕설을 다섯 칸에서 막는다 (MVP)
2. US2~US4로 가리기·예약어 옮기기·예외 단어 규칙을 맞춘다
3. US5·US6으로 관리 화면, US7로 작업 이력을 더한다
4. Phase 10 문서, Phase 11 테스트와 검사 뒤 구현 PR을 연다
