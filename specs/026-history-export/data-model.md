# Data Model: 이력 내보내기 (history-export)

**Spec**: [spec.md](./spec.md) | **Research**: [research.md](./research.md)

새 테이블은 없다. 만든 파일은 저장하지 않는다. 마이그레이션은 `V30__history_export.sql` 하나다(research R9). 025의 `V29__forbidden_words.sql` 다음 번호로 적었고, 구현 PR 직전에 dev를 합쳐 다시 본다.

머리 주석: `-- moa: 이력 내보내기 기록 칸. 스펙 specs/026-history-export (FR-009)`

## tb_admin_action_history (023 표에 열 더하기)

025(`V29`, dev 병합됨)가 `target_user_id`를 NULL 허용으로 바꾸고 금칙어 칸 8개(`forbidden_word` … `bulk_skipped_count`)를 더한 뒤의 표에 더한다. 025가 더한 칸은 건드리지 않는다.

| 바뀜 | 열 | 타입 | NULL | COMMENT |
|---|---|---|---|---|
| 바꿈 | `action_type` | `VARCHAR(30)` | N | 지금 COMMENT 끝에 `HISTORY_EXPORT`를 더한다 |
| 새 | `export_history` | `VARCHAR(20)` | Y | `'내려받은 이력 (ACTION_HISTORY, LOGIN_HISTORY, PURGE_LOG; NULL: 이력 내려받기 아님)'` |
| 새 | `export_format` | `VARCHAR(10)` | Y | `'내려받은 형식 (XLSX, PDF; NULL: 이력 내려받기 아님)'` |
| 새 | `export_conditions` | `VARCHAR(1000)` | Y | `'내려받을 때의 검색 조건 JSON (조건 없으면 {}; 파기된 계정 아이디는 바꿔 둔다; NULL: 이력 내려받기 아님)'` |
| 새 | `export_row_count` | `INT` | Y | `'내려받은 줄 수 (0 포함; NULL: 이력 내려받기 아님)'` |

- 새 열은 025의 마지막 칸 `bulk_skipped_count` 뒤에 둔다(`ALTER TABLE … ADD COLUMN … AFTER`)
- 인덱스는 더하지 않는다. 작업 종류 거르기는 기존 인덱스를 탄다
- `export_conditions` 1000자: 조건 값은 아이디 50자, 날짜, enum, 계정 번호뿐이라 가장 긴 작업 이력 조건도 300자 안이다

### `HISTORY_EXPORT` 행이 채우는 칸 (spec FR-009)

| 칸 | 값 |
|---|---|
| `actor_user_id`, `actor_login_id` | 받은 관리자 |
| `target_*`, `reason` | NULL (대상 계정 없음) |
| 정지·복구 칸, 금칙어 칸(025) | NULL |
| `export_history` | `ACTION_HISTORY`, `LOGIN_HISTORY`, `PURGE_LOG` |
| `export_format` | `XLSX`, `PDF` |
| `export_conditions` | 아래 모양의 JSON. 값이 없는 조건은 넣지 않는다 |
| `export_row_count` | 파일에 쓴 줄 수(머리 정보·칸 이름 줄은 세지 않는다). 0도 남긴다 |

다른 작업 종류 행은 `export_*` 칸이 모두 NULL이다.

### `export_conditions` 모양

키는 목록 API의 쿼리 이름과 같다. 날짜는 `yyyy-MM-dd`.

| `export_history` | 키 |
|---|---|
| `ACTION_HISTORY` | `from`, `to`, `actionType`, `actorLoginId`, `targetLoginId`, `targetUserId` |
| `LOGIN_HISTORY` | `from`, `to`, `success`, `loginId`, `userId` |
| `PURGE_LOG` | `from`, `to`, `target` |

예: `{"from":"2026-12-01","to":"2026-12-27","success":false,"loginId":"kim"}`

### 계정 파기 때 (023 FR-013, research R10 결정 10)

- 지금처럼 그 계정이 작업자인 행의 `actor_login_id`를 지운다(받은 관리자가 파기된 경우)
- 더한다: `export_conditions`의 `actorLoginId`·`targetLoginId`·`loginId` 값이 파기되는 계정의 아이디와 같으면 그 값만 `"(파기된 계정)"`으로 바꾼다. 계정 번호 조건(`targetUserId`, `userId`)은 남긴다

## enum (새, `api/dto/historyexport`)

| enum | 값 | 뜻 |
|---|---|---|
| `ExportHistory` | `ACTION_HISTORY`, `LOGIN_HISTORY`, `PURGE_LOG` | 이력. 파일 이름의 `{history}`는 `action-histories`, `login-histories`, `purge-logs` |
| `ExportFormat` | `XLSX`, `PDF` | 형식. 쿼리 값은 소문자 `xlsx`·`pdf`(대소문자 무시). 최대 줄 수 10,000·2,000 |

`AdminActionType`(023)에 `HISTORY_EXPORT`를 더한다(025가 더한 금칙어 넷 뒤).

## DTO (새)

- `ExportTable`: 머리 정보 다섯 줄(이력 이름, 조건 글, 만든 시각 글, 만든 관리자 아이디, 줄 수), 칸 정의(이름, PDF 너비 비율)
- `ExportFile`: 파일 바이트, 파일 이름, `Content-Type`, 줄 수. 컨트롤러가 응답으로 바꾼다
- `ExportConditions`: 이력·조건 값 → JSON 글(기록용)과 사람이 읽는 글(머리 정보용, "기간 … ~ …, 결과 실패, 아이디 kim")
- `AdminActionRecord.historyExport(actor, history, format, conditionsJson, rowCount)`(023 기록 생성 메서드 추가), `AdminActionDetails`에 내려받기 칸, 목록 응답 `AdminActionHistoryListResponse`에 `historyExport { history, format, conditions, rowCount }`(내려받기가 아니면 null)
