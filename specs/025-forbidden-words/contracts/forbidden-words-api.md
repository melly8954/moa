# Contract: 금칙어 관리 API·검사 오류

**Spec**: [../spec.md](../spec.md) | **Research**: [../research.md](../research.md) R2·R4·R10

모든 관리 API는 권한 `FORBIDDEN_WORD_MANAGE`(`@RequirePermission`)다. 없으면 403 A005(US5-AC7).

## GET /api/v1/admin/forbidden-words

목록. 바꾼 시각 최신 순(같으면 `id` 큰 것 먼저).

| 이름 | 형식 | 뜻 |
|---|---|---|
| `keyword` | 문자열 | 키워드 글자를 포함 (대소문자 구별 없음) |
| `type` | `PROFANITY`, `RESERVED`, `EXCEPTION` | 종류 하나 |
| `action` | `BLOCK`, `MASK` | 처리 방식 하나 |
| `page` | 0부터 | 기본 0 |
| `size` | 1~100 | 기본 20 |

200 `PageResponse<ForbiddenWordResponse>`

```json
{ "id": 12, "keyword": "시발", "type": "PROFANITY", "action": "BLOCK", "updatedAt": "2026-12-27T10:00:00+09:00" }
```

`action`은 예외 단어면 `null`. 시각은 `OffsetDateTime`(+09:00).

## POST /api/v1/admin/forbidden-words

추가. 요청 `{ "keyword": "개새끼", "type": "PROFANITY", "action": "BLOCK" }` → 201 `ForbiddenWordResponse`

| 경우 | 응답 |
|---|---|
| 키워드 비었음, 30자 넘음, 맞춘 뒤 남는 글자 없음("!!") | 400 V001 칸 `keyword` |
| 예약어인데 `action`이 `BLOCK`이 아님, 욕설인데 `action` 없음, 예외 단어인데 `action` 있음 | 400 V001 칸 `action` |
| 맞춘 값이 같은 키워드가 있음(종류 상관없이) | 409 `B901` `FORBIDDEN_WORD_DUPLICATE` "이미 있는 키워드입니다." (새 오류 코드, B9xx를 금칙어에 쓴다. 2026-12-27 B601에서 옮김: 길드(024) B601과 겹쳤다. 화면 문구는 "이미 있는 키워드예요") |

## PUT /api/v1/admin/forbidden-words/{id}

수정. 요청은 추가와 같다. 200 `ForbiddenWordResponse`. 없는 번호는 404 R001. 오류는 추가와 같고, 자기 자신과 같은 맞춘 값은 겹침이 아니다.

## DELETE /api/v1/admin/forbidden-words/{id}

삭제. 204. 없는 번호는 404 R001.

## POST /api/v1/admin/forbidden-words/bulk

일괄 등록. 요청 `{ "text": "시발\n존나\n\n존 나\n미친", "type": "PROFANITY", "action": "MASK" }`

200

```json
{ "createdCount": 2, "skippedCount": 2 }
```

- 줄마다 앞뒤 공백을 지운다. 빈 줄은 세지 않는다
- 건너뜀: 이미 있는 키워드, 같은 요청 안에서 앞줄과 맞춘 값이 같은 줄, 맞춘 뒤 남는 글자가 없는 줄(숫자만 있는 줄은 등록한다), 30자 넘는 줄
- 빈 줄을 뺀 줄이 500을 넘으면 400 V001 칸 `text` "한 번에 500줄까지 등록할 수 있습니다." 아무것도 등록하지 않는다
- 줄이 하나도 없으면 400 V001 칸 `text`
- `type`·`action` 규칙은 추가와 같다

## GET /api/v1/admin/forbidden-words/download

내려받기. 조건은 목록과 같다(`page`·`size` 없음). 200 `text/plain; charset=UTF-8`, `Content-Disposition: attachment; filename="forbidden-words-YYYYMMDD.txt"`. 한 줄에 키워드 하나, 바꾼 시각 최신 순, 끝 줄바꿈 하나. 종류·처리 방식은 넣지 않는다(FR-012).

## 검사 오류 (회원 글 저장 API들)

새 API는 없다. 지금 저장 API들이 금칙어에 걸리면 아래처럼 응답한다(FR-003).

400

```json
{
  "code": "V001",
  "message": "입력값이 올바르지 않습니다.",
  "errors": [{ "field": "title", "message": "사용할 수 없는 말이 있습니다." }, { "field": "description", "message": "사용할 수 없는 말이 있습니다." }]
}
```

- 칸 오류 문구 "사용할 수 없는 말이 있습니다."는 고정이다. 프론트는 이 문구로 금칙어 오류를 구별한다(research R2). **이 문구를 바꾸면 프론트 판별도 같이 바꾼다**(백엔드 `ForbiddenWordFilterService.BLOCKED_MESSAGE`, 프론트 `FORBIDDEN_WORD_MESSAGE`). 닉네임은 화면이 이 문구를 보지 않고 지금 안내를 그대로 보인다(R1)
- 걸린 키워드는 응답·로그 어디에도 넣지 않는다(SC-004)

| API | 칸 |
|---|---|
| 이메일 가입, 소셜 가입, 닉네임 바꾸기 | `nickname` |
| 관리자 이름 바꾸기 (`PUT /api/v1/admin/users/{id}`, 지금 경로 그대로) | `name` |
| 프로필 저장 | `bio` |
| 파티 만들기·고치기 | `title`, `description` |
| 파티 메시지 보내기 | `content` |

가리기만 걸리면 200이고, 응답의 글은 가린 글이다(저장된 그대로).
