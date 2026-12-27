# Research: 금칙어 관리 (forbidden-words)

**Date**: 2026-12-27 | **Spec**: [spec.md](./spec.md)

코드는 `origin/dev` b998941 기준으로 읽었다. 결정 1~7은 2026-12-27 사용자 결정이다 ([plan.md](./plan.md) "plan 질문 결정").

## R1. 닉네임 칸 안내는 지금 그대로 (결정 1)

- **Decision**: 닉네임 칸은 지금 안내("쓸 수 없는 닉네임이에요. 다른 닉네임을 입력해 주세요.", `ko.json` `nicknameInvalid`)를 그대로 둔다. spec FR-003에 한 줄을 더하고 Clarifications에 적었다(이 plan PR)
- **Rationale**: 형식은 맞는데 서버가 V001(칸 `nickname`)을 주는 경우가 지금은 예약어뿐이고, 화면은 그때 이 문구를 보인다. 욕설이 더해져도 같은 V001이라 화면이 구별할 수 없다. 단언 `frontend/tests/unit/nickname-field.dom.test.tsx` US2-AC3도 그대로 둔다
- **Alternatives considered**: 닉네임도 "사용할 수 없는 말이 있어요"로 바꾸기 → 기존 단언과 가입 화면 3곳(`sign-up/account`, `sign-up/add-credentials`, `sign-up/nickname`)이 함께 바뀐다. 얻는 것이 없어 버렸다

## R2. 다른 칸의 화면 안내: 서버 문구로 구별한다

- **Decision**: 서버 칸 오류 문구 "사용할 수 없는 말이 있습니다."를 계약으로 고정한다. 백엔드는 `ForbiddenWordFilterService.BLOCKED_MESSAGE`, 프론트는 `frontend/src/lib/forbidden-word.ts` `FORBIDDEN_WORD_MESSAGE` 한곳에 상수로 두고 다른 곳에 다시 적지 않는다. 문구를 바꾸면 두 상수를 함께 바꾼다([contracts/forbidden-words-api.md](./contracts/forbidden-words-api.md) "검사 오류"). 프론트는 새 도우미 `isForbiddenWordError(fieldError)`(`frontend/src/lib/forbidden-word.ts`)로 이 문구인지 보고, 그 칸 아래에 "사용할 수 없는 말이 있어요"(`ko.json` `forbiddenWord.blocked`)를 보인다
- **Rationale**: 같은 칸에 V001이 두 가지 이유로 온다. 소개(`bio`)는 지금 서버 V001이면 "500자 이하로 입력해 주세요."(`profile-form.tsx` `SERVER_FIELD_MESSAGES`), 채팅은 "메시지는 1~500자로 보내 주세요."(`chat-panel.tsx` `t("invalid")`)를 보인다. 그대로 두면 금칙어에 걸렸는데 길이 안내가 나온다
  - 응답 모양(`ErrorResponse.FieldError`의 `field`·`message`)을 바꾸지 않는다. 오류 코드를 새로 만들면 spec FR-003(V001)과 다르다
- **Alternatives considered**: `FieldError`에 이유 칸 더하기 → 공용 응답이 바뀌어 모든 화면 타입이 다시 생긴다. 새 오류 코드 → spec과 다르다

## R3. 처음 목록 (결정 2)

마이그레이션 `V29`가 넣는다(R9). 비교 값(`compare_key`)도 SQL에 미리 적고, Java 맞추기 결과와 같은지 단위 테스트가 본다(R13 `ForbiddenWordSeedTest`). 작업 이력은 남기지 않는다(spec FR-014).

### 욕설 · 막기 (44개)

| 키워드 | 언어 | 비고 |
|---|---|---|
| 시발 | 한국어 | 예외 단어 시발점·시발역 |
| 씨발 | 한국어 | |
| 씨바 | 한국어 | |
| 씨빨 | 한국어 | |
| 개새끼 | 한국어 | |
| 병신 | 한국어 | |
| 븅신 | 한국어 | |
| 좆 | 한국어 | |
| 좆같 | 한국어 | "좆"과 겹치지만 목록에서 찾기 쉽게 둔다 |
| 미친놈 | 한국어 | |
| 미친년 | 한국어 | |
| 미친새끼 | 한국어 | |
| 썅 | 한국어 | |
| 쌍년 | 한국어 | |
| 쌍놈 | 한국어 | |
| 니미 | 한국어 | |
| 니애미 | 한국어 | |
| 느금마 | 한국어 | |
| 엠창 | 한국어 | |
| 호로새끼 | 한국어 | |
| ㅅㅂ | 초성 | |
| ㅆㅂ | 초성 | |
| ㅂㅅ | 초성 | |
| ㅄ | 초성 | 겹자음 한 글자 |
| ㄱㅅㄲ | 초성 | |
| ㅅ1ㅂ | 숫자 섞임 | 숫자를 남긴 글과 비교(spec FR-004) |
| ㅆ1ㅂ | 숫자 섞임 | |
| fuck | 영어 | fucking·fuckyou도 걸림(앞쪽 경계만) |
| motherfucker | 영어 | 앞이 r이라 fuck으로는 안 걸려 따로 둔다 |
| shit | 영어 | |
| bullshit | 영어 | 앞이 l이라 따로 둔다 |
| bitch | 영어 | |
| bastard | 영어 | |
| ass | 영어 | 예외 단어 assist 등 |
| dumbass | 영어 | 앞이 b라 따로 둔다 |
| jackass | 영어 | 앞이 k라 따로 둔다 |
| dick | 영어 | 예외 단어 dickens |
| cunt | 영어 | |
| slut | 영어 | |
| whore | 영어 | |
| nigger | 영어 | |
| nigga | 영어 | |
| faggot | 영어 | |
| retard | 영어 | 예외 단어 retardant |

### 욕설 · 가리기 (12개)

강조나 가벼운 비속어로 쓰여 글 전체를 막기엔 지나친 말이다.

| 키워드 | 언어 | 비고 |
|---|---|---|
| 존나 | 한국어 | 예외 단어 보존나 |
| 졸라 | 한국어 | 예외 단어 졸라맨·졸라매 |
| ㅈㄴ | 초성 | |
| 지랄 | 한국어 | |
| ㅈㄹ | 초성 | |
| 염병 | 한국어 | |
| 등신 | 한국어 | 예외 단어 등신대 |
| ㅁㅊ | 초성 | |
| wtf | 영어 | |
| stfu | 영어 | |
| damn | 영어 | |
| crap | 영어 | scrap은 앞이 s라 안 걸림 |

### 예외 단어 (19개)

영어 예외 단어는 어간으로 둬서 파생어까지 통과시킨다.

| 키워드 | 통과시키는 말 |
|---|---|
| 시발점 | 시발점 |
| 시발역 | 시발역 |
| 졸라맨 | 졸라맨 |
| 졸라매 | 졸라매다, 졸라매고 |
| 등신대 | 등신대 |
| 보존나 | 보존 나무, 보존 나물 (띄어 써도 붙여 비교한다) |
| assist | assist, assistant |
| assess | assess, assessment |
| asset | asset, assets |
| assign | assign, assignment |
| assert | assert, assertion |
| assault | assault |
| assassin | assassin, assassination |
| assem | assemble, assembly |
| assum | assume, assumption |
| associat | associate, association |
| assur | assure, assurance |
| retardant | retardant |
| dickens | Dickens |

### 예약어 (9개, `NicknamePolicy.RESERVED` 그대로)

admin, administrator, root, system, moa, 운영자, 관리자, 운영팀, 관리팀. 처리 방식은 막기다.

### 일부러 뺀 말

| 말 | 이유 |
|---|---|
| 시바 | 견종 "시바견" |
| 새끼 | "새끼 고양이" |
| 보지, 자지 | "보지 마", "자지 마" |
| 걸레 | 청소 도구 |
| 미친 (혼자) | "미친 듯이 재밌다"처럼 강조로 흔히 쓴다 |
| cock | cocktail, cockpit (앞쪽 경계만 보므로 걸린다) |
| 18, 18년 등 숫자만 있는 키워드 | 18살·18일·18시처럼 평범한 표현에 걸린다 (spec FR-015) |
| 꺼져 | "불이 꺼져" |
| 닥쳐 | "위기가 닥쳐" |
| 개년 | 숫자를 빼고 비교해서 "5개년 계획"에 걸린다 |
| 개새 | "조개 새우" → 조개새우에 걸린다. 개새끼·ㄱㅅㄲ가 따로 있다 |

### 알려진 오탐과 한계 (운영이 예외 단어로 처리)

글자를 이어 붙여 비교하기 때문에 띄어 쓴 두 낱말이 붙어 걸린다. 처음 목록에서 찾은 것은 위처럼 빼거나(개새) 예외 단어(보존나, dickens)로 막았다. 남은 것은 운영이 예외 단어로 처리한다.

- 남은 오탐 예: "생존 나이"(존나), Dickinson(dick)
- 알려진 한계: "you ass um"은 예외 단어 "assum"에 덮여 통과한다. 영어 예외 단어를 어간으로 둔 대가로 받아들인다(결정 2)

### 오탐·우회 단위 테스트 (결정 2)

`ForbiddenWordSeedTest`가 처음 목록 그대로 확인한다.

- 걸리지 않음: "불이 꺼져", "위기가 닥쳐", "5개년 계획", "등신대", "끈을 졸라매다", "조개 새우", "보존 나무", "Dickens", "assembly", "assumption", "association", "assurance", "class", "cocktail", "scrap", "시발점"
- 걸림: "ㅅ 1 ㅂ", "fuckyou", "시.발"

## R4. 키워드 길이와 일괄 등록 줄 수 (결정 3)

- **Decision**: 원래 키워드는 1~30자(`VARCHAR(30)`, 맞춘 뒤 1자 이상). 일괄 등록은 빈 줄을 뺀 줄 수 500까지. 넘으면 아무것도 등록하지 않고 V001(칸 `text`, "한 번에 500줄까지 등록할 수 있습니다.")을 돌려준다. 키워드 전체 수에는 제한을 두지 않는다
- **Rationale**: 욕설은 길어야 몇 글자이고, 30자면 예외 단어(assassination 같은 어간이 아닌 낱말)도 들어간다. 500줄은 흔히 돌아다니는 욕설 목록 하나를 한 번에 넣을 크기이고, 요청 하나가 한 트랜잭션이라 너무 크면 잠금이 길어진다
- **Alternatives considered**: 100자·1,000줄 → 쓸 일이 없고 한 번의 실수로 들어가는 양만 커진다

## R5. 삭제는 하드 삭제 (결정 4)

- **Decision**: `@HardDelete(reason = "지운 키워드는 작업 이력(023)에 키워드·종류·처리 방식이 남는다")`. 행을 지운다
- **Rationale**
  - 지운 기록은 작업 이력 `FORBIDDEN_WORD_DELETE` 행에 키워드·종류·처리 방식이 남는다(1년). 키워드는 개인정보가 아니다
  - 소프트 삭제면 `compare_key` 유일 키가 지운 행과 부딪혀, `tb_user`처럼 살아 있는 행에만 값이 있는 별도 열(`active_key`)이 필요하다. 목록·검사·일괄 등록 모두 "지우지 않은 것" 조건이 붙는다
- **Alternatives considered**: 소프트 삭제 → 되살리기 기능이 없어 얻는 것이 없다

## R6. 반영: 서버마다 메모리 묶음 + 커밋 뒤 즉시 + 30초 다시 읽기 (결정 5)

- **Decision**
  - `ForbiddenWordFilterService`가 검사용 묶음(`ForbiddenWordSet`: 종류별 키워드, 맞춘 값, 처리 방식)을 `AtomicReference`로 들고 있다. 검사는 이 묶음만 읽고 DB를 보지 않는다
  - 시작할 때(`ApplicationReadyEvent`) 한 번 읽는다
  - 관리 작업(추가·수정·삭제·일괄 등록)은 `ForbiddenWordsChangedEvent`를 내고, `ForbiddenWordReloadListener`(`@TransactionalEventListener(AFTER_COMMIT)`)가 그 서버의 묶음을 바로 다시 읽는다
  - `ForbiddenWordReloader`(Scheduler, `fixedDelay` 30초, `app.forbidden-word.reload-delay`)가 모든 서버에서 전체를 다시 읽는다
- **Rationale**: 바꾼 서버에서는 바로, 다른 서버에서도 30초 안에 반영되어 SC-003(1분)을 지킨다. 키워드는 많아야 수천 줄이라 30초마다 전체를 읽어도 가볍다
  - 지금은 서버 한 대 전제다(`008` 단순 브로커와 같다, specs/008-party/research.md). 여러 대가 되어도 30초 주기만으로 1분을 지키므로 redis 같은 외부 알림을 두지 않는다
  - 다시 읽기가 실패하면(DB 끊김) 이전 묶음을 그대로 쓰고 경고 로그를 남긴다(키워드는 로그에 넣지 않는다, SC-004)
- **Alternatives considered**: 검사마다 DB 읽기 → 채팅마다 쿼리가 하나 는다. 스프링 캐시(`@Cacheable`) → 이 저장소는 redis 헬퍼가 없어 캐시 어노테이션이 아무 일도 하지 않는다(`CodeApplication` 주석)
- **테스트**: `DatabaseCleaner`가 테스트마다 모든 표를 비워 처음 목록도 지운다. 메뉴처럼(`MenuSeed`) 시작 직후 `tb_forbidden_word`를 찍어 두고 되돌리는 `ForbiddenWordSeed`를 두고, 되돌린 뒤 묶음을 다시 읽는다(`restore()` 안에서 Application의 다시 읽기를 부른다). 예약어 닉네임을 단언하는 `MyPageAcceptanceTest`는 `@BeforeEach`에 `forbiddenWordSeed.restore()` 한 줄을 더한다(단언은 그대로, spec 끝 메모)

## R7. 검사 성능: 단순 반복 (결정 6)

- **Decision**: 키워드마다 맞춘 글에서 `indexOf`를 되풀이한다. 글은 한 번만 맞춘다(숫자 없는 보기, 숫자 있는 보기 두 개)
- **Rationale**: 채팅 500자 × 키워드 1,000개면 비교가 수십만 번이라 1ms 안팎이다. 처음 목록은 84개다
  - 규모 확인 단위 테스트: 키워드 2,000개 × 1,000자 글을 100번 검사해 넉넉한 한도(1회 평균 20ms 미만) 안인지 본다. CI가 느려도 흔들리지 않을 만큼 넉넉하게 둔다
  - 키워드가 수천 개를 넘어 이 테스트가 빠듯해지면 Aho-Corasick(외부 라이브러리 없이 직접)으로 바꾼다. `ForbiddenWordMatcher`만 바뀌고 부르는 쪽은 그대로다
- **Alternatives considered**: 처음부터 Aho-Corasick → 지금 규모에서 차이가 없고, 숫자 키워드의 두 보기와 앞쪽 경계 규칙을 얹기가 더 복잡하다

## R8. 맞추기와 비교 규칙 (spec FR-004~FR-006)

`ForbiddenWordMatcher`(순수 클래스, Spring 없음)가 한다.

- 글을 NFC로 바꾸고 소문자로 맞춘 뒤 두 보기를 만든다. 각 글자는 원래 글에서의 자리(코드 포인트 순번)를 기억한다
  - 숫자 없는 보기: 한글(완성형 U+AC00~D7A3, 자모 U+3131~318E)과 영문자만 남긴다
  - 숫자 있는 보기: 위에 숫자 0~9를 더한다
- 키워드에 숫자가 있으면 숫자 있는 보기, 없으면 숫자 없는 보기에서 찾는다
- 걸린 자리마다
  - 영문자만 있는 키워드: 원래 글에서 첫 글자 바로 앞 글자가 영문자(A~Z, a~z)면 버린다
  - 숫자로 시작하는 키워드: 숫자 있는 보기에서 바로 앞 글자가 숫자면 버린다. 숫자로 끝나면 바로 뒤 글자를 본다
- 예외 단어도 같은 규칙으로 찾는다. 걸린 자리의 원래 범위(첫 글자~끝 글자)가 예외 단어 한 자리의 원래 범위 안에 다 들어가면 통과다. 원래 자리로 견주므로 숫자 있는 보기의 걸림도 숫자 없는 보기의 예외 단어로 판단한다
- 결과: 막기 걸림이 하나라도 있으면 막기. 아니면 가리기 범위를 합쳐(겹치거나 맞닿으면 하나로) 줄바꿈이 아닌 글자를 코드 포인트마다 `*` 하나로 바꾼다
- 예약어: 닉네임 전체를 NFC·앞뒤 공백 제거·소문자로 맞춘 값이 예약어와 같으면 막기(지금 `NicknamePolicy.key`와 같은 규칙)
- 키워드의 `compare_key`: 숫자가 있으면 숫자 있는 보기, 없으면 숫자 없는 보기를 이어 붙인 값. 예약어는 위 닉네임 키. 비면 등록할 수 없다

## R9. 023 표 넓히기와 마이그레이션 (결정 7)

- **Decision**: 바뀌기 전 값도 칸으로 둔다(023이 정지 변경을 `previous_suspension_*` 칸으로 둔 것과 같다)
  - `target_user_id`를 NULL 허용으로 바꾼다
  - 새 칸: `forbidden_word`, `forbidden_word_type`, `forbidden_word_action`, `previous_forbidden_word`, `previous_forbidden_word_type`, `previous_forbidden_word_action`, `bulk_created_count`, `bulk_skipped_count` ([data-model.md](./data-model.md))
  - `action_type` COMMENT에 새 종류 넷을 더한다
- 마이그레이션은 `V29__forbidden_words.sql` 하나(origin/dev 마지막 V28 + 1. 2026-12-27 dev 병합 때 V26에서 올림: 파티 초대 V26·길드 V27·숏폼 V28이 먼저 병합됨). 표 만들기, 처음 목록, 메뉴 행, 023 표 바꾸기를 함께 둔다. 번호는 구현 PR 직전에 dev를 합쳐 다시 보고 `scripts/check-migration-numbers.sh`로 확인한다. hyeonchang 브랜치(008·015·024)가 먼저 병합되어 번호를 가졌다
- **023 쪽 영향**(구현 PR에서 023 spec을 먼저 고친다)
  - `eraseAccount`(파기 때 지우기)는 `target_user_id`·`actor_user_id`로 행을 고르므로 대상 없는 행은 작업자 쪽만 해당한다. 바꿀 줄 없음을 테스트로 확인한다
  - 대상 아이디 검색(`targetLoginId`)·대상 계정 검색(`targetUserId`)은 대상 없는 행을 자연히 뺀다
  - 목록 "대상" 칸: 대상이 없으면 키워드(일괄 등록은 "N개 등록, M개 건너뜀")를 보인다. 세부 칸에 종류·처리 방식, 수정이면 "바뀌기 전 → 바뀐 뒤"
  - 1년 정리는 그대로다
- **Alternatives considered**: `details` JSON 한 칸 → 023 R2와 같은 이유로 버렸다

## R10. 계층과 도메인 (ArchitectureTest)

- **Decision**: 새 도메인 `forbiddenword`
  - `api.entity.forbiddenword.ForbiddenWord` (`BaseEntity`: 만든·바꾼 시각과 관리자, `@HardDelete`)
  - `api.dto.forbiddenword`: `ForbiddenWordType`(PROFANITY, RESERVED, EXCEPTION), `ForbiddenWordAction`(BLOCK, MASK), `ForbiddenWordDto`, `ForbiddenWordFilter`, `ForbiddenWordBulkResult`, `ForbiddenWordsChangedEvent`, `CheckedText`(칸 이름, 글)와 `FilterResult`. enum은 컨트롤러가 쓰므로 dto에 둔다(`controllersDoNotUseEntities`)
  - `api.repository.jpa/reader/writer.forbiddenword`
  - `api.service.forbiddenword.ForbiddenWordService`: 목록·추가·수정·삭제·일괄 등록·내려받기
  - `api.service.forbiddenword.ForbiddenWordFilterService`: 묶음을 들고 검사·가리기·예약어. `checkNickname(field, value)`, `filter(List<CheckedText>)` → 막히면 칸마다 V001 `ServiceException`, 아니면 가린 글
  - `api.service.forbiddenword.ForbiddenWordMatcher`: 순수 맞추기(R8)
  - `api.application.v1.forbiddenword.ForbiddenWordAdminApplication`: 트랜잭션, 023 기록, 이벤트, 다시 읽기
  - `api.application.v1.forbiddenword.ForbiddenWordReloadListener`(커밋 뒤), `api.scheduler.ForbiddenWordReloader`(30초)
  - `api.controller.v1.admin.forbiddenword.ApiAdminForbiddenWordController`
  - `api.permission.ForbiddenWordPermissions`(`FORBIDDEN_WORD_MANAGE`), `api.screen.ForbiddenWordScreens`(`ADMIN_FORBIDDEN_WORDS`, `/admin/forbidden-words`, `@Order(47)`)
- 작업 이력 기록은 `AdminActionRecord`에 생성 메서드 넷을 더하고 `AdminActionHistoryService.record`로 남긴다(같은 트랜잭션, FR-014). 대상 스냅샷이 없는 기록을 받도록 `AdminActionRecord`의 대상을 `@Nullable`로 바꾼다
- `NicknamePolicy`는 형식만 맡는다. `RESERVED`와 예약어 검사 줄을 지운다(FR-015·FR-016)

## R11. 검사를 부르는 자리

Application이 자기 Service보다 먼저 부른다. 형식·길이는 지금처럼 요청 검증(`@Valid`)과 `NicknamePolicy`가 먼저 한다(FR-002).

| Application | 메서드 | 칸 | 부르는 것 | 담당 |
|---|---|---|---|---|
| `EmailSignupApplication` | 가입 | `nickname` | `checkNickname` | jeonggi4007 |
| `SocialLoginApplication` | 소셜 가입 | `nickname` | `checkNickname` | jeonggi4007 (hyeonchang 1커밋) |
| `ProfileApplication` | `changeNickname` | `nickname` | `checkNickname` | jeonggi4007 |
| `ProfileApplication` | `saveProfile` | `bio` | `filter` (가린 글로 저장) | jeonggi4007 |
| `UserAdminApplication` | `rename` | `name` | `checkNickname` | haily, 더하기만 |
| `PartyApplication` | `create`, `modify` | `title`, `description` | `filter` | hyeonchang, 더하기만 (2026-12-27 승인) |
| `PartyMessageApplication` | `send` | `content` | `filter` | hyeonchang, 더하기만 |

- 닉네임 형식 검사가 Service 안(`NicknamePolicy`)에 있는 곳은, Application이 `NicknamePolicy.validate`를 먼저 불러 형식 V001이 앞서게 한다(US1-AC6). 형식 검사는 Service에서도 그대로 한다(두 번 돌아도 결과가 같다)
- 채팅은 저장 전에 검사하므로 막히면 저장·전달이 없고, 가리면 가린 글이 저장·전달된다(FR-002)

## R12. 다른 담당 파일

| 담당 | 파일 | 바뀌는 줄 |
|---|---|---|
| haily | `UserAdminApplication.java` | 생성자 필드 1, `rename` 안에 검사 2줄 (더하기만) |
| hyeonchang | `PartyApplication.java` | 생성자 필드 1, `create`·`modify` 안에 검사와 가린 글 넘기기 (더하기만) |
| hyeonchang | `PartyMessageApplication.java` | 생성자 필드 1, `send` 안에 검사와 가린 글 넘기기 (더하기만) |
| hyeonchang | `create-party-dialog.tsx`, `edit-party-dialog.tsx` | 칸 오류가 금칙어면 그 칸에 안내 (더하기만, 2026-12-27 승인) |
| hyeonchang | `chat-panel.tsx` | 칸 오류가 금칙어면 금칙어 안내. 기존 줄 1 변경(`t("invalid")`를 고르는 줄, 2026-12-27 승인) |
| 공용 | `ko.json`, `application.yaml`, `api/index.ts` | 더하기만 |

- 백엔드 008 저장 경로와 프론트 세 파일 모두 hyeonchang 승인 범위다(2026-12-27). `chat-panel.tsx`의 기존 줄 변경은 plan.md "다른 담당 파일"과 구현 PR 설명에 따로 적는다
- 구현 PR에서 `.review/025-forbidden-words.patch`(커밋하지 않음)로 다른 담당 파일 변경만 모아 보인다

## R13. 테스트 (원칙 II)

- 인수 `ForbiddenWordAcceptanceTest`(`@Tag("db")`): US1~US7 AC마다 하나 이상. 다섯 칸 저장 경로, 관리 API, 일괄 등록, 내려받기, 작업 이력
- 단위 `ForbiddenWordMatcherTest`: 우회, 숫자 키워드, 앞쪽 경계, 예외 단어, 가리기 범위·줄바꿈·겹침, 규모 확인(R7)
- 단위 `ForbiddenWordSeedTest`: `V29` 처음 목록의 `compare_key`가 Java 맞추기와 같고, R3 오탐·우회 목록대로 걸리고 안 걸린다
- dom `admin-forbidden-words.dom.test.tsx`(관리 화면), 기존 dom에 금칙어 안내 줄 더하기(`profile-form`, 채팅·파티 창)
- 바뀌는 기존 단언: `AdminMenusAcceptanceTest` US1-AC1·US1-AC2(메뉴 12 → 13), `AdminRolesAcceptanceTest` 권한 목록, e2e 운영 메뉴 확인. `001`·`003` spec을 먼저 고친 뒤 맞춘다(원칙 V)
- 그대로인 단언: `MyPageAcceptanceTest` US2-AC3(설정 줄만 더함, R6), `nickname-field.dom.test` US2-AC3(R1), 023 기존 단언
