# Data Model: 관리자 작업 이력 (admin-action-history)

**Spec**: [spec.md](./spec.md) | **Research**: [research.md](./research.md)

## tb_admin_action_history (새 테이블)

엔터티 `AdminActionHistory` (`BaseTimeEntity`, `@HardDelete(reason = "보관 기간(1년)이 지난 작업 이력은 정리기가 지우고 파기 이력을 남긴다")`).
작업 한 번·대상 계정 하나에 한 행. 고치지 않는다(FR-008). 바뀌는 것은 계정 파기 때 개인정보 열을 NULL로 하는 것뿐이고, 그때 `updated_at`이 바뀐다.

| 열 | 타입 | NULL | COMMENT |
|---|---|---|---|
| `id` | `BIGINT AUTO_INCREMENT` | N | (PK) |
| `action_type` | `VARCHAR(30)` | N | `'작업 종류 (SUSPEND, SUSPENSION_CHANGE, SUSPENSION_RELEASE, ADMIN_DELETE, RESTORE, LOCK, UNLOCK, LOGIN_FAILURE_UNLOCK, WITHDRAWAL_REQUEST, WITHDRAWAL_CANCEL)'` (2026-12-27 `V24`·`V25`에서 COMMENT만 고침, 타입·NULL 그대로) |
| `actor_user_id` | `BIGINT` | N | `'작업자 계정 ID'` |
| `actor_login_id` | `VARCHAR(50)` | Y | `'작업 때 작업자 아이디 (NULL: 계정 파기로 지움)'` |
| `target_user_id` | `BIGINT` | Y | `'대상 계정 ID (NULL: 대상 계정이 없는 작업, 금칙어 작업)'` (2026-12-27 `V29`에서 NULL 허용, `025-forbidden-words`) |
| `target_login_id` | `VARCHAR(50)` | Y | `'작업 때 대상 아이디 (NULL: 계정 파기로 지움)'` |
| `target_nickname` | `VARCHAR(50)` | Y | `'작업 때 대상 닉네임 (NULL: 프로필 없음 또는 계정 파기로 지움)'` |
| `target_nickname_tag` | `CHAR(4)` | Y | `'작업 때 대상 닉네임 태그 (NULL: 프로필 없음 또는 계정 파기로 지움)'` |
| `reason` | `VARCHAR(200)` | Y | `'관리자가 적은 사유 (개인정보; NULL: 사유 없는 작업 또는 계정 파기로 지움)'` |
| `suspension_type` | `VARCHAR(20)` | Y | `'정지 종류 (READ_ONLY, ACCESS_BLOCKED; NULL: 정지 작업 아님)'` |
| `suspension_period` | `VARCHAR(20)` | Y | `'정지 기간 (DAYS_1, DAYS_3, DAYS_7, DAYS_30, PERMANENT; NULL: 정지 작업 아님)'` |
| `suspension_ends_at` | `DATETIME(6)` | Y | `'정지 끝 시각 (NULL: 영구 또는 정지·정지 변경 아님)'` |
| `previous_suspension_type` | `VARCHAR(20)` | Y | `'바뀌기 전 정지 종류 (READ_ONLY, ACCESS_BLOCKED; NULL: 정지 변경 아님)'` |
| `previous_suspension_period` | `VARCHAR(20)` | Y | `'바뀌기 전 정지 기간 (DAYS_1, ... PERMANENT; NULL: 정지 변경 아님)'` |
| `restore_lock` | `VARCHAR(20)` | Y | `'복구 때 잠금 처리 (NONE, UNLOCKED, KEPT; NULL: 복구 아님)'` (2026-12-27: 관리자 탈퇴 취소도 채운다. 회원 스스로 탈퇴 취소는 NULL. COMMENT는 그대로 둔다) |
| `created_at` | `DATETIME(6)` | N | (작업 시각. 감사 열) |
| `updated_at` | `DATETIME(6)` | N | (감사 열) |

테이블 COMMENT: `'관리자 작업 이력 (작업 시각: created_at)'` (`BaseTimeEntity`라 감사 열 이유는 적지 않는다, `docs/db.md`)

- 길이: `login_id`·`name`은 `tb_user`와 같게 50, 태그는 `tb_user_profile.nickname_tag`와 같게 `CHAR(4)`, 사유는 `021`·`018` 사유와 같게 200
- 외래 키는 걸지 않는다(`docs/db.md`). 계정 행이 파기돼도 번호는 남는다

### 작업 종류별로 채우는 칸 (FR-005)

| `action_type` | `reason` | `suspension_*` | `previous_suspension_*` | `restore_lock` |
|---|---|---|---|---|
| `SUSPEND` | 사유 | 종류·기간·끝 시각 | - | - |
| `SUSPENSION_CHANGE` | 사유 | 새 정지 | 바뀌기 전 종류·기간 | - |
| `SUSPENSION_RELEASE` | - | 푼 정지의 종류·기간(끝 시각은 비움) | - | - |
| `ADMIN_DELETE` | 사유 | - | - | - |
| `RESTORE` | - | - | - | `NONE`·`UNLOCKED`·`KEPT` |
| `LOCK`, `UNLOCK`, `LOGIN_FAILURE_UNLOCK`, `WITHDRAWAL_REQUEST` | - | - | - | - |
| `WITHDRAWAL_CANCEL` | - | - | - | 관리자면 `NONE`·`UNLOCKED`·`KEPT`, 회원 스스로면 - |

`-`는 NULL이다. 이 규칙은 기록 Service 한 곳(작업 종류별 생성 메서드)에서 지킨다.

### 2026-12-27 더함: 금칙어 작업 (`025-forbidden-words`)

`V29`가 `action_type`에 `FORBIDDEN_WORD_CREATE`, `FORBIDDEN_WORD_UPDATE`, `FORBIDDEN_WORD_DELETE`, `FORBIDDEN_WORD_BULK_CREATE`를 더하고, `restore_lock` 뒤에 금칙어 칸 8개(`forbidden_word`, `forbidden_word_type`, `forbidden_word_action`, `previous_forbidden_word`, `previous_forbidden_word_type`, `previous_forbidden_word_action`, `bulk_created_count`, `bulk_skipped_count`)를 둔다. 금칙어 작업 행은 `target_*`·`reason`·정지·복구 칸이 모두 NULL이고, 위 표의 다른 작업 행은 금칙어 칸이 모두 NULL이다. 열 정의와 종류별로 채우는 칸은 [025 data-model.md](../025-forbidden-words/data-model.md)가 정본이다

### 2026-12-27 더함: 이력 내려받기 (`026-history-export`)

`V30`이 `action_type` COMMENT에 `HISTORY_EXPORT`를 더하고, `bulk_skipped_count` 뒤에 칸 넷(`export_history`, `export_format`, `export_conditions`, `export_row_count`)을 둔다. 이력 내려받기 행은 `target_*`·`reason`·정지·복구·금칙어 칸이 모두 NULL이고, 다른 작업 행은 `export_*` 칸이 모두 NULL이다. 열 정의와 채우는 칸, 계정 파기 때 조건 속 아이디를 바꾸는 규칙은 [026 data-model.md](../026-history-export/data-model.md)가 정본이다

### 인덱스

| 이름 | 열 | 쓰는 곳 |
|---|---|---|
| `idx_admin_action_history_created_at` | `created_at` | 기본 목록(최신순, 기간), 1년 정리 |
| `idx_admin_action_history_action_type_created_at` | `action_type, created_at` | 작업 종류 거르기 |
| `idx_admin_action_history_actor_login_id_created_at` | `actor_login_id, created_at` | 작업자 아이디 거르기 |
| `idx_admin_action_history_target_login_id_created_at` | `target_login_id, created_at` | 대상 아이디 거르기 |
| `idx_admin_action_history_target_user_id_created_at` | `target_user_id, created_at` | 드로어 링크, 파기 때 대상 지우기 |
| `idx_admin_action_history_actor_user_id` | `actor_user_id` | 파기 때 작업자 지우기 |

가장 긴 이름은 51자로 64자 안이다.

## enum (새)

- `AdminActionType`(`api.dto.actionhistory`, 컨트롤러가 쓰므로): `SUSPEND`, `SUSPENSION_CHANGE`, `SUSPENSION_RELEASE`, `ADMIN_DELETE`, `RESTORE`, `LOCK`, `UNLOCK`, `LOGIN_FAILURE_UNLOCK`(2026-12-27, `019` US7·FR-026), `WITHDRAWAL_REQUEST`·`WITHDRAWAL_CANCEL`(2026-12-27, `018` US6·FR-033)
- `RestoreLock`: `NONE`(잠금 없음), `UNLOCKED`(함께 풂), `KEPT`(그대로 둠)
- 정지 종류·기간은 `021`의 `SuspensionType`·`SuspensionPeriod`를 그대로 쓴다

## 기존 것에 더하는 값

- `PurgeTarget.ADMIN_ACTION_HISTORY` ("관리자 작업 이력"): 1년 정리(`ROW_DELETE`)와 계정 파기 때 지우기(`COLUMN_ERASE`)가 쓴다
- `UserSuspensionService.Suspended`에 `@Nullable SuspensionDto previous` (정지 변경일 때 바뀌기 전 정지)
- `tb_menu` 행 하나: `parent_id` 운영(10), `name` '작업 이력', `screen_key` 'ADMIN_ACTION_HISTORIES', `icon` 'history', `sort_order` 50, `enabled` TRUE, `audience` 'ADMIN', `visibility` NULL

## 스냅샷 (`AccountSnapshot`, user 도메인 DTO)

`userId`, `loginId`, `@Nullable nickname`, `@Nullable nicknameTag`. 프로필이 있는 계정만 닉네임(`tb_user.name`)과 태그(`tb_user_profile.nickname_tag`)를 채운다 ([research.md](./research.md) R5).

## 생애

```text
작업 성공(같은 트랜잭션) ──▶ 기록
  │
  ├─ 대상 계정 파기 ──▶ target_login_id·target_nickname·target_nickname_tag·reason = NULL
  ├─ 작업자 계정 파기 ──▶ actor_login_id = NULL
  │     (관리자가 삭제한 관리자 계정은 파기되지 않아 아이디가 남는다: 알려진 한계, research R7)
  │
  └─ created_at + 365일 ──▶ 1년 정리가 행 삭제 (파기 이력 ROW_DELETE)
```

## 마이그레이션

`V<다음 번호>__admin_action_history.sql` (번호는 구현 PR 직전에 정한다, [research.md](./research.md) R11. 2026-12-14 지금 다음 번호는 23).
머리 주석 `-- moa: 관리자 작업 이력 테이블과 관리 메뉴. 스펙 specs/023-admin-action-history (FR-001·FR-005·FR-009)`. 표 만들기와 메뉴 행 넣기를 함께 둔다.
