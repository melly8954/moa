# Research: 관리자 작업 이력 (admin-action-history)

**Date**: 2026-12-14 | **Spec**: [spec.md](./spec.md)

코드는 `origin/dev` 9f6555d 기준으로 읽었다.

## R1. 공용 기록을 새로 둔다 (결정 1)

- **Decision**: 새 테이블 `tb_admin_action_history`에 작업 한 번·대상 계정 하나를 한 행으로 남긴다. `021` 정지 이력(`tb_user_suspension_history`), `018` 삭제 사유(`tb_user.deleted_reason`·`deleted_by`)는 그대로 둔다
- **Rationale**: 잠금·잠금 해제·복구는 지금 모을 기록이 없다. `deleted_reason`은 복구 때 지워지고, 정지 이력은 회원 파기 때 행째 지워져 1년을 지킬 수 없다. 여러 표를 합쳐 거르고 쪽을 나누는 쿼리도 무겁다
- **Alternatives considered**: 기존 기록을 화면에서 합쳐 보이기 → 위 이유로 버림. 정지 이력에 작업 이력을 합치기 → 목적(회원별 정지 상태 대 관리자 작업 추적)과 보관 규칙이 달라 버림

## R2. 세부는 열로 둔다

- **Decision**: 세부를 JSON 하나가 아니라 이름 있는 열(모두 NULL 가능)로 둔다: `suspension_type`, `suspension_period`, `suspension_ends_at`, `previous_suspension_type`, `previous_suspension_period`, `restore_lock` ([data-model.md](./data-model.md))
- **Rationale**
  - 세부 칸은 여섯 개로 정해져 있고 작업 종류마다 쓰는 칸이 고정이다(spec FR-005). 바뀔 일이 적다
  - 열이면 enum 값을 `VARCHAR`로 두는 `docs/db.md` 규칙을 그대로 따르고, `ddl-auto: validate`가 엔터티와 맞는지 본다. JSON은 MariaDB에서 `LONGTEXT` 별칭이라 형식 검사가 없다
  - 지금 스키마에 JSON 열이 없다. 처음 들이면 엔터티 변환기·테스트·문서가 함께 늘어난다
  - 개인정보(사유)는 따로 열이라 파기 때 그 열만 지운다(R7). 세부에는 개인정보가 없다
- **Alternatives considered**: `details JSON` 한 칸 → 새 작업 종류를 더할 때 마이그레이션이 필요 없다는 장점뿐이다. 이 스펙은 범위를 일곱 종류로 닫았다(FR-007). 범위가 넓어지면 그때 다시 본다

## R3. 계층과 도메인 (ArchitectureTest)

- **Decision**: 새 도메인 `actionhistory`를 둔다
  - `api.entity.actionhistory.AdminActionHistory` (`BaseTimeEntity`, `@HardDelete`)
  - `api.repository.jpa.actionhistory.AdminActionHistoryRepository`
  - `api.repository.reader.actionhistory.AdminActionHistoryReader`(목록), `api.repository.writer.actionhistory.AdminActionHistoryWriter`(저장, 1년 삭제, 파기 지우기)
  - `api.service.actionhistory.AdminActionHistoryService`(기록, 목록, 정리, 파기 지우기)
  - `api.application.v1.actionhistory.AdminActionHistoryApplication`(목록 조회, 1년 정리)
  - 기록은 각 작업의 Application이 `AdminActionHistoryService.record(...)`를 같은 트랜잭션 안에서 부른다
- **Rationale**: `ArchitectureTest`는 "Application이 여러 Service(다른 도메인 포함)를 한 트랜잭션으로 조합한다"를 허용한다(`layers`: Service는 Application만 부른다). `UserSuspensionApplication`·`UserAdminApplication`·`MemberPurgeApplication`(user 도메인)이 `actionhistory` Service를 부르는 것은 규칙에 맞다. Service끼리 부르지 않고(`servicesDoNotCallServices`), 기록 Service는 자기 도메인 Reader·Writer만 쓴다(`servicesUseOwnDomainReaderWriter`). 트랜잭션은 Application에만 있다. 기록 Service는 예외를 던지지 않는다
- **스냅샷 읽기**: 기록 Service는 user 테이블을 읽을 수 없다(자기 도메인만). 그래서 user 도메인에 새 Service `AccountSnapshotService`(새 파일)를 두고 Application이 먼저 스냅샷을 읽어 기록 Service에 넘긴다. `UserReader`·`UserProfileReader`(user 도메인)만 쓴다
- **Alternatives considered**: 이벤트(`ApplicationEvent`)로 기록 → 같은 트랜잭션 보장(FR-002)을 리스너 설정에 기대게 되고, 무엇을 기록했는지 Application에서 안 보인다. 직접 부르기로 한다

## R4. 기록 지점과 "상태가 바뀌었는지" (FR-001·FR-004, 결정 3)

`UserAdminService`(haily) 기존 메서드와 반환값은 바꾸지 않는다. 판단은 Application에서 작업 전에 읽은 상태로 한다. 행 잠금은 `UserAdminService`에 새로 더하는 `lockRows(List<Long> ids)`(추가만, 안에서 기존 `lockForDelete`를 부른다)로 한다 (2026-12-14 plan 질문 결정 1, haily 승인).

| 작업 | 파일·메서드 | 기록 줄과 판단 | 줄 종류 |
|---|---|---|---|
| 정지·정지 변경 | `UserSuspensionApplication.suspend` | `transactionTemplate` 블록 안, `userSuspensionService.suspend` 다음에 스냅샷을 읽고 기록. `result.replaced()`면 "정지 변경". 바뀌기 전 정지는 `UserSuspensionService.Suspended`에 `previous`(`@Nullable SuspensionDto`)를 더해 받는다(그 메서드가 이미 바뀌기 전 이력을 찾는다) | 내 파일, 변경 |
| 정지 해제 | `UserSuspensionApplication.release` | `userSuspensionService.release(...)`가 돌려주는 푼 정지를 받아 기록. 정지 중이 아니면 서비스가 B001로 막으므로 상태 판단이 따로 필요 없다 | 내 파일, 변경 |
| 잠금 | `UserAdminApplication.lock` | 첫 줄에 `userAdminService.lockRows(List.of(id));`(행 잠금. 동시에 둘이 잠글 때 둘 다 "안 잠김"으로 읽지 않게), `requireNotSuperAdmin(id);` 다음에 `boolean wasLocked = userAdminService.get(id).locked();`, 맨 끝에 `if (!wasLocked) { recordAction(...); }` | haily 파일, 추가만 |
| 잠금 해제 | `UserAdminApplication.unlock` | 위와 같고 `if (wasLocked)` | haily 파일, 추가만 |
| 관리자 삭제 | `UserAdminApplication.delete` | `userSuspensionService.requireNoPermanent(...)` 다음에 `AccountSnapshot target = accountSnapshotService.snapshotOf(id);`(지우면 일반 조회에서 빠지므로 먼저 읽는다), `adminDeletionNoticeService.requestDeleted(...)` 다음에 기록 | haily 메서드에 추가만 |
| 한꺼번에 지우기 | `UserAdminApplication.deleteAll` | 반복 전에 `Map<Long, AccountSnapshot> snapshots = accountSnapshotService.snapshotsOf(targets);`, 반복 안 마지막 줄에 대상마다 기록. 하나라도 막히면 반복 전에 예외라 기록 없음(US2-AC1) | 추가만 |
| 복구 | `UserAdminApplication.restore` | `userAdminService.restore(...)` 직후 `restored.locked()`로 잠금 상태를 읽어 `restoreLock`(NONE·UNLOCKED·KEPT)을 정하고, 메일 요청 다음에 기록 | 018 줄(내 것), 변경 |

- 공용 기록 줄은 `UserAdminApplication`에 private 메서드 `recordAction(...)` 하나를 더해 모은다(추가만). 필드 `AdminActionHistoryService`, `AccountSnapshotService`를 더한다(`@RequiredArgsConstructor`라 필드 추가만)
- `lockRows`는 "없으면 R001, 있으면 ID 순으로 행 잠금"이다. 기존 `lockForDelete`가 같은 일을 하지만 이름이 삭제 전용이라, 잠금·잠금 해제는 새 이름을 쓴다. 기존 `lockForDelete`와 그 호출(`delete`·`deleteAll`)은 그대로 둔다
- 작업자 스냅샷도 `AccountSnapshotService`로 읽는다(`AuthPrincipal`에는 계정 번호뿐이다)

## R5. 스냅샷 값 (FR-005)

- 아이디: `tb_user.login_id`
- 닉네임#태그: 프로필(`tb_user_profile`)이 있는 계정만. 닉네임은 `tb_user.name`(회원은 이름이 곧 닉네임, `UserAdminService` 이름 바꾸기 참조), 태그는 `tb_user_profile.nickname_tag`. 프로필이 없는 관리자 계정은 둘 다 비운다(관리자 계정의 `name`은 사람 이름이라 넣지 않는다)
- 작업자는 아이디만 둔다(spec Assumptions)

## R6. 1년 정리 (FR-012, 결정 7)

- **Decision**: `api.scheduler.AdminActionHistoryCleaner`(새 파일)가 `@Scheduled(cron = "${app.admin-action-history.cleanup-cron:0 55 4 * * *}")`로 `AdminActionHistoryApplication.deleteExpired(retentionDays)`를 부른다. Application(`@Transactional`)이 지우고 `PersonalDataPurgedEvent.byScheduler(PurgeTarget.ADMIN_ACTION_HISTORY, deleted)`를 낸다. 0건이면 기록기가 남기지 않는다(`PurgeLogRecorder`, `013` FR-003)
- 설정(`application.yaml` 끝에 문서 하나 더하기): `app.admin-action-history.retention-days: ${ADMIN_ACTION_HISTORY_RETENTION_DAYS:365}`, `cleanup-cron: ${ADMIN_ACTION_HISTORY_CLEANUP_CRON:0 55 4 * * *}`, `cleanup-zone: ${ADMIN_ACTION_HISTORY_CLEANUP_ZONE:Asia/Seoul}`
- 시각: 04:55. 본문 이미지(04:50)와 알림(05:00) 사이, 파기 이력 정리(05:10)보다 앞이다
- 시간대: `Asia/Seoul` 고정 (2026-12-14 plan 질문 결정 3). 회원 파기(`MemberPurgeCleaner`)·문의 정리(`InquiryCleaner`)와 같게 `@Scheduled(cron = "${app.admin-action-history.cleanup-cron:0 55 4 * * *}", zone = "${app.admin-action-history.cleanup-zone:Asia/Seoul}")`로 서버 시간대와 상관없이 그 시각에 돈다. 설정 `cleanup-zone: ${ADMIN_ACTION_HISTORY_CLEANUP_ZONE:Asia/Seoul}`. 지울 기준 시각(지금 - 365일)은 다른 정리와 같이 서버 시각으로 잰다
- 여러 서버: 같은 조건의 삭제라 같이 돌아도 결과가 같다. 건수는 서버마다 나뉘어 기록될 수 있다(`013` Edge Cases)
- **Alternatives considered**: 키트 `LoginHistoryCleaner`처럼 정리기 안에 `@Transactional`과 저장소 호출을 두기 → moa 계층 규칙(Scheduler → Application)에 맞추려고 `NotificationCleaner` 모양을 따른다

## R7. 계정 파기 연동 (FR-013, 결정 6)

- **위치**: `MemberPurgeApplication.purge`(018, 내 파일). `memberPurgeService.eraseIfDue(...)`가 참일 때, 리프레시 토큰을 지운 다음 `int erased = adminActionHistoryService.eraseAccount(userId);`. 같은 `transactionTemplate` 안이라 실패하면 그 회원의 파기도 되돌아간다
- **지우는 것**: 대상이 그 계정인 행의 `target_login_id`·`target_nickname`·`target_nickname_tag`·`reason`을 NULL로, 작업자가 그 계정인 행의 `actor_login_id`를 NULL로. 행과 계정 번호·세부는 남긴다
- **파기 이력**: `erased > 0`이면 `new PersonalDataPurgedEvent(PurgeTarget.ADMIN_ACTION_HISTORY, PurgeMethod.COLUMN_ERASE, erased, null, userId)`를 낸다. 건수는 값을 지운 행 수다. 회원 파기(`MEMBER`) 이벤트는 그대로 따로 난다
- **관리자 계정이 파기되는 경로**: 회원 파기 대상은 `withdrawn_at`이 지난 계정과 `role = 'USER'`인 관리자 삭제 계정이다(`MemberPurgeRepository.DUE`). 관리자 계정(ADMIN)이 관리자 삭제되면 파기되지 않는다. 하지만 관리자 계정을 역할 변경(`002`)으로 회원(USER)으로 바꾼 뒤 탈퇴하거나 관리자 삭제되면 파기된다. 그래서 작업자 스냅샷 지우기(US5-AC3)는 실제로 일어나는 경로다. 인수 테스트는 "작업한 관리자를 회원으로 바꾼 뒤 지우고 30일이 지나 파기"로 만든다
- **알려진 한계** (2026-12-14 plan 질문 결정 2): 관리자 계정(ADMIN)이 관리자 삭제되면 회원 파기 대상이 아니라 파기되지 않는다. 그 계정이 작업자인 기록의 작업자 아이디는 1년 정리 때까지 남는다. 따로 파기 규칙을 만들지 않고 spec "알려진 한계"와 구현 PR의 `docs/privacy.md` 보관 기간 표 설명에 적는다

## R8. 목록 API (FR-011)

- `GET /api/v1/admin/action-histories` ([contracts/admin-action-histories.md](./contracts/admin-action-histories.md)). `@RequirePermission(AdminActionHistoryPermissions.READ)`
- 조건: `from`, `to`(날짜), `actionType`, `actorLoginId`, `targetLoginId`(정확히 같음, 2026-12-14 결정), `targetUserId`(드로어 링크), `page`, `size`(1~100, 기본 20). `from`이 `to`보다 늦으면 V001(`013`과 같다)
- 고치거나 지우는 API는 만들지 않는다(US3-AC5). 다른 메서드는 스프링 기본대로 405
- 인덱스: 기본 목록과 정리는 `created_at`, 종류 거르기는 `(action_type, created_at)`, 아이디 거르기는 `(actor_login_id, created_at)`·`(target_login_id, created_at)`, 드로어 링크와 파기 지우기는 `(target_user_id, created_at)`·`(actor_user_id)`

## R9. 메뉴·권한·연결 화면 (FR-009·FR-010, `013`과 같게)

- 권한: `api.permission.AdminActionHistoryPermissions`(새 파일, `PermissionSource`): `ADMIN_ACTION_HISTORY_READ` "작업 이력 조회", 묶음 "작업 이력"
- 연결 화면: `api.screen.AdminActionHistoryScreens`(새 파일, `ScreenSource`, `@Order(46)`): `ScreenDefinition.admin("ADMIN_ACTION_HISTORIES", "작업 이력", "/admin/action-histories", READ)`
- 메뉴: 새 마이그레이션에 `INSERT INTO tb_menu (parent_id 10, '작업 이력', 'ADMIN_ACTION_HISTORIES', 'history', sort_order 50, enabled TRUE, audience 'ADMIN', ...)`. 운영 아래 파기 이력(40) 다음
- 최고 관리자는 `PermissionGuard`가 모든 권한을 주므로 따로 넣지 않는다
- **읽기 전용 정지 허용 목록(`021` `ReadOnlyAllowListTest`)**: 그 검사는 사용자용 쓰기 API(관리 API 밖, GET·HEAD·OPTIONS 밖)만 모은다. 새 API는 관리 API이고 GET뿐이라 분류 대상이 아니다. 고칠 것 없다

## R10. 화면 (FR-011·FR-014·FR-015)

- `frontend/src/app/(admin)/admin/action-histories/page.tsx`(새 파일). `purge-logs/page.tsx`가 본보기다: `ListPage`, `SearchPanel`(`PeriodFilter`, `ChoiceFilter` 작업 종류, 아이디 칸 둘), `DataTable`, `useListSearch`
- 대상 계정 칩: 주소에 `targetUserId`가 있으면 "대상 계정: <아이디>" 칩을 보이고 지울 수 있다. 아이디는 주소의 표시용 값 `targetLabel`로 받는다(드로어가 넣는다). 거르기는 `targetUserId`로만 한다. 표시용 값은 화면 글자에만 쓰고 API에 보내지 않는다
- 칸: 작업 시각, 작업 종류, 대상 계정(아이디 · 닉네임#태그. 값이 없으면 "파기된 계정"), 작업자(아이디, 없으면 "파기된 계정"), 사유(없으면 "-"), 세부(종류마다 한 줄 글로)
- 드로어 링크: `user-drawer.tsx`(haily)에 `useHasPermission("ADMIN_ACTION_HISTORY_READ")`일 때만 "이 계정의 작업 이력 보기" 링크(추가만). 주소는 `/admin/action-histories?targetUserId=<id>&targetLabel=<아이디>&from=<오늘-365일>&to=<오늘>`
- API·타입: `frontend/src/api/admin-action-history.ts`, `frontend/src/types/admin-action-history.ts`(새 파일), `src/api/index.ts`에 한 줄씩(공용, 추가만), `npm run gen:api`로 `schema.d.ts`
- 문구: `ko.json`에 `adminActionHistory` 묶음, `purgeLog.targets.ADMIN_ACTION_HISTORY`, 드로어 링크 문구

## R11. 마이그레이션 번호

- `docs/db.md` "번호 겹침": 스펙에는 번호를 적지 않고 `V<다음 번호>__admin_action_history.sql`로 쓴다. 구현 PR 직전에 dev 마지막 번호 + 1로 정하고 `scripts/check-migration-numbers.sh`로 본다
- 2026-12-14 지금 dev와 원격 브랜치의 마지막은 `V22__naver_login.sql`이라 다음은 V23이다
- 파일 하나에 표 만들기와 메뉴 행 넣기를 함께 둔다(`docs/db.md`: 기능 하나의 스키마 변경과 필요한 데이터는 한 파일)

## R12. 테스트 (원칙 II)

- 인수 테스트(db): `AdminActionHistoryAcceptanceTest`. `SuspensionAcceptanceSupport`(정지·관리자 삭제·관리자 계정 준비)를 이어받는다. US1-AC1~AC9, US2-AC1~AC4, US3-AC1~AC6, US4-AC1, US5-AC1~AC3 각 하나
  - US2-AC4는 `@MockitoSpyBean AdminActionHistoryWriter`가 저장 때 예외를 던지게 하고, 정지가 없고 메일이 가지 않았는지 본다
  - US5-AC2·AC3은 파기 대상이 되게 시각을 돌린 뒤 `MemberPurgeApplication.purgeDue()`를 부른다
- 단위 테스트: `AdminActionHistoryCleanerTest`(설정 이름·기본값과 Application 호출), `AdminActionHistoryServiceTest`(세부 칸을 작업 종류별로 채우는 규칙)
- 화면 dom 테스트: `admin-action-histories.dom.test.tsx`. US3-AC1(칸), US3-AC6("파기된 계정"), US4-AC1(드로어 링크 주소와 칩), US4-AC2(권한 없으면 링크 없음). 같은 AC가 인수 테스트에도 있으면 둘 다 AC 번호를 단다
- 기존 테스트 영향: `AdminMenusAcceptanceTest`·`AdminRolesAcceptanceTest`처럼 메뉴·권한 목록을 단언하는 테스트는 `001`·`003` 스펙을 먼저 고친 뒤 맞춘다(원칙 V, `013`과 같다)

## R13. 다른 담당 파일

| 파일 | 담당 | 바뀌는 줄 | 이유 |
|---|---|---|---|
| `api/application/v1/user/UserAdminApplication.java` `lock`·`unlock`·`delete`·`deleteAll` | haily | 추가만 (필드 2, 줄 몇 개, private 메서드 1) | 기록 지점 (R4) |
| `api/service/user/UserAdminService.java` | haily | 추가만 (`lockRows(List<Long> ids)` 메서드 1개, 안에서 `lockForDelete` 호출) | 잠금·잠금 해제의 행 잠금 (plan 질문 결정 1). 기존 메서드·반환값은 그대로 |
| `common/purgelog/PurgeTarget.java` | haily (013) | **기존 줄 1 변경**: 마지막 값 `LOGIN_FAILURE` 뒤에 쉼표, 새 값 `ADMIN_ACTION_HISTORY` 추가 | enum 문법상 마지막 줄에 쉼표가 필요하다 |
| `frontend/src/app/(admin)/admin/users/user-drawer.tsx` | haily | 추가만 (링크 한 덩어리, import) | 드로어 링크 (FR-014) |
| `frontend/src/app/(admin)/admin/purge-logs/page.tsx` `TARGETS` | haily | 추가만 (배열 한 줄) | 파기 이력 종류 거르기에 새 종류 |
| `frontend/src/types/purge-log.ts` `PurgeTarget` | haily | **기존 줄 1 변경**: 한 줄 유니언 끝에 `"ADMIN_ACTION_HISTORY"`를 붙인다 | 타입에 새 값 |
| `backend/src/main/resources/db/migration/V<다음>` 메뉴 행 | 001 (haily) 표 | 새 파일 | 메뉴 시드 |
| `backend/src/main/resources/application.yaml` | 공용 | 추가만 (끝에 `---` 문서) | 정리 설정 |
| `frontend/messages/ko.json` | 공용 | 새 묶음 `adminActionHistory`와 드로어 문구는 추가만. `purgeLog.targets`는 마지막 키(`LOGIN_FAILURE`) 뒤에 넣어 그 줄에 쉼표가 붙는다(기존 줄 1 변경) | 문구 |
| `frontend/src/api/index.ts` | 공용 | 추가만 (import 1, 항목 1) | API 묶음 |
| `UserSuspensionApplication`·`UserSuspensionService.Suspended`·`UserAdminApplication.restore`·`MemberPurgeApplication` | jeonggi4007 | 변경 | 내 파일 |

위 haily 파일 변경은 2026-12-14 haily가 승인했다(plan 질문 결정 4). 기존 줄을 바꾸는 haily 파일(`PurgeTarget.java`, `purge-log.ts`)과 공용 `ko.json`의 그 줄, 그리고 haily 파일에 더한 줄은 구현 PR에서 `.review/023-admin-action-history.patch`로 남긴다.
