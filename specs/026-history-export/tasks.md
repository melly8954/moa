---
description: "Task list for 026-history-export"
---

# Tasks: 이력 내보내기 (history-export)

**Input**: Design documents from `specs/026-history-export/`

**Prerequisites**: [plan.md](./plan.md), [spec.md](./spec.md), [research.md](./research.md), [data-model.md](./data-model.md), [contracts/history-export-api.md](./contracts/history-export-api.md), [contracts/screens.md](./contracts/screens.md), [quickstart.md](./quickstart.md)

**Tests**: 원칙 II(AC마다 테스트 하나)에 따라 둔다. 저장소 규칙(`CLAUDE.md`)대로 기능 코드를 먼저 끝내고 테스트 작업은 맨 끝(Phase 8)에 둔다.

**Organization**: 사용자 스토리별로 나눈다. 경로는 저장소 루트 기준이다. 백엔드 패키지 루트 `backend/src/main/java/com/moa/`는 아래에서 `…/moa/`로 줄인다.

**선행 조건**: 025(PR #211)는 dev에 병합됐다. 구현 브랜치 `feat/026-history-export`는 그 뒤의 dev에서 딴다(research R9).

## Format: `[ID] [P?] [Story] Description`

- **[P]**: 다른 파일이고 끝나지 않은 작업에 기대지 않아 함께 할 수 있다
- **[Story]**: 그 작업이 속한 사용자 스토리 (US1~US4)

---

## Phase 1: Setup

- [x] T001 backend/build.gradle에 `org.apache.poi:poi-ooxml`(최신 5.5.x)과 `com.github.librepdf:openpdf`(최신 3.0.x)를 더한다(공용, 두 줄). 판은 Maven Central에서 확인하고, 더하기 전후 bootJar 크기를 재어 둔다(research R3·R4)
- [x] T002 [P] backend/src/main/resources/fonts/에 Noto Sans KR 정적 TTF(Regular)와 `OFL.txt`를 둔다. 출처는 googlefonts/noto-cjk(또는 Google Fonts)의 OFL 1.1 판(research R5)
- [x] T003 [P] backend/src/main/resources/db/migration/V30__history_export.sql: 번호는 dev 마지막 + 1(025 `V29` 다음)을 구현 PR 직전에 다시 본다. `tb_admin_action_history`의 `action_type` COMMENT에 `HISTORY_EXPORT`, 새 열 넷(`bulk_skipped_count` 뒤) (data-model.md)

## Phase 2: Foundational (모든 스토리가 기댄다)

- [x] T004 [P] …/moa/api/dto/historyexport/: `ExportHistory`, `ExportFormat`(최대 줄 수 포함), `ExportTable`, `ExportFile`, `ExportConditions`(JSON 글·사람이 읽는 글) (data-model.md)
- [x] T005 [P] …/moa/common/export/: `TableWriter`(머리 정보·칸 이름·줄 쓰기, `AutoCloseable`), `XlsxTableWriter`(SXSSF 창 100, 틀 고정, 숫자 칸, `dispose`), `PdfTableWriter`(가로 A4, Noto Sans KR `Identity-H` 포함, `setHeaderRows(1)`, "n / 전체" 쪽 이벤트) (research R3~R5)
- [x] T006 …/moa/common/exception/ErrorCode.java에 `HISTORY_EXPORT_TOO_MANY_ROWS("B801", BAD_REQUEST, "한 번에 받을 수 있는 줄 수를 넘었습니다.")`(공용, 한 줄). dev의 B8xx를 다시 본다
- [x] T007 …/moa/api/service/historyexport/HistoryExportLabels.java: 칸 이름·값 문구(contracts "칸", `ko.json`과 같은 값) (research R8)
- [x] T008 …/moa/api/service/historyexport/HistoryExportService.java: 한도 확인(`B801`), 이력마다 칸 정의와 DTO → 줄 바꾸기, 머리 정보, 파일 이름(Asia/Seoul) (research R1·R6)
- [x] T009 …/moa/api/dto/actionhistory/: `AdminActionType.HISTORY_EXPORT`, `AdminActionRecord.historyExport(…)`, `AdminActionDetails` 내려받기 칸. …/moa/api/entity/actionhistory/AdminActionHistory에 열 넷 (025가 더한 것 뒤) (research R9)

## Phase 3: User Story 1 - 세 이력을 지금 조건 그대로 엑셀·PDF로 받는다 (P1) 🎯 MVP

- [x] T010 [P] [US1] …/moa/api/repository/reader/actionhistory/AdminActionHistoryReader.java `findChunk(filter, upTo, cursorCreatedAt, cursorId, limit)`, …/moa/api/service/actionhistory/AdminActionHistoryService.java `getChunk` (research R2)
- [x] T011 [P] [US1] …/moa/api/repository/reader/loginhistory/LoginHistoryReader.java `findChunk`, …/moa/api/service/loginhistory/LoginHistoryService.java `getChunk` (haily, 추가만, research R12)
- [x] T012 [P] [US1] …/moa/api/repository/reader/purgelog/PurgeLogReader.java `findChunk`, …/moa/api/service/purgelog/PurgeLogService.java `getChunk` (haily, 추가만)
- [x] T013 [US1] …/moa/api/application/v1/historyexport/HistoryExportApplication.java: `startedAt` → 줄 수(기존 `getPage` size 1) → 한도 → 덩어리 1,000줄씩 읽기(덩어리마다 읽기 전용 `TransactionTemplate`) → 표 쓰기 → `ExportFile` (기록은 T017) (research R2·R11)
- [x] T014 [US1] …/moa/api/controller/v1/admin/historyexport/ApiAdminHistoryExportController.java: 세 경로 `…/export`, 메서드마다 `@RequirePermission`, 목록 검색 요청 DTO + `format`, `produces` 없음, `@ApiResponse`로 200 형식, `Content-Type`·`Content-Disposition` (contracts, research R7)
- [x] T015 [US1] …/moa/common/config/SecurityConfig.java 노출 헤더에 `HttpHeaders.CONTENT_DISPOSITION`(공용, 기존 줄 1 변경, research R6 결정 11. 구현 PR 설명에 따로 적는다)
- [x] T016 [P] [US1] frontend: src/lib/download.ts(`saveBlob`, `fileNameFrom`, `EXPORT_MAX_ROWS`), src/api/history-export.ts(세 API, Blob 오류 → `ApiError`), src/api/index.ts 한 줄, src/types/history-export.ts, src/components/admin/export-menu.tsx, ko.json `historyExport.*` (contracts/screens.md, research R14)
- [x] T017 [US1] frontend: src/app/(admin)/admin/action-histories/page.tsx에 `ExportMenu`. src/app/(admin)/admin/login-histories/page.tsx, purge-logs/page.tsx에 `actions={<ExportMenu …/>}`와 import(haily, 추가만)

## Phase 4: User Story 2 - 내려받으면 작업 이력에 남는다 (P1)

- [x] T018 [US2] HistoryExportApplication: 파일을 다 만든 뒤 새 트랜잭션에서 `AdminActionHistoryService.record(AdminActionRecord.historyExport(…))`(작업자 `AccountSnapshotService.snapshotOf`, 조건 JSON, 실제 줄 수). 실패하면 파일을 주지 않는다 (spec FR-009·FR-010)
- [x] T019 [US2] …/moa/api/controller/v1/admin/actionhistory/response/AdminActionHistoryListResponse.java에 `historyExport` 칸, 작업 종류 거르기 (contracts "작업 이력 목록 응답")
- [x] T020 [US2] 계정 파기 때 조건 속 아이디(research R10 결정 10): `AdminActionHistoryService`·`AdminActionHistoryWriter.eraseAccount(userId, loginId)`가 `export_conditions`의 `actorLoginId`·`targetLoginId`·`loginId`가 같으면 그 값만 `"(파기된 계정)"`으로 바꾼다. `MemberPurgeApplication`이 파기 직전 아이디를 넘긴다
- [x] T021 [P] [US2] frontend: src/types/admin-action-history.ts `HISTORY_EXPORT`·`historyExport`, action-histories/page.tsx 종류 거르기·세부 칸, ko.json `adminActionHistory.actionTypes.HISTORY_EXPORT`·`detail.historyExport`

## Phase 5: User Story 3 - 한도를 넘으면 막고, 0줄은 빈 파일 (P2)

- [x] T022 [US3] HistoryExportService 한도 확인이 형식별 수치를 쓰는지, 0줄이면 머리 정보·칸 이름만 쓰고 기록하는지 HistoryExportApplication에서 맞춘다 (spec FR-006·FR-007)
- [x] T023 [P] [US3] frontend ExportMenu: `B801`이면 `historyExport.tooManyRows`(형식별 `EXPORT_MAX_ROWS`)

## Phase 6: User Story 4 - 그 이력을 볼 권한이 있는 관리자만 (P2)

- [x] T024 [US4] 컨트롤러 메서드별 권한이 목록 컨트롤러와 같은지 맞춘다(작업 이력 `ADMIN_ACTION_HISTORY_READ`, 접속 이력 `LOGIN_HISTORY_READ`, 파기 이력 `PURGE_LOG_READ`). 새 권한·메뉴 없음 (spec FR-008)

## Phase 7: 문서

- [x] T025 [P] specs/023-admin-action-history/spec.md FR-001 표에 "이력 내려받기", FR-005 세부, FR-011 거르기. data-model.md에 열 넷 (spec "다른 스펙 영향")
- [x] T026 [P] specs/005-admin-login-history/spec.md, specs/013-purge-log/spec.md에 내려받기 한 줄씩 (haily와 맞춘다)
- [x] T027 [P] specs/README.md 026 상태를 "구현됨 (담당: jeonggi4007)"으로
- [ ] T028 구현 PR 설명: 다른 담당 파일 목록(research R12), `SecurityConfig` 기존 줄 변경, 새 의존성·글꼴 라이선스(Apache-2.0, MPL-2.0, OFL 1.1)와 bootJar 크기 변화, quickstart 1-7 시간

## Phase 8: Tests (기능 코드가 끝난 뒤)

- [x] T029 [P] backend/src/test/java/com/moa/common/export/XlsxTableWriterTest.java 단위: 머리 정보 다섯 줄 + 빈 줄 + 칸 이름 + 줄, 숫자 칸, 10,000줄을 써도 창 밖 줄이 메모리에 없고 임시 파일을 지운다
- [x] T030 [P] backend/src/test/java/com/moa/common/export/PdfTableWriterTest.java 단위: 한글이 그대로 뽑히고 글꼴이 포함되며, 여러 쪽이면 쪽마다 칸 이름 줄과 "n / 전체"
- [x] T031 [P] backend/src/test/java/com/moa/api/service/historyexport/HistoryExportLabelsTest.java 단위: 서버 문구가 frontend/messages/ko.json의 같은 키 값과 같다 (research R8)
- [x] T032 backend/src/test/java/com/moa/api/HistoryExportAcceptanceTest.java (`@Tag("db")`, `@BeforeEach` `databaseCleaner.clean()`·`operator()` 도우미) `"US1-AC1 …"`~`"US1-AC7 …"`: 25줄 엑셀·PDF, 대상 없는 기록·파기 값, 접속 이력 실패·아이디, 파기 이력 조건, 드로어 링크 조건(`targetUserId`), 머리 정보. POI·`PdfTextExtractor`로 연다
- [x] T033 같은 파일 `"US2-AC1 …"`~`"US2-AC4 …"`: 기록 칸, 세 이력 기록, 작업 이력 자체를 받을 때 이번 기록이 파일에 없음, 작업자 파기 뒤 아이디만 지워지고 조건 속 같은 아이디는 "(파기된 계정)"(R10)
- [x] T034 같은 파일 `"US3-AC1 …"`~`"US3-AC4 …"`: PDF 2,001줄이면 400 `B801`·기록 없음, 좁히면 받음, 0줄 파일·기록
- [x] T035 같은 파일 `"US4-AC1 …"`~`"US4-AC4 …"`: 접속 이력 권한만 있는 운영자, 다른 두 API 403 A005·파일·기록 없음, 최고 관리자, 로그인 안 함 A001·회원 A005. `format` 잘못됨·`from` > `to` V001
- [x] T036 [P] frontend/tests/unit/history-export.dom.test.tsx: 세 화면의 메뉴(엑셀·PDF), 지금 조건이 요청에 실림(`page`·`size` 없음), 저장 이름, `B801` 형식별 안내, 받는 중 꺼짐 (US1-AC1·AC4·AC5, US3-AC1)
- [x] T037 [P] frontend/tests/unit/admin-action-histories.dom.test.tsx에 줄 추가: "이력 내려받기" 거르기와 세부 문장 (US2-AC1·AC2)
- [x] T038 백엔드 `./gradlew build`(ArchitectureTest 포함), 8081에서 `npm run gen:api` → `npm run check`. `ko.json`을 바꿨으므로 `npm run test:e2e` 전체를 돌려 dev의 기존 실패와 비교한다
- [ ] T039 quickstart.md를 사람이 직접 한다. 시험 계정 비밀번호가 필요하므로 에이전트는 하지 않는다(원칙 VI)

---

## AC ↔ 테스트

| AC | 테스트 |
|---|---|
| US1-AC1~AC7 | T032 (+T029·T030 파일 모양, T031 문구, T036 화면) |
| US2-AC1~AC4 | T033 (+T037 화면) |
| US3-AC1~AC4 | T034 (+T036 AC1 화면) |
| US4-AC1~AC4 | T035 |

19개 AC가 모두 테스트를 하나 이상 가진다.

## Dependencies & Execution Order

- Phase 1 → Phase 2 → US1 → US2 → (US3, US4) → Phase 7 → Phase 8
- US1의 Application·컨트롤러(T013·T014)는 Phase 2의 표 쓰기·Service에 기댄다
- US2 기록(T018)은 T009(023 기록 칸)와 T003(마이그레이션)에 기댄다
- Phase 8 테스트는 기능 코드가 다 끝난 뒤에 쓴다(`CLAUDE.md`)

## Parallel Example

```text
Phase 1: T002, T003
Phase 2: T004, T005
US1:    T010, T011, T012, T016
Phase 7: T025, T026, T027
Phase 8: T029, T030, T031, T036, T037
```

## Implementation Strategy

1. Phase 1~2와 US1로 세 이력을 두 형식으로 받는다 (MVP)
2. US2로 기록을 남긴다. 기록이 없으면 내보내기를 쓸 수 없으므로 US1과 같은 PR에 넣는다
3. US3·US4로 한도와 권한을 맞춘다
4. Phase 7 문서, Phase 8 테스트와 검사 뒤 구현 PR을 연다
