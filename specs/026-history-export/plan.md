# Implementation Plan: 이력 내보내기 (history-export)

**Branch**: `feat/026-history-export` | **Date**: 2026-12-27 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/026-history-export/spec.md`

## Summary

작업 이력·접속 이력·파기 이력의 목록 API 옆에 `GET …/export?format=xlsx|pdf&(지금 검색 조건)`을 둔다. 요청하면 바로 만들어 내려보내는 동기 방식이다. 먼저 조건에 맞는 줄 수를 세어 엑셀 10,000줄, PDF 2,000줄을 넘으면 `B801`로 막는다(기록 없음). 넘지 않으면 키셋으로 1,000줄씩 읽어 엑셀은 Apache POI 스트리밍(`SXSSFWorkbook`), PDF는 OpenPDF(가로 A4, 머리줄 반복, 쪽 번호, Noto Sans KR 글꼴)로 쓴다. 파일 맨 위에는 이력 이름·조건·만든 시각(Asia/Seoul)·만든 관리자 아이디·줄 수를 둔다. 파일을 다 만든 뒤 023 작업 이력에 새 종류 `HISTORY_EXPORT`(대상 계정 없음)를 같은 요청 안에서 남기고, 남기지 못하면 파일을 주지 않는다. 023 표에는 025처럼 칸 넷(`export_history`, `export_format`, `export_conditions`, `export_row_count`)을 더한다. 마이그레이션은 025의 `V29` 다음인 `V30`(구현 PR 직전 다시 확인)이다. 권한은 각 이력의 조회 권한 그대로다 ([research.md](./research.md) R1~R14).

## Technical Context

**Language/Version**: Java 21 (Spring Boot 4.1.2), TypeScript 5 (Next 16)

**Primary Dependencies**: moa 작업 이력(`AdminActionHistoryService`·`AccountSnapshotService`, 023), 접속 이력(`LoginHistoryService`, 005, haily·키트), 파기 이력(`PurgeLogService`, 013, haily), 키트 rbac(`@RequirePermission`), 새 라이브러리 Apache POI `poi-ooxml`(Apache-2.0), OpenPDF(MPL-2.0 또는 LGPL-2.1), 글꼴 Noto Sans KR(SIL OFL 1.1). 프론트 키트 관리 화면 부품(`ListPage`, `useListSearch`), 드롭다운 메뉴(`components/ui/dropdown-menu`)

**Storage**: 새 테이블 없음. `tb_admin_action_history`에 열 넷과 작업 종류 하나 ([data-model.md](./data-model.md)). 만든 파일은 저장하지 않는다

**Testing**: 인수 테스트 `HistoryExportAcceptanceTest` (MockMvc + Testcontainers MariaDB, `@Tag("db")`, PR CI). 받은 파일은 POI(`XSSFWorkbook`)와 OpenPDF(`PdfTextExtractor`)로 열어 본다. 단위 테스트 `XlsxTableWriterTest`, `PdfTableWriterTest`, `HistoryExportLabelsTest`(서버 문구가 `ko.json`과 같은지). 화면 dom 테스트(vitest + testing-library)

**Target Platform**: 웹 (백오피스)

**Project Type**: 웹 서비스 (모노레포 `backend/`, `frontend/`)

**Performance Goals**: 엑셀 10,000줄·PDF 2,000줄을 요청 한 번에 만든다. 기록 행은 1,000줄씩만 메모리에 둔다(R2). 만들기 시간은 구현 때 재고 quickstart에 적는다(목표: 엑셀 10,000줄 5초 안, PDF 2,000줄 10초 안)

**Constraints**: 다른 담당 파일은 더하기만(haily 접속·파기 이력 Reader·Service·화면, R12). `@GetMapping`에 `produces`를 두지 않는다(025에서 권한 오류 JSON이 깨질 뻔했다, R7). 025(PR #211, 대상 없는 작업 이력과 `V29`)는 dev에 병합됐다

**Scale/Scope**: 백엔드 새 도메인 `historyexport` 한 벌(enum 2, DTO, Service 1, 문구 1, Application 1, 컨트롤러 1), 표 쓰기 2(엑셀·PDF), 기존 Reader·Service 3쌍에 덩어리 조회, 023 기록 1종·열 4, 오류 코드 1, 마이그레이션 1, 글꼴 파일 1. 프론트 화면 3곳에 단추, 작업 이력 종류 1, API·타입, 내려받기 도우미, 문구. 테스트 인수 1 클래스 + 단위 3 + dom 1

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| 원칙 | 판정 | 근거 |
|---|---|---|
| I. 스펙이 먼저다 | 통과 | spec.md에 `[NEEDS CLARIFICATION]`이 없다. plan에서 정하라고 한 것(파일 이름, 글꼴, 라이브러리, 최대 줄 수, 처리 방식, 오류 코드)은 research R1~R7에 정했다 |
| II. AC마다 테스트 하나 | 통과 | AC 19개마다 테스트 하나 이상 (research R13, tasks.md "AC ↔ 테스트") |
| III. 키트를 따른다 | 통과 | 키트 rbac·관리 화면 부품을 그대로 쓴다. 키트 login-history의 엔터티·저장소는 바꾸지 않는다 |
| IV. 기존 기능은 제자리에서 고친다 | 통과 | 새 기능이라 새 폴더다. `023`·`005`·`013`은 구현 PR에서 제자리에서 고친다 (spec "다른 스펙 영향") |
| V. 테스트를 고쳐서 통과시키지 않는다 | 통과 | 기존 단언은 바꾸지 않는다. 작업 이력 종류 목록 단언이 있으면 023 spec을 먼저 고친 뒤 맞춘다 |
| VI. 시크릿을 다루지 않는다 | 통과 | 시크릿을 쓰지 않는다 |
| 기술 제약: `docs/db.md` | 통과 | 새 열 모두 COMMENT, 외래 키 없음, 인덱스 더하지 않음, 마이그레이션 번호는 PR 직전 (data-model.md) |
| 기술 제약: 목록 | 통과 | 목록 자체는 바뀌지 않는다. 내보내기는 목록의 조건과 순서를 그대로 쓴다 |

Phase 1 설계 뒤 다시 확인했다. 위반이 없다.

## Project Structure

### Documentation (this feature)

```text
specs/026-history-export/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/history-export-api.md
├── contracts/screens.md
└── tasks.md
```

### Source Code (repository root)

```text
backend/src/main/java/com/moa/
├── api/dto/historyexport/              ExportHistory, ExportFormat, ExportTable, ExportFile, ExportConditions (새)
├── api/service/historyexport/          HistoryExportService, HistoryExportLabels                  (새)
├── api/application/v1/historyexport/   HistoryExportApplication                                   (새)
├── api/controller/v1/admin/historyexport/ ApiAdminHistoryExportController + 요청 DTO 3            (새)
├── common/export/                      TableWriter, XlsxTableWriter, PdfTableWriter                (새)
├── api/repository/reader/loginhistory/ LoginHistoryReader.findChunk                    (haily, 더하기만)
├── api/service/loginhistory/           LoginHistoryService.getChunk                    (haily, 더하기만)
├── api/repository/reader/purgelog/     PurgeLogReader.findChunk                        (haily, 더하기만)
├── api/service/purgelog/               PurgeLogService.getChunk                        (haily, 더하기만)
├── api/repository/reader/actionhistory/ AdminActionHistoryReader.findChunk                         (더하기)
├── api/service/actionhistory/          AdminActionHistoryService.getChunk                          (더하기)
├── api/dto/actionhistory/              AdminActionType.HISTORY_EXPORT, AdminActionRecord.historyExport, AdminActionDetails (변경)
├── api/entity/actionhistory/           AdminActionHistory (열 4)                                  (변경)
├── api/controller/v1/admin/actionhistory/ 응답 DTO에 내려받기 칸                                   (변경)
├── common/config/                      SecurityConfig: 노출 헤더에 Content-Disposition (공용, 한 줄)
└── common/exception/                   ErrorCode.HISTORY_EXPORT_TOO_MANY_ROWS (B801)              (값 추가)
backend/src/main/resources/
├── fonts/NotoSansKR-Regular.ttf, fonts/OFL.txt                                                    (새)
└── db/migration/V30__history_export.sql                                                           (새, 번호는 PR 직전)
backend/build.gradle                    poi-ooxml, openpdf (공용, 두 줄)
backend/src/test/java/com/moa/
├── api/HistoryExportAcceptanceTest.java                                                           (새)
└── common/export/XlsxTableWriterTest.java, PdfTableWriterTest.java, api/service/historyexport/HistoryExportLabelsTest.java (새)

frontend/
├── src/app/(admin)/admin/action-histories/page.tsx                                             (단추, 종류·세부)
├── src/app/(admin)/admin/login-histories/page.tsx, purge-logs/page.tsx                        (haily, 단추 더하기만)
├── src/components/admin/export-menu.tsx                                                        (새, 내려받기 드롭다운)
├── src/lib/download.ts                                                                         (새, 파일 저장·이름·Blob 오류 읽기)
├── src/api/history-export.ts, src/api/index.ts                                                 (새, 한 줄 추가)
├── src/types/history-export.ts, src/types/admin-action-history.ts                              (새, 값 추가)
├── messages/ko.json                                                                            (문구 추가)
└── tests/unit/history-export.dom.test.tsx (새), admin-action-histories.dom.test.tsx (줄 추가)
```

**Structure Decision**: 기존 계층(Controller → Application → Service → Reader → Repository)과 도메인 패키지를 따른다. 내보내기는 새 도메인 `historyexport`다. 세 이력의 기록은 Application이 각 도메인 Service로 읽는다(Service는 다른 Service를 부르지 않는다, ArchitectureTest). 엑셀·PDF 표 쓰기는 이력을 모르는 일반 도구라 레이어 밖 `common/export`에 둔다(`common/purgelog`·`common/helper`처럼). 트랜잭션은 Application의 `TransactionTemplate`으로 덩어리마다 짧게 연다(R2).

## 다른 담당 코드

[research.md](./research.md) R12 표가 정본이다. haily 파일에 더하는 것은 2026-12-27에 승인받았다. 요약:

| 담당 | 파일 | 바뀌는 줄 |
|---|---|---|
| haily (키트 login-history) | `LoginHistoryReader`, `LoginHistoryService` | 덩어리 조회 메서드 하나씩 추가만 |
| haily | `PurgeLogReader`, `PurgeLogService` | 덩어리 조회 메서드 하나씩 추가만 |
| haily | `login-histories/page.tsx`, `purge-logs/page.tsx` | `ListPage`의 `actions`에 내려받기 메뉴 추가만. 두 화면에 지금 `actions`가 없어 속성 하나와 import 한 줄 |
| 공용 | `build.gradle` | 의존성 두 줄 추가 |
| 공용 | `SecurityConfig` | `setExposedHeaders` 목록에 `CONTENT_DISPOSITION` 하나 (기존 줄 1 변경, R6) |
| 공용 | `ErrorCode`, `ko.json`, `api/index.ts` | 추가만 |

`SecurityConfig`의 노출 헤더 줄은 더하기만이 아닌 유일한 공용 코드 변경이라 구현 PR 설명에 따로 적는다. 컨트롤러는 haily 파일(`ApiAdminLoginHistoryController`, `ApiAdminPurgeLogController`)을 고치지 않고 새 컨트롤러 하나에 세 경로를 둔다(R7).

## plan 결정 (2026-12-27 미리 정함)

1. 최대 줄 수: 엑셀 10,000줄, PDF 2,000줄. 넘으면 `B801`로 막고 기록하지 않는다 (R1)
2. 동기 방식. 큰 파일 비동기(만들고 알림)는 나중 (R2)
3. 엑셀은 POI `SXSSFWorkbook`, PDF는 OpenPDF (R3·R4)
4. PDF 글꼴 Noto Sans KR(TTF)을 resources에. 가로 A4, 머리줄 반복, 쪽 번호 (R5)
5. 파일 안 머리 정보: 이력 이름, 조건, 만든 시각(Asia/Seoul), 만든 관리자 아이디, 줄 수 (R6)
6. 파일 이름 `{history}-{yyyyMMdd-HHmm}.xlsx|pdf`, 영문만 (R6)
7. API `GET …/export?format=xlsx|pdf&…`, `produces` 없음 (R7)
8. 작업 종류 `HISTORY_EXPORT`, 023 표에 칸 넷(025 방식), `V30` (R9)
9. 1,000줄씩 키셋으로 읽어 쓰기 (R2)
10. 계정 파기 때 조건 속 같은 아이디를 "(파기된 계정)"으로 바꾼다. `eraseAccount(userId, loginId)` (R10, plan 뒤 결정)
11. `SecurityConfig` 노출 헤더에 `Content-Disposition`. 구현 PR 설명에 따로 적는다 (R6, plan 뒤 결정)

## Complexity Tracking

위반이 없어 비운다.
