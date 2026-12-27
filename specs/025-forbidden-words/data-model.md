# Data Model: 금칙어 관리 (forbidden-words)

**Spec**: [spec.md](./spec.md) | **Research**: [research.md](./research.md)

마이그레이션은 `V26__forbidden_words.sql` 하나다(research R9). 번호는 구현 PR 직전에 다시 본다.

## tb_forbidden_word (새 테이블)

엔터티 `ForbiddenWord` (`BaseEntity`, `@HardDelete(reason = "지운 키워드는 작업 이력(023)에 키워드·종류·처리 방식이 남는다")`).

| 열 | 타입 | NULL | COMMENT |
|---|---|---|---|
| `id` | `BIGINT AUTO_INCREMENT` | N | (PK) |
| `keyword` | `VARCHAR(30)` | N | `'키워드 (관리자가 넣은 그대로, 앞뒤 공백만 지움)'` |
| `compare_key` | `VARCHAR(30)` | N | `'비교 값 (NFC·소문자, 띄어쓰기·특수문자 제거, 숫자 없는 키워드는 숫자도 제거; 예약어는 앞뒤 공백 제거·소문자)'` |
| `type` | `VARCHAR(20)` | N | `'종류 (PROFANITY: 욕설, RESERVED: 예약어, EXCEPTION: 예외 단어)'` |
| `action` | `VARCHAR(20)` | Y | `'처리 방식 (BLOCK: 막기, MASK: 가리기; NULL: 예외 단어)'` |
| `created_at`, `updated_at` | `DATETIME(6)` | N | (감사 열) |
| `created_by`, `updated_by` | `BIGINT` | N | (감사 열, 처음 목록은 1) |

테이블 COMMENT: `'금칙어 (욕설·예약어·예외 단어)'`

- 유일 키 `uk_forbidden_word_compare_key (compare_key)`: 종류와 상관없이 맞춘 값 하나에 한 줄(spec Edge Cases "한 말은 한 줄"). 두 관리자가 같은 키워드를 동시에 넣으면 늦은 쪽이 이 키에 걸려 "이미 있는 키워드예요"가 된다
- 인덱스 `idx_forbidden_word_type_updated_at (type, updated_at)`: 종류 거르기 + 바꾼 시각 최신 순. 키워드 글자 찾기는 `keyword LIKE '%…%'`이고 수천 줄이라 인덱스 없이 둔다
- `compare_key`는 `keyword`를 맞춘 값이라 30자를 넘지 않는다
- 종류별 처리 방식: 욕설은 BLOCK 또는 MASK, 예약어는 BLOCK만, 예외 단어는 NULL. 서비스가 지킨다(V001)
- 처음 목록 84줄을 같은 마이그레이션에서 넣는다(research R3). `compare_key`도 SQL에 적는다

## tb_admin_action_history (023 표 넓히기)

| 바뀜 | 열 | 타입 | NULL | COMMENT |
|---|---|---|---|---|
| 바꿈 | `target_user_id` | `BIGINT` | Y (지금 N) | `'대상 계정 ID (NULL: 대상 계정이 없는 작업, 금칙어 작업)'` |
| 바꿈 | `action_type` | `VARCHAR(30)` | N | 지금 COMMENT 끝에 `FORBIDDEN_WORD_CREATE, FORBIDDEN_WORD_UPDATE, FORBIDDEN_WORD_DELETE, FORBIDDEN_WORD_BULK_CREATE`를 더한다 |
| 새 | `forbidden_word` | `VARCHAR(30)` | Y | `'금칙어 키워드 (추가·수정은 바뀐 뒤, 삭제는 지운 것; NULL: 금칙어 작업 아님 또는 일괄 등록)'` |
| 새 | `forbidden_word_type` | `VARCHAR(20)` | Y | `'금칙어 종류 (PROFANITY, RESERVED, EXCEPTION; NULL: 금칙어 작업 아님)'` |
| 새 | `forbidden_word_action` | `VARCHAR(20)` | Y | `'금칙어 처리 방식 (BLOCK, MASK; NULL: 금칙어 작업 아님 또는 예외 단어)'` |
| 새 | `previous_forbidden_word` | `VARCHAR(30)` | Y | `'바뀌기 전 금칙어 키워드 (NULL: 금칙어 수정 아님)'` |
| 새 | `previous_forbidden_word_type` | `VARCHAR(20)` | Y | `'바뀌기 전 금칙어 종류 (NULL: 금칙어 수정 아님)'` |
| 새 | `previous_forbidden_word_action` | `VARCHAR(20)` | Y | `'바뀌기 전 금칙어 처리 방식 (NULL: 금칙어 수정 아님 또는 예외 단어였음)'` |
| 새 | `bulk_created_count` | `INT` | Y | `'일괄 등록한 수 (NULL: 금칙어 일괄 등록 아님)'` |
| 새 | `bulk_skipped_count` | `INT` | Y | `'일괄 등록에서 건너뛴 수 (NULL: 금칙어 일괄 등록 아님)'` |

- 새 열은 `restore_lock` 뒤에 둔다. 금칙어 작업 행은 `target_login_id`·`target_nickname`·`target_nickname_tag`·`reason`이 모두 NULL이다
- 인덱스는 더하지 않는다. 대상 아이디·대상 계정 검색은 대상 없는 행을 자연히 뺀다

### 작업 종류별로 채우는 칸 (spec FR-014)

| `action_type` | `forbidden_word` | `forbidden_word_type`·`_action` | `previous_forbidden_word*` | `bulk_*_count` |
|---|---|---|---|---|
| `FORBIDDEN_WORD_CREATE` | 키워드 | 종류·처리 방식 | - | - |
| `FORBIDDEN_WORD_UPDATE` | 바뀐 뒤 키워드 | 바뀐 뒤 | 바뀌기 전 키워드·종류·처리 방식 | - |
| `FORBIDDEN_WORD_DELETE` | 지운 키워드 | 지운 것 | - | - |
| `FORBIDDEN_WORD_BULK_CREATE` | - | 일괄 등록에 고른 종류·처리 방식 | - | 등록 수·건너뛴 수 |

- 일괄 등록에서 하나도 등록하지 않았으면(모두 건너뜀) 아무것도 바뀌지 않았으므로 기록하지 않는다(023 FR-003 "바뀐 것이 없으면 남기지 않는다"와 같다)
- 수정에서 키워드·종류·처리 방식이 모두 같으면 바뀐 것이 없으므로 기록하지 않는다

## tb_menu (행 하나)

`parent_id` 10("운영"), 이름 "금칙어 관리", `screen_key` `ADMIN_FORBIDDEN_WORDS`, icon `shield`(프론트 아이콘 목록에 이미 있는 것. 새 아이콘을 더하지 않는다), `sort_order` 60(작업 이력 50 다음), `audience` `ADMIN`. 023 `V23`의 메뉴 행과 같은 모양이다.

## 메모리 묶음 (DB 아님)

`ForbiddenWordSet`(불변): 욕설(맞춘 값, 숫자 여부, 영문자만 여부, 처리 방식), 예외 단어(같은 모양), 예약어 키 집합. `ForbiddenWordFilterService`가 `AtomicReference`로 들고 통째로 바꾼다(research R6).
