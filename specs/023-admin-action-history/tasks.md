---
description: "Task list for 023-admin-action-history"
---

# Tasks: 관리자 작업 이력 (admin-action-history)

**Input**: Design documents from `specs/023-admin-action-history/`

**Prerequisites**: [plan.md](./plan.md), [spec.md](./spec.md), [research.md](./research.md), [data-model.md](./data-model.md), [contracts/admin-action-histories.md](./contracts/admin-action-histories.md), [quickstart.md](./quickstart.md)

**Tests**: 원칙 II(AC마다 테스트 하나)에 따라 둔다. 저장소 규칙(`CLAUDE.md`)대로 기능 코드를 먼저 끝내고 테스트 작업은 맨 끝(Phase 9)에 둔다.

**Organization**: 사용자 스토리별로 나눈다. 경로는 저장소 루트 기준이다. 백엔드 패키지 루트 `backend/src/main/java/com/moa/`는 아래에서 `…/moa/`로 줄인다.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: 다른 파일이고 끝나지 않은 작업에 기대지 않아 함께 할 수 있다
- **[Story]**: 그 작업이 속한 사용자 스토리 (US1~US5)

---

## Phase 1: Setup

- [X] T001 backend/src/main/resources/db/migration/V<다음>__admin_action_history.sql을 만든다. 번호는 dev 마지막 + 1(2026-12-14 지금 V23)로 두고 PR 직전에 다시 본다(research R11). 머리 주석 `-- moa: 관리자 작업 이력 테이블과 관리 메뉴. 스펙 specs/023-admin-action-history (FR-001·FR-005·FR-009)`. `tb_admin_action_history`는 data-model.md 표 그대로(열·타입·NULL·COMMENT, 테이블 COMMENT `'관리자 작업 이력 (작업 시각: created_at)'`, 인덱스 6개). 같은 파일에 메뉴 행: `INSERT INTO tb_menu (parent_id, name, screen_key, icon, sort_order, enabled, audience, visibility, created_at, updated_at, created_by, updated_by) VALUES (10, '작업 이력', 'ADMIN_ACTION_HISTORIES', 'history', 50, TRUE, 'ADMIN', NULL, NOW(6), NOW(6), 1, 1)` (V6 파기 이력 행과 같은 모양)

---

## Phase 2: Foundational (모든 스토리가 기대는 것)

- [X] T002 [P] …/moa/api/dto/actionhistory/AdminActionType.java enum(컨트롤러가 entity 패키지를 쓸 수 없어 dto에 둔다, ArchitectureTest `controllersDoNotUseEntities`. `021`의 `SuspensionType`과 같다): `SUSPEND`, `SUSPENSION_CHANGE`, `SUSPENSION_RELEASE`, `ADMIN_DELETE`, `RESTORE`, `LOCK`, `UNLOCK` (각 값에 한국어 주석)
- [X] T003 [P] …/moa/api/dto/actionhistory/RestoreLock.java enum: `NONE`(잠금 없음), `UNLOCKED`(함께 풂), `KEPT`(그대로 둠)
- [X] T004 …/moa/api/entity/actionhistory/AdminActionHistory.java: `@Entity @Table(name = "tb_admin_action_history")`, `extends BaseTimeEntity`, `@HardDelete(reason = "보관 기간(1년)이 지난 작업 이력은 정리기가 지우고 파기 이력을 남긴다")`. 열은 data-model.md 그대로(`actor_login_id`·`target_login_id` "VARCHAR(50) NULL", `target_nickname` "VARCHAR(50) NULL", `target_nickname_tag` "CHAR(4) NULL", `reason` "VARCHAR(200) NULL", 정지 칸은 `SuspensionType`·`SuspensionPeriod` `@Enumerated(STRING)`, `restore_lock` `RestoreLock`). 공개 setter 없이 작업 종류별 정적 생성 메서드 7개(data-model.md "작업 종류별로 채우는 칸" 표대로 칸을 채우고 나머지는 null)만 둔다
- [X] T005 …/moa/api/repository/jpa/actionhistory/AdminActionHistoryRepository.java: 목록 검색(조건 모두 선택, `created_at desc, id desc`), `deleteCreatedBefore(LocalDateTime)`(bulk delete, 지운 수), `eraseTarget(Long userId, LocalDateTime now)`(target_login_id·target_nickname·target_nickname_tag·reason을 NULL, updated_at=now, 값이 하나라도 있던 행만, 바꾼 수), `eraseActor(Long userId, LocalDateTime now)`(actor_login_id NULL, 값이 있던 행만, 바꾼 수)
- [X] T006 [P] …/moa/api/repository/reader/actionhistory/AdminActionHistoryReader.java (목록 조회), …/moa/api/repository/writer/actionhistory/AdminActionHistoryWriter.java (`save`, `deleteCreatedBefore`, `eraseAccount`: eraseTarget + eraseActor 합)
- [X] T007 [P] …/moa/api/dto/actionhistory/AdminActionRecord.java: 기록 입력(작업 종류, 작업자 `AccountSnapshot`, 대상 `AccountSnapshot`, 사유, 세부). 작업 종류별 정적 생성 메서드로 받는 값을 강제한다
- [X] T008 …/moa/api/service/actionhistory/AdminActionHistoryService.java: `record(AdminActionRecord)`(엔터티 생성 메서드로 저장, 예외를 던지지 않는다), `deleteOlderThan(int days)`, `eraseAccount(Long userId)`, 목록 `getPage(조건, Pageable)`. 자기 도메인 Reader·Writer만 쓴다(ArchitectureTest)
- [X] T009 [P] …/moa/api/dto/user/AccountSnapshot.java (`userId`, `loginId`, `@Nullable nickname`, `@Nullable nicknameTag`)와 …/moa/api/service/user/AccountSnapshotService.java(새 파일): `snapshotOf(Long id)`, `snapshotsOf(Collection<Long> ids)`. `UserReader`·`UserProfileReader`만 쓴다. 프로필이 있으면 닉네임 = `tb_user.name`, 태그 = `tb_user_profile.nickname_tag`, 없으면 둘 다 null (research R5). 지운 계정·탈퇴 계정도 읽는다(삭제 직전, 복구 직후)
- [X] T010 [P] …/moa/common/purgelog/PurgeTarget.java에 `ADMIN_ACTION_HISTORY`(주석 "관리자 작업 이력 (specs/023-admin-action-history FR-012·FR-013)")를 더한다. 마지막 값 `LOGIN_FAILURE` 줄에 쉼표가 붙는다(haily 파일 기존 줄 1 변경, research R13)

**Checkpoint**: 기록 Service와 스냅샷이 있다. 아직 아무도 부르지 않는다

---

## Phase 3: User Story 1 - 제재 작업이 성공하면 작업 이력이 남는다 (Priority: P1) 🎯 MVP

**Goal**: 일곱 가지 작업이 성공하면 같은 트랜잭션에서 대상 계정마다 한 행이 남는다

**Independent Test**: 관리자로 각 작업을 한 번씩 하고 `tb_admin_action_history`를 본다

- [X] T011 [US1] …/moa/api/service/user/UserSuspensionService.java: `record Suspended`에 `@Nullable SuspensionDto previous`를 더하고, `suspend`가 바꾼 경우 찾은 이전 이력(`previous`)을 `SuspensionDto.from(...)`으로 넣는다. 바꾸지 않은 경우 null
- [X] T012 [US1] …/moa/api/application/v1/user/UserSuspensionApplication.java `suspend`: `transactionTemplate` 블록 안 `userSuspensionService.suspend(...)` 다음에 작업자·대상 스냅샷을 `accountSnapshotService.snapshotsOf(List.of(admin.userId(), userId))`로 읽고, `result.replaced()`면 `SUSPENSION_CHANGE`(새 정지 + `result.previous()`의 종류·기간), 아니면 `SUSPEND`(종류·기간·끝 시각)로 `adminActionHistoryService.record(...)`. 사유는 입력값
- [X] T013 [US1] 같은 파일 `release`: `userSuspensionService.release(...)`가 돌려주는 `SuspensionDto`를 받아 `SUSPENSION_RELEASE`(푼 정지의 종류·기간, 사유 null)로 기록. 메일 요청 다음 줄
- [X] T014 [US1] …/moa/api/service/user/UserAdminService.java(haily, 추가만, 승인 받음): `public void lockRows(List<Long> ids)`를 더한다. 안에서 기존 `lockForDelete(ids)`를 부르고 "없으면 R001, 있으면 ID 순으로 행 잠금"이라고 주석을 단다. 기존 메서드·반환값은 바꾸지 않는다. 같은 단계에서 …/moa/api/application/v1/user/UserAdminApplication.java(haily, 추가만): 필드 `AdminActionHistoryService adminActionHistoryService`, `AccountSnapshotService accountSnapshotService`를 더하고, private `recordAction(AuthPrincipal actor, Long targetId, AdminActionRecord 만들기)`나 `snapshotsOf(actor.userId(), targetId)`를 읽어 기록하는 도우미를 더한다
- [X] T015 [US1] …/moa/api/application/v1/user/UserAdminApplication.java `lock`(추가만): 첫 줄 `userAdminService.lockRows(List.of(id));`, `requireNotSuperAdmin(id);` 다음 `boolean wasLocked = userAdminService.get(id).locked();`, 맨 끝 `if (!wasLocked) { recordAction(actor, id, LOCK); }` (research R4)
- [X] T016 [US1] 같은 파일 `unlock`(추가만): `lock`과 같게 하고 `if (wasLocked)`일 때 `UNLOCK` 기록
- [X] T017 [US1] 같은 파일 `delete`(추가만): `userSuspensionService.requireNoPermanent(List.of(id));` 다음 `AccountSnapshot target = accountSnapshotService.snapshotOf(id);`, `adminDeletionNoticeService.requestDeleted(...)` 다음 `ADMIN_DELETE`(사유) 기록
- [X] T018 [US1] 같은 파일 `deleteAll`(추가만): `userSuspensionService.requireNoPermanent(targets);` 다음 `Map<Long, AccountSnapshot> snapshots = accountSnapshotService.snapshotsOf(targets);`와 작업자 스냅샷, 반복 안 마지막 줄에 대상마다 `ADMIN_DELETE` 기록(같은 사유·작업자)
- [X] T019 [US1] 같은 파일 `restore`(018, 내 줄 변경): `userAdminService.restore(...)` 직후 `boolean wasLocked = restored.locked();`, 잠금 처리 = `!wasLocked` → `NONE`, `unlock && wasLocked` → `UNLOCKED`, 그 밖 → `KEPT`. 메일 요청 다음 `RESTORE` 기록(사유 null). "잠금 해제" 기록은 따로 하지 않는다(FR-006)

**Checkpoint**: US1-AC1~AC9의 기록이 남는다

---

## Phase 4: User Story 2 - 실패했거나 아무것도 바뀌지 않은 작업은 남지 않는다 (Priority: P1)

**Goal**: 막힌 시도, 상태가 그대로인 성공, 범위 밖 작업은 남지 않고, 기록이 실패하면 작업도 되돌아간다

**Independent Test**: 막히는 작업과 무변화 작업을 한 뒤 행 수가 그대로인지 본다

- [X] T020 [US2] T012~T019의 기록 줄이 모두 예외가 날 수 있는 검사(`requireManageable`, `requireNotSuperAdmin`, `requireNoPermanent`, 서비스 예외) 뒤, 같은 트랜잭션 안에 있는지 다시 본다(FR-002·FR-003). `deleteAll`은 반복 전에 모든 검사가 끝나는지 본다
- [X] T021 [P] [US2] 범위 밖 지점에 기록 줄이 없는지 확인한다(FR-007): …/moa/api/application/v1/user/AccountRecoveryApplication.java(회원 스스로 복구), 정지 만료 처리(`UserSuspensionService`의 끝 시각 판단), `UserAdminApplication.create`·`resetPassword`·`changeRole`·`rename`

**Checkpoint**: US2-AC1~AC4가 코드상 맞다(확인은 Phase 9)

---

## Phase 5: User Story 3 - 권한 있는 관리자가 작업 이력을 목록으로 찾아본다 (Priority: P2)

**Goal**: "운영 > 작업 이력"에서 기간·종류·작업자·대상으로 찾는다. 보기만 한다

**Independent Test**: 기록을 넣고 권한별로 화면과 `GET /api/v1/admin/action-histories`를 본다

- [X] T022 [P] [US3] …/moa/api/permission/AdminActionHistoryPermissions.java(`PermissionSource`, `@Component`): `READ = "ADMIN_ACTION_HISTORY_READ"`, 정의 `("ADMIN_ACTION_HISTORY_READ", "작업 이력 조회", "작업 이력")`. `PurgeLogPermissions` 모양
- [X] T023 [P] [US3] …/moa/api/screen/AdminActionHistoryScreens.java(`ScreenSource`, `@Component`, `@Order(46)`): `ScreenDefinition.admin("ADMIN_ACTION_HISTORIES", "작업 이력", "/admin/action-histories", AdminActionHistoryPermissions.READ)`
- [X] T024 [P] [US3] …/moa/api/dto/actionhistory/AdminActionHistoryDto.java, AdminActionHistoryFilter.java(Service 조건), …/application/v1/actionhistory/query/AdminActionHistoryQuery.java(조건: from, to, actionType, actorLoginId, targetLoginId, targetUserId. `PurgeLogQuery` 자리)
- [X] T025 [US3] …/moa/api/application/v1/actionhistory/AdminActionHistoryApplication.java: `@Transactional(readOnly = true) getPage(query, pageable)`
- [X] T026 [US3] …/moa/api/controller/v1/admin/actionhistory/ApiAdminActionHistoryController.java와 요청·응답 DTO(AdminActionHistorySearchRequest, AdminActionHistoryListResponse): `@RequirePermission(AdminActionHistoryPermissions.READ)`, `GET /api/v1/admin/action-histories`, `page` `@Min(0)` 기본 0, `size` `@Min(1) @Max(100)` 기본 20, `from`이 `to`보다 늦으면 V001. 응답 모양은 contracts/admin-action-histories.md 그대로(`actor`, `target`, `details` 묶음, 지운 값은 null). GET 말고는 두지 않는다
- [X] T027 [P] [US3] frontend/src/types/admin-action-history.ts(새 파일, 응답·조건 타입), frontend/src/api/admin-action-history.ts(새 파일, `getPage`), frontend/src/api/index.ts에 import 1줄·항목 1줄(공용, 추가만)
- [X] T028 [US3] frontend/src/app/(admin)/admin/action-histories/page.tsx(새 파일): `purge-logs/page.tsx` 모양. `useListSearch({ defaults: { from: "", to: "", actionType: "", actorLoginId: "", targetLoginId: "", targetUserId: "", targetLabel: "" } })`, `PeriodFilter`, 작업 종류 `SelectFilter`(선택지 7개라 키트 규칙대로 선택 상자), 아이디 칸 둘(`KeywordFilter`), 칸·세부 글·"파기된 계정"·"-"는 contracts 화면 절 그대로. 머리 설명(FR-015)의 "사용자 관리"는 `/admin/users` 링크. `targetLabel`은 API에 보내지 않는다
- [X] T029 [US3] frontend/messages/ko.json에 `adminActionHistory` 묶음(제목, 설명, 칸 이름, 작업 종류 7개, 정지 종류·기간, 잠금 처리 3개, "파기된 계정", 칩 "대상 계정: {label}")을 더한다(공용, 추가만)

**Checkpoint**: US3-AC1~AC6을 화면과 API로 볼 수 있다

---

## Phase 6: User Story 4 - 사용자 관리 드로어에서 그 계정의 작업 이력으로 간다 (Priority: P3)

**Goal**: 드로어 링크로 그 계정에 걸러진 목록이 1년 기간으로 열린다

**Independent Test**: 드로어에서 링크를 눌러 주소와 칩을 본다

- [X] T030 [US4] frontend/src/app/(admin)/admin/action-histories/page.tsx에 대상 계정 칩: 주소에 `targetUserId`가 있으면 "대상 계정: {targetLabel}"을 보이고, 지우면 `targetUserId`·`targetLabel`을 주소에서 뺀다
- [X] T031 [US4] frontend/src/app/(admin)/admin/users/user-drawer.tsx(haily, 추가만): `useHasPermission("ADMIN_ACTION_HISTORY_READ")`일 때만 "이 계정의 작업 이력 보기" 링크. 주소 `/admin/action-histories?targetUserId={id}&targetLabel={loginId}&from={오늘-365일}&to={오늘}`(날짜는 `YYYY-MM-DD`, 기존 날짜 도우미를 쓴다). 문구는 ko.json `adminUsers` 쪽에 키 하나 추가

**Checkpoint**: US4-AC1·AC2를 화면에서 볼 수 있다

---

## Phase 7: User Story 5 - 기록은 1년 보관하고, 계정이 파기되면 개인정보만 지운다 (Priority: P3)

**Goal**: 1년 정리와 계정 파기 때 지우기, 둘 다 파기 이력을 남긴다

**Independent Test**: 오래된 기록과 파기 대상 계정을 만들고 정리를 돌린다

- [X] T032 [US5] …/moa/api/application/v1/actionhistory/AdminActionHistoryApplication.java에 `@Transactional deleteExpired(int retentionDays)`: 지운 뒤 `eventPublisher.publishEvent(PersonalDataPurgedEvent.byScheduler(PurgeTarget.ADMIN_ACTION_HISTORY, deleted))`, 지운 수를 돌려준다(`NotificationApplication.deleteExpired` 모양)
- [X] T033 [US5] …/moa/api/scheduler/AdminActionHistoryCleaner.java(새 파일): `@Value("${app.admin-action-history.retention-days:365}")`, `@Scheduled(cron = "${app.admin-action-history.cleanup-cron:0 55 4 * * *}", zone = "${app.admin-action-history.cleanup-zone:Asia/Seoul}")` (`MemberPurgeCleaner`와 같은 방식, research R6). 클래스 설명에 "서버 시간대와 상관없이 cleanup-zone(기본 Asia/Seoul)의 04:55". 지운 수만 로그
- [X] T034 [US5] backend/src/main/resources/application.yaml 끝에 `---` 문서(공용, 추가만): `# moa: 관리자 작업 이력 (specs/023-admin-action-history FR-012)`, `app.admin-action-history.retention-days: ${ADMIN_ACTION_HISTORY_RETENTION_DAYS:365}`, `cleanup-cron: ${ADMIN_ACTION_HISTORY_CLEANUP_CRON:0 55 4 * * *}`, `cleanup-zone: ${ADMIN_ACTION_HISTORY_CLEANUP_ZONE:Asia/Seoul}`
- [X] T035 [US5] …/moa/api/application/v1/user/MemberPurgeApplication.java `purge`(018, 내 파일): `refreshTokenEraser.deleteAllOf(userId);` 다음 `int erased = adminActionHistoryService.eraseAccount(userId);`, `erased > 0`이면 `new PersonalDataPurgedEvent(PurgeTarget.ADMIN_ACTION_HISTORY, PurgeMethod.COLUMN_ERASE, erased, null, userId)`를 낸다. 클래스 설명의 순서 목록에 한 단계 더한다
- [X] T036 [P] [US5] 파기 이력 화면에 새 종류: frontend/src/app/(admin)/admin/purge-logs/page.tsx `TARGETS`에 `"ADMIN_ACTION_HISTORY"` 한 줄(haily, 추가만), frontend/src/types/purge-log.ts `PurgeTarget` 한 줄 유니언 끝에 값(haily, 기존 줄 1 변경), frontend/messages/ko.json `purgeLog.targets.ADMIN_ACTION_HISTORY` "관리자 작업 이력"(`LOGIN_FAILURE` 줄에 쉼표, 기존 줄 1 변경)

**Checkpoint**: US5-AC1~AC3이 코드상 맞다

---

## Phase 8: Polish (문서·다른 스펙)

- [X] T037 [P] 다른 스펙을 제자리에서 고친다(원칙 IV, spec "다른 스펙 영향"): specs/001-admin-menus/spec.md(FR-001 메뉴 표, US1-AC1 운영 메뉴 목록, FR-008 연결 화면 표), specs/002-admin-users/spec.md(잠금·잠금 해제·관리자 삭제 기록 줄, 드로어 링크), specs/003-admin-roles/spec.md(권한 목록 "작업 이력 조회"), specs/013-purge-log/spec.md(FR-002 대상 종류), specs/018-member-withdrawal/spec.md(삭제·복구 기록, 회원 파기 때 지우기), specs/021-member-suspension/spec.md(정지 기록 줄, 정지 이력과의 관계). haily 담당 스펙은 고친 줄을 PR 설명에 적어 확인받는다
- [X] T038 [P] docs/privacy.md "보관 기간 표"에 한 줄 더한다(팀 공용, 더하기만): 관리자 작업 이력 (작업 종류·시각·작업자·대상 계정 번호, 그때 아이디·닉네임#태그, 사유) | `tb_admin_action_history` (`023`) | 1년, 계정 파기 때 아이디·닉네임#태그·사유 | 행 삭제, 개인정보 열 삭제 | 구현됨 (`AdminActionHistoryCleaner`, `MemberPurgeApplication`). 관리자가 삭제한 관리자 계정은 파기되지 않아 작업자 아이디가 1년까지 남는다(spec "알려진 한계")
- [X] T039 [P] specs/README.md 023 상태를 "구현됨 (담당: jeonggi4007)"으로
- [ ] T040 frontend/에서 local 백엔드를 띄운 채 `npm run gen:api`로 frontend/src/types/schema.d.ts를 다시 만든다
- [X] T041 .review/023-admin-action-history.patch(커밋하지 않음): haily 파일(`UserAdminApplication.java`, `UserAdminService.java`(`lockRows`), `user-drawer.tsx`, `purge-logs/page.tsx`, `PurgeTarget.java`, `purge-log.ts`)과 공용 파일(`application.yaml`, `api/index.ts`, `ko.json`)의 diff, 머리에 파일별 원래 작성자와 기존 줄을 바꾼 이유 표

---

## Phase 9: Tests (맨 끝, `CLAUDE.md`)

**Purpose**: AC마다 테스트 하나 (원칙 II). 인수 테스트(`dbTest`)·e2e는 PR CI가 돌린다

- [X] T042 [US1] backend/src/test/java/com/moa/api/AdminActionHistoryAcceptanceTest.java(`@Tag("db")`, `SuspensionAcceptanceSupport` 상속)를 만들고 `@DisplayName("US1-AC1 …")`~`"US1-AC9 …"` 하나씩. AC1·AC2·AC3은 정지 API, AC4·AC5는 `adminDelete`·`/bulk-delete`(회원 둘 + 관리자 계정 하나), AC6·AC7은 삭제 뒤 `restore`(`unlock` 참·거짓, 잠금 있음·없음), AC8은 운영자 계정 잠금(닉네임·태그 null), AC9는 잠금 해제. 각 행의 칸을 data-model.md "작업 종류별로 채우는 칸"대로 단언한다
- [X] T043 [US2] 같은 파일 `"US2-AC1 …"`(영구 정지 섞인 한꺼번에 지우기 A407 + 권한 없음 403 + 다룰 수 없는 계정 → 행 수 그대로), `"US2-AC2 …"`(이미 잠긴 계정 잠금·안 잠긴 계정 잠금 해제가 2xx인데 행 없음), `"US2-AC3 …"`(회원 스스로 복구, 끝 시각이 지난 정지, 사용자 만들기·비밀번호 초기화·역할 변경 → 행 없음), `"US2-AC4 …"`(`@MockitoSpyBean AdminActionHistoryWriter`가 `save`에서 예외 → 정지 요청 5xx, `tb_user_suspension` 없음, 우편함에 정지 메일 없음)
- [X] T044 [US3] 같은 파일 `"US3-AC1 …"`(최고 관리자 목록 최신순·쪽·칸), `"US3-AC2 …"`(기간·종류·작업자 아이디·대상 아이디 AND, 아이디는 정확히 같은 것만), `"US3-AC3 …"`(`ADMIN_ACTION_HISTORY_READ`만 묶은 역할의 운영자: 관리 메뉴 운영 아래 파기 이력 다음 "작업 이력", 목록 200), `"US3-AC4 …"`(권한 없는 운영자 403, 메뉴에 없음), `"US3-AC5 …"`(같은 주소의 POST·PUT·PATCH·DELETE가 405, 행 그대로), `"US3-AC6 …"`(대상 파기 뒤 응답의 대상 `loginId`·`nickname`·`nicknameTag`·`reason`이 null이고 나머지 그대로)
- [X] T045 [US4] 같은 파일 `"US4-AC1 …"`: `targetUserId`로 걸러 그 계정 기록만, 같은 아이디를 나중에 다른 계정이 써도 섞이지 않는다
- [X] T046 [US5] 같은 파일 `"US5-AC1 …"`(366일 전 2건·364일 전 1건 + `AdminActionHistoryCleaner.deleteExpired()` → 2건 삭제, `tb_purge_log`에 ADMIN_ACTION_HISTORY·ROW_DELETE·2·SCHEDULER), `"US5-AC2 …"`(관리자 삭제 31일 전으로 돌리고 `MemberPurgeApplication.purgeDue()` → 대상 칸·사유 NULL, 나머지 남음, `tb_purge_log`에 ADMIN_ACTION_HISTORY·COLUMN_ERASE), `"US5-AC3 …"`(작업한 운영자를 역할 변경으로 회원으로 바꾸고 관리자 삭제 뒤 31일 → 파기 → 작업자 아이디 NULL, research R7)
- [X] T047 [P] [US5] backend/src/test/java/com/moa/api/scheduler/AdminActionHistoryCleanerTest.java 단위 테스트: 설정 이름·기본값(`retention-days` 365, `cleanup-cron` `0 55 4 * * *`, `cleanup-zone` `Asia/Seoul`)과 Application에 보관 일수를 넘기는지
- [X] T048 [P] [US1] backend/src/test/java/com/moa/api/service/actionhistory/AdminActionHistoryServiceTest.java 단위 테스트: 작업 종류별로 채우는 칸이 data-model.md 표와 같고 나머지는 null(US1-AC1~AC9의 세부 규칙 보조)
- [X] T049 [P] frontend/tests/unit/admin-action-histories.dom.test.tsx: `"US3-AC1 …"`(칸과 세부 글), `"US3-AC6 …"`("파기된 계정", 사유 "-"), `"US4-AC1 …"`(드로어 링크 주소에 targetUserId·targetLabel·1년 기간, 목록 화면 칩과 칩 지우기), `"US4-AC2 …"`(권한 없으면 드로어에 링크 없음). input-otp 등 jsdom 보완이 필요하면 기존 테스트 방식을 따른다
- [X] T050 [P] 메뉴·권한 목록을 단언하는 기존 테스트(backend/src/test/java/com/moa/api/AdminMenusAcceptanceTest.java, AdminRolesAcceptanceTest.java, frontend/e2e의 운영 메뉴 확인)를 T037로 `001`·`003` 스펙을 먼저 고친 뒤 "작업 이력"을 파기 이력 다음에 더해 맞춘다(원칙 V)
- [ ] T051 backend/에서 `./gradlew spotlessApply`, `./gradlew build`, frontend/에서 `npm run format`, `npm run check`. dev를 병합해 T001 번호를 정하고 `bash scripts/check-migration-numbers.sh`, `bootRun`으로 한 번 띄워 Flyway·`ddl-auto: validate` 통과를 본다(`docs/db.md`). dbTest·e2e는 로컬에서 돌리지 않는다(`CLAUDE.md`)
- [ ] T052 quickstart.md를 사람이 직접 한다. 시험 계정 비밀번호가 필요하므로 에이전트는 하지 않는다(원칙 VI)

---

## AC ↔ 테스트

| AC | 테스트 |
|---|---|
| US1-AC1~AC9 | T042 (+T048 세부 규칙) |
| US2-AC1~AC4 | T043 |
| US3-AC1~AC6 | T044 (+T049 AC1·AC6 화면) |
| US4-AC1 | T045, T049 |
| US4-AC2 | T049 |
| US5-AC1~AC3 | T046 (+T047 정리기 설정) |

24개 AC가 모두 테스트를 하나 이상 가진다.

## Dependencies & Execution Order

- Phase 1 → Phase 2 → US1 → US2 → (US3, US5) → US4 → Phase 8 → Phase 9
- US2는 US1의 기록 줄을 점검하므로 US1 뒤다
- US3은 Phase 2에만 기댄다(목록은 기록이 없어도 만든다). US4는 US3 화면에 기댄다
- US5의 정리(T032~T034)는 Phase 2에만, 파기 연동(T035)은 Phase 2와 T008에 기댄다
- US1 안: T011 → T012, T014(`lockRows`·필드·도우미) → T015~T018, T019는 T014 뒤
- Phase 9 테스트는 기능 코드가 다 끝난 뒤에 쓴다(`CLAUDE.md`)

## Parallel Example

```text
Phase 2: T002, T003, T006, T007, T009, T010
US3:    T022, T023, T024, T027
US5:    T036 (프론트), T032~T034 (백엔드)와 함께
Phase 8: T037, T038, T039
Phase 9: T047, T048, T049, T050
```

## 2026-12-27 더함: 로그인 실패 잠금 풀기 (`019` US7·FR-026)

- [X] T053 FR-001에 "로그인 실패 잠금 풀기"(`LOGIN_FAILURE_UNLOCK`)를 더한다. 작업은 `019` tasks Phase 13(T077~T085)이 한다: enum·생성 메서드·`V24` COMMENT, 작업 이력 화면 선택지와 이름 문구

## 2026-12-27 더함: 탈퇴 신청·탈퇴 취소 (`018` US6·FR-032·FR-033)

- [ ] T054 FR-001에 "탈퇴 신청"(`WITHDRAWAL_REQUEST`)·"탈퇴 취소"(`WITHDRAWAL_CANCEL`), 작업자가 본인인 기록, 머리 설명(FR-015)을 더한다. 작업은 `018` tasks Phase 12(T089~T097)가 한다

## Implementation Strategy

1. Phase 1~2와 US1·US2로 기록이 정확히 남게 한다 (MVP: 제재 책임 추적)
2. US3으로 목록 화면을, US4로 드로어 링크를 더한다
3. US5로 1년 정리와 파기 연동을 더한다
4. Phase 8 문서, Phase 9 테스트와 검사 뒤 구현 PR을 연다
