# Data Model: 회원 정지 (member-suspension)

마이그레이션 `V20__member_suspension.sql` (research R1, plan P1. `V19`는 020 `V19__ui_landing.sql`). 규칙은 `docs/db.md`.

## 지금 걸린 정지 — `tb_user_suspension` (새)

회원당 많아야 한 행. 걸면 넣거나 덮고(바꾸기 D6), 관리자가 풀면 지운다. 끝 시각이 지난 행은 남아도 정지가 아니다.

| 열 | 타입 | NULL | COMMENT |
|---|---|---|---|
| `user_id` | BIGINT | NO | 정지된 회원 ID (PK: 1:1 테이블) |
| `history_id` | BIGINT | NO | 이 정지의 이력 ID |
| `type` | VARCHAR(20) | NO | 정지 종류 (READ_ONLY, ACCESS_BLOCKED) |
| `ends_at` | DATETIME(6) | YES | 정지 끝 시각 (NULL: 영구) |
| `created_at`, `updated_at` | DATETIME(6) | NO | (BaseTimeEntity) |

- 테이블 COMMENT: `'지금 걸린 회원 정지 (PK: 1:1 테이블; 감사 열 없음: 누가·사유는 이력에)'`
- 인덱스: `uk_user_suspension_history_id (history_id)`. 목록의 "정지 중" 조건은 `user_id`(PK)로 잇는다
- 엔터티 `UserSuspension extends BaseTimeEntity`, `@Id userId`

## 정지 이력 — `tb_user_suspension_history` (새)

정지마다 한 행. 회원이 있는 동안 남고 회원 파기 때 지운다 (spec D8).

| 열 | 타입 | NULL | COMMENT |
|---|---|---|---|
| `id` | BIGINT AUTO_INCREMENT | NO | |
| `user_id` | BIGINT | NO | 정지된 회원 ID |
| `type` | VARCHAR(20) | NO | 정지 종류 (READ_ONLY, ACCESS_BLOCKED) |
| `period` | VARCHAR(20) | NO | 정지 기간 (DAYS_1, DAYS_3, DAYS_7, DAYS_30, PERMANENT) |
| `started_at` | DATETIME(6) | NO | 정지 시작 시각 |
| `ends_at` | DATETIME(6) | YES | 정지 끝 시각 (NULL: 영구) |
| `reason` | VARCHAR(200) | NO | 정지 사유 (개인정보; 회원 파기 때 지움) |
| `end_type` | VARCHAR(20) | YES | 끝난 방법 (RELEASED, REPLACED; NULL: 안 끝남 또는 끝 시각 지남) |
| `ended_at` | DATETIME(6) | YES | 관리자가 풀거나 바꾼 시각 |
| `ended_by` | BIGINT | YES | 풀거나 바꾼 관리자 ID |
| `created_at`, `updated_at`, `created_by`, `updated_by` | | | (BaseEntity. `created_by`가 정지한 관리자) |

- 테이블 COMMENT: `'회원 정지 이력'`. 하드 삭제(`BaseEntity`, 소프트 삭제 없음)
- 인덱스: `idx_user_suspension_history_user_id_started_at (user_id, started_at)` — 드로어 이력(최근 것부터)과 파기

## 값

- `SuspensionType`: `READ_ONLY`, `ACCESS_BLOCKED`
- `SuspensionPeriod`: `DAYS_1(1)`, `DAYS_3(3)`, `DAYS_7(7)`, `DAYS_30(30)`, `PERMANENT(null)`. `longestTermDays() = 30` (research R7). 끝 시각 = 시작 + 일수 × 24시간 (spec 가정)
- `SuspensionEndType`: `RELEASED`, `REPLACED`. "저절로 끝남"은 저장하지 않고 읽을 때 `end_type IS NULL AND ends_at <= now`로 정한다
- 사유: 앞뒤 공백을 뺀 2~200자 (요청 DTO에서 자르고 `@Size`)

## 상태 변화

```text
정지 없음 ──걸기──▶ 정지 중 ──관리자 해제──▶ 정지 없음 (지금 행 지움, 이력 RELEASED)
                     │  ├─다시 걸기(D6)──▶ 정지 중 (지금 행 덮음, 이전 이력 REPLACED, 새 이력)
                     │  └─끝 시각 지남──▶ 정지 아님 (행은 남음, 다음 걸기·해제 때 정리)
                     └─(회원 파기)──▶ 두 테이블 행 지움
```

- "지금 정지인가" = `tb_user_suspension` 행이 있고 (`ends_at IS NULL` 또는 `ends_at > now`)
- 끝 시각이 지난 지금 행에 관리자가 "해제"를 누르면 B001(이미 풀림). 화면은 정지 아님으로 보이므로 단추가 없다
- 탈퇴·관리자 삭제·복구는 두 테이블을 건드리지 않는다. 복구하면 끝 시각 그대로 다시 걸린 상태다 (spec FR-013)

## 파기할 때 (018 `MemberPurge`, 한 회원 = 한 트랜잭션)

`MemberPurgeRepository`의 "회원만 쓰는 행 지우기"에 둘을 더한다:

- `delete from tb_user_suspension where user_id = :userId`
- `delete from tb_user_suspension_history where user_id = :userId`

파기 이력은 그대로 회원 한 건(`MEMBER`)이다. `docs/privacy.md` "탈퇴 회원 파기"의 "그 회원 혼자 쓰는 행"에 정지·정지 이력을 더한다(구현 PR).

## 설정

- 새 설정 없음. `app.withdrawal.grace-days`(018)가 30 이상이어야 뜬다 (research R7)
- 운영 이메일 `app.mail.support-address`(018 FR-025)를 안내·메일에 함께 쓴다

## 저장하지 않는 것

- 재가입 제한 기록 (spec D5, FR-016)
- 정지 때문에 막힌 요청 기록 (로그에도 사유·이메일을 남기지 않는다, FR-018)
