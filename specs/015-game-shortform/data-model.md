# Data Model: 게임 플레이 숏폼

마이그레이션 `V26__shortform.sql` 하나. 테이블 4개. 규칙은 `docs/db.md`를 따른다.

## tb_shortform (숏폼, 소프트 삭제)

| 열 | 형 | 설명 |
|---|---|---|
| id | BIGINT PK | |
| user_id | BIGINT | 올린 회원 |
| game_code | VARCHAR(50) | GAME 그룹 |
| position_code | VARCHAR(50) NULL | `<게임>_POSITION` 그룹 |
| description | VARCHAR(150) | 0~150자 |
| status | VARCHAR(20) | PROCESSING, READY, FAILED |
| storage_key | VARCHAR(100) | 영상 폴더 안 경로 (`yyyy/MM/dd/<uuid>`) |
| duration_ms | INT | ffprobe로 읽은 길이 |
| width, height | INT | 원본 크기 (회전 반영) |
| has_audio | BOOLEAN | 소리 트랙 유무 |
| has_hd | BOOLEAN | hd 파일이 있는지 |
| like_count, view_count | INT | 합계 |
| processed_at | DATETIME(6) NULL | 공개·실패한 시각 |
| created_at … deleted_by | | 감사 열, 소프트 삭제 |

- 인덱스: `(status, id)` 최신 목록, `(user_id, id)` 내 숏폼, `(user_id, created_at)` 하루 한도, `(game_code, position_code, status, id)` 거르기
- 탈퇴한 회원(`tb_user.withdrawn_at`이 있음)의 숏폼은 목록·상세에서 뺀다. 파기되면(`purged_at`) 정리기가 파일과 행을 지운다

## tb_shortform_like (좋아요, 하드 삭제)

`id`, `shortform_id`, `user_id`, 감사 열. `UNIQUE (shortform_id, user_id)`, `KEY (shortform_id, created_at)`(인기 점수), `KEY (user_id)`.

## tb_shortform_view (조회 기록, 하드 삭제)

`id`, `shortform_id`, `viewer_key VARCHAR(50)`(`u:<회원 ID>` 또는 `b:<브라우저 값>`), `view_date DATE`(한국 날짜), `created_at`. `UNIQUE (shortform_id, viewer_key, view_date)`, `KEY (view_date)`. 2일 지나면 지운다.

## tb_shortform_daily_upload (하루 올린 수, 하드 삭제)

`id`, `user_id`, `upload_date DATE`(한국 날짜), `upload_count`, 감사 열. `UNIQUE (user_id, upload_date)`. 숏폼 행은 지우면 사라지므로 지운 것도 하루 한도에 세려고 따로 둔다(FR-006). 그날 행을 잡아 한도를 동시에 넘지 않게 한다. 2일 지나면 지운다.

## 메뉴·알림

- 메뉴 시드: "탐색" (`EXPLORE`, 누구나, 순서 25, 아이콘 `compass`)
- `tb_notification.type` COMMENT에 `SHORTFORM_READY`, `SHORTFORM_FAILED`
