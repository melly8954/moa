# Implementation Plan: 관리자 작업 이력 (admin-action-history)

**Branch**: `feat/023-admin-action-history` | **Date**: 2026-12-14 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/023-admin-action-history/spec.md`

## Summary

관리자의 계정 제재 작업 일곱 가지(정지·정지 변경·정지 해제·관리자 삭제·복구·잠금·잠금 해제)가 성공하면, 그 작업의 Application이 같은 트랜잭션 안에서 새 도메인 `actionhistory`의 기록 Service를 불러 `tb_admin_action_history`에 한 행(대상 계정마다)을 남긴다. 작업 전 상태는 Application이 읽어 판단하고, haily의 `UserAdminService` 기존 메서드·반환값은 바꾸지 않는다(행 잠금용 `lockRows`만 새로 더한다). 세부는 JSON이 아니라 이름 있는 열로 둔다. 1년 정리는 `NotificationCleaner` 모양(Scheduler → Application)으로 `Asia/Seoul` 04:55에 돌고 파기 이력(`ROW_DELETE`)을 남긴다. 회원 파기 때 대상·작업자 스냅샷과 사유를 지우고 파기 이력(`COLUMN_ERASE`)을 남긴다. 메뉴·권한·연결 화면·목록 화면은 `013` 파기 이력과 같은 방식이다 ([research.md](./research.md) R1~R13).

## Technical Context

**Language/Version**: Java 21 (Spring Boot 4.1.2), TypeScript 5 (Next 16)

**Primary Dependencies**: moa `UserSuspensionApplication`(021), `UserAdminApplication`(002·018), `MemberPurgeApplication`(018), 파기 이력(`PersonalDataPurgedEvent`, 013), 키트 rbac(`PermissionSource`, `PermissionGuard`), 연결 화면(`ScreenSource`), 프론트 키트 관리 화면 부품(`ListPage`, `SearchPanel`, `DataTable`, `useListSearch`), `useHasPermission`

**Storage**: MariaDB 새 테이블 `tb_admin_action_history`, `tb_menu` 행 하나 ([data-model.md](./data-model.md))

**Testing**: 인수 테스트 `AdminActionHistoryAcceptanceTest` (MockMvc + Testcontainers MariaDB, `@Tag("db")`, PR CI). 단위 테스트(정리기, 기록 Service). 화면 dom 테스트(vitest + testing-library)

**Target Platform**: 웹 백오피스

**Project Type**: 웹 서비스 (모노레포 `backend/`, `frontend/`)

**Performance Goals**: 해당 없음. 기록은 관리자 작업마다 한 행이다. 하루 수십~수백 행, 1년에 많아야 수만 행이다. 목록은 인덱스(R8)로 거른다

**Constraints**: 기록은 작업과 같은 트랜잭션(FR-002). haily 파일은 추가만이 원칙이고 기존 줄 변경은 R13 표에 이유를 적는다. 작업자 IP를 남기지 않는다. 사유는 개인정보로 다룬다

**Scale/Scope**: 백엔드 새 도메인 한 벌(엔터티, enum 2, 저장소, Reader, Writer, Service, Application, 컨트롤러, DTO), user 도메인 새 Service 1(`AccountSnapshotService`), 권한·연결 화면 각 1, 정리기 1, 마이그레이션 1, 기존 Application 3곳(021·002·018)에 기록 줄. 프론트 화면 1, 드로어 링크, API·타입, 문구. 테스트 인수 1 클래스 + 단위 2 + dom 1

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| 원칙 | 판정 | 근거 |
|---|---|---|
| I. 스펙이 먼저다 | 통과 | spec.md에 `[NEEDS CLARIFICATION]`이 없다. 2026-12-14 스펙 질문 결정(아이디 정확히 일치, 드로어 기간 1년, 해제·잠금·복구 사유 없음, 1년 정리의 파기 이력)은 spec 본문과 같다 |
| II. AC마다 테스트 하나 | 통과 | AC 24개마다 테스트 하나 이상 (R12, tasks.md Phase 8) |
| III. 키트를 따른다 | 통과 | 키트 rbac·menu·관리 화면 부품을 그대로 쓴다. 키트 정리기는 고치지 않는다 |
| IV. 기존 기능은 제자리에서 고친다 | 통과 | 새 기능이라 새 폴더다. `001`·`002`·`003`·`013`·`018`·`021`·`docs/privacy.md`는 구현 PR에서 제자리에서 고친다 (spec "다른 스펙 영향") |
| V. 테스트를 고쳐서 통과시키지 않는다 | 통과 | 메뉴·권한 목록을 단언하는 기존 테스트는 `001`·`003` 스펙을 먼저 고친 뒤 맞춘다 (R12) |
| VI. 시크릿을 다루지 않는다 | 통과 | 시크릿을 쓰지 않는다 |
| 기술 제약: `docs/db.md` | 통과 | 단수 `tb_admin_action_history`, `BaseTimeEntity` + `@HardDelete(reason)`, 이름 붙인 인덱스(64자 안), 모든 열 COMMENT, 외래 키 없음, 마이그레이션 번호는 PR 직전 (R11) |
| 기술 제약: 목록 | 통과 | 업무 목록 (FR-011): 서버 페이징, 쪽 번호, 조건과 쪽은 주소 |

Phase 1 설계 뒤 다시 확인했다. 위반이 없다.

## Project Structure

### Documentation (this feature)

```text
specs/023-admin-action-history/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/admin-action-histories.md
├── checklists/requirements.md
└── tasks.md
```

### Source Code (repository root)

```text
backend/src/main/java/com/moa/
├── api/entity/actionhistory/         AdminActionHistory                                        (새)
├── api/repository/jpa/actionhistory/ AdminActionHistoryRepository                              (새)
├── api/repository/reader/actionhistory/ AdminActionHistoryReader                               (새)
├── api/repository/writer/actionhistory/ AdminActionHistoryWriter                               (새)
├── api/service/actionhistory/        AdminActionHistoryService                                 (새)
├── api/service/user/                 AccountSnapshotService (새), UserSuspensionService.Suspended (변경)
├── api/dto/actionhistory/            AdminActionType, RestoreLock, AdminActionRecord, AdminActionDetails, AdminActionHistoryDto, AdminActionHistoryFilter (새)
├── api/dto/user/                     AccountSnapshot                                           (새)
├── api/application/v1/actionhistory/ AdminActionHistoryApplication                             (새)
├── api/application/v1/user/          UserSuspensionApplication·UserAdminApplication·MemberPurgeApplication (기록 줄)
├── api/controller/v1/admin/actionhistory/ ApiAdminActionHistoryController + 요청·응답 DTO     (새)
├── api/permission/                   AdminActionHistoryPermissions                             (새)
├── api/screen/                       AdminActionHistoryScreens                                 (새)
├── api/scheduler/                    AdminActionHistoryCleaner                                 (새)
└── common/purgelog/                  PurgeTarget.ADMIN_ACTION_HISTORY                          (값 추가)
backend/src/main/resources/
├── application.yaml                  app.admin-action-history (끝에 문서 추가)
└── db/migration/V<다음>__admin_action_history.sql                                             (새)
backend/src/test/java/com/moa/
├── api/AdminActionHistoryAcceptanceTest.java                                                   (새)
├── api/scheduler/AdminActionHistoryCleanerTest.java                                            (새)
└── api/service/actionhistory/AdminActionHistoryServiceTest.java                                (새)

frontend/
├── src/app/(admin)/admin/action-histories/page.tsx                                             (새)
├── src/app/(admin)/admin/users/user-drawer.tsx                                                 (링크 추가)
├── src/app/(admin)/admin/purge-logs/page.tsx                                                   (종류 추가)
├── src/api/admin-action-history.ts, src/api/index.ts                                           (새, 한 줄 추가)
├── src/types/admin-action-history.ts, src/types/purge-log.ts                                   (새, 값 추가)
├── messages/ko.json                                                                            (문구 추가)
└── tests/unit/admin-action-histories.dom.test.tsx                                              (새)
```

**Structure Decision**: 모노레포의 기존 백엔드 계층(Controller·Scheduler → Application → Service → Reader/Writer → Repository)과 도메인 패키지를 따른다. 작업 이력은 새 도메인 `actionhistory`이고, 다른 도메인 Application이 그 Service를 부른다(R3). 프론트는 `(admin)/admin` 아래 새 화면이고 `purge-logs`가 본보기다.

## 다른 담당 파일

[research.md](./research.md) R13 표가 정본이다. 요약:

| 담당 | 파일 | 바뀌는 줄 |
|---|---|---|
| haily | `UserAdminApplication` `lock`·`unlock`·`delete`·`deleteAll` | 추가만 |
| haily | `user-drawer.tsx`, `purge-logs/page.tsx` | 추가만 |
| haily | `PurgeTarget.java`, `types/purge-log.ts` | 기존 줄 1씩 변경 (enum 쉼표, 한 줄 유니언) |
| 공용 | `application.yaml`, `api/index.ts` | 추가만 |
| 공용 | `ko.json` | 추가만, `purgeLog.targets` 마지막 줄 쉼표 1 변경 |
| haily | `UserAdminService` | 추가만 (`lockRows` 메서드 1개) |

haily 파일 변경은 2026-12-14 승인을 받았고, 구현 PR에서 `.review/023-admin-action-history.patch`로 보인다.

## plan 질문 결정 (2026-12-14)

1. 잠금·잠금 해제에 행 잠금을 넣는다. `UserAdminService.lockRows(List<Long> ids)`를 새로 더하고(안에서 `lockForDelete`), Application은 `lockRows`를 쓴다 (research R4)
2. 관리자가 삭제한 관리자 계정은 파기되지 않아 작업자 아이디가 1년 정리 때까지 남는다. 알려진 한계로 적는다 (research R7, spec "알려진 한계")
3. 1년 정리는 `Asia/Seoul` 고정, `app.admin-action-history.cleanup-zone` (research R6)
4. haily 파일 변경 승인 (research R13)

## Complexity Tracking

위반이 없어 비운다.
