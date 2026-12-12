# Data Model: 네이버 로그인 (022-naver-login)

## 마이그레이션 `V22__naver_login.sql`

dev 마지막은 `V21__signup_mail_deleted_by_admin.sql`(2026-12-13 `20ec11e`). 구현 브랜치를 딸 때 `bash scripts/check-migration-numbers.sh`와 원격 작업 브랜치의 마지막 번호를 다시 본다. 겹치면 다음 빈 번호로 바꾸고 이 문서를 고친다.

```sql
-- moa 022: 네이버 로그인. 연결 행의 이메일 확인 여부, 이메일 없는 연결, 네이버 이메일 확인 코드 쓰임
-- 스펙 specs/022-naver-login (FR-004·FR-005·FR-010, plan P3·P5)

ALTER TABLE tb_user_social_account
    MODIFY COLUMN provider VARCHAR(20) NOT NULL COMMENT '소셜 제공자 (GOOGLE, NAVER, DISCORD)',
    MODIFY COLUMN subject VARCHAR(255) NOT NULL COMMENT '제공자 계정 식별자 (구글 sub, 네이버 id; 네이버는 앱마다 다름)',
    MODIFY COLUMN email VARCHAR(255) NULL COMMENT '연결 때 제공자 이메일 (공백 제거·소문자; 바꾸지 않음; NULL: 제공자가 주지 않음)',
    ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT TRUE
        COMMENT '이메일이 확인된 것인지 (구글: 제공자 인증, 네이버: moa 코드 확인 또는 이 회원의 점유 이메일과 같음; 거짓이면 점유·주인 판단·알림 주소에 안 씀)'
        AFTER email;

ALTER TABLE tb_email_verification
    MODIFY COLUMN purpose VARCHAR(20) NOT NULL COMMENT '쓰임 (SIGNUP, PASSWORD_RESET, SOCIAL_EMAIL)';
```

- `DEFAULT TRUE`: 기존 행이 있는 테이블에 `NOT NULL` 칸을 더하므로 둔다(`docs/db.md`). 기존 행은 모두 구글(제공자 인증 이메일)이라 참이 맞다. 새 행은 코드가 늘 값을 준다
- `MODIFY COLUMN`은 정의 전체를 다시 쓴다. `provider`·`subject`·`purpose`는 타입·NULL 여부를 그대로 두고 COMMENT만 바꾼다. 실제 정의는 구현 때 `SHOW CREATE TABLE`로 한 번 더 맞춘다
- 인덱스는 그대로다(`idx_user_social_account_email`은 NULL을 가진 행도 받는다). 확인된 행만 찾는 조회는 `email`로 좁힌 뒤 `email_verified`를 거르므로 새 인덱스가 필요 없다
- `tb_email_verification.mail_kind`는 바뀌지 않는다(늘 `CODE`)

## 엔터티

### `UserSocialAccount` (`tb_user_social_account`)

| 칸 | 바뀜 |
|---|---|
| `email` | `nullable = true`. 네이버 연결(계정 관리 탭)은 이메일 없이도 된다(spec US5-AC5) |
| `emailVerified` (새) | `boolean`, 생성자 인자로 받는다. 구글 가입·연결·연동은 `true`, 네이버 코드 가입·코드 연동은 `true`, 네이버 계정 관리 탭 연결은 `email != null && 점유 주인 == 이 회원` |

- 생성자는 기존 6인자 생성자를 남기고(구글, `emailVerified = true`) 7인자를 더한다. 기존 테스트의 생성자 호출을 바꾸지 않기 위해서다
- toString에 이메일·식별자를 싣지 않는다(지금과 같음)

### `VerificationPurpose`

| 값 | 쓰임 |
|---|---|
| `SIGNUP` | 019 가입 (그대로) |
| `PASSWORD_RESET` | 019 재설정 (그대로) |
| `SOCIAL_EMAIL` (새) | 이메일을 확인하지 않는 제공자(네이버)의 처음 로그인 이메일 확인. `user_id`는 NULL |

규칙은 019 FR-007·FR-008 그대로다: 해시 저장, 10분 만료, 한 코드 5번, 같은 이메일 60초·1시간 5번(쓰임을 합쳐 셈), 인증 뒤 30분, 한 번 쓰면 버림(`consume`). 정리 작업(`deleteFinished`)도 그대로 지운다.

## 저장하지 않는 상태 (서명 쿠키, `OAuthCookies`)

| 쿠키 | 바뀜 | 담는 것 | 경로·SameSite·유효 |
|---|---|---|---|
| `oauth_email` (새) | 콜백이 심고, 코드 확인 성공·취소 때 지운다 | provider, subject, email(정규화), next | `/api/v1/auth/oauth`, Strict, 10분 |
| `oauth_signup` | 선택 칸 `vid`(verificationId) 더함 | 지금 칸 + vid | 그대로. 네이버(코드 확인 뒤)는 30분(019 `verifiedTtl`) |
| `oauth_link` | 선택 칸 `vid`, `method`(`PASSWORD`·`CODE`) 더함 | 지금 칸 + vid + method. 칸이 없으면 `PASSWORD`(지금 쿠키와 호환) | 그대로 10분 |

- 새 record `OAuthEmailPending(provider, subject, email, next)`: toString에서 provider만 보인다
- `OAuthSignup`·`OAuthLinkPending`에 `@Nullable Long verificationId`(그리고 `OAuthLinkPending.method`)를 더하고, 기존 생성자를 남긴다
- 서명 키·발급자·용도(typ)는 지금 규칙 그대로. `oauth_email`은 typ가 달라 다른 쿠키로 쓸 수 없다

## 조회 규칙 (확인되지 않은 연결 빼기, plan P5)

| 조회 | 지금 | 바뀜 | 쓰는 곳 |
|---|---|---|---|
| `UserSocialAccountReader.existsByEmail` | 이메일이 같은 연결이 있음 | 확인된 연결만 | 010 가입 확인·연결 미리 보기 |
| `UserSocialAccountReader.findEarliestEmail` | 이메일이 있는 첫 연결 | 확인된 연결만 | 018 삭제·복구 알림, 021 정지·해제 알림, 받는 곳 표시(`NoticeChannel`) |
| 해제 때 "남은 연결이 그 이메일을 쓰는지" | 같은 이메일 연결 | 확인된 연결만 | 010 FR-006 해제의 점유 정리 |
| `findByProviderAndSubject`, `providersOf` | 그대로 | 그대로 | 로그인·관리자 표시 |

## 상태 흐름 (처음 들어오는 네이버)

```text
[네이버 콜백] ──이메일 없음──▶ 로그인 화면 emailConsent
     │
     ▼ oauth_email
[이메일 확인] ──코드 틀림/만료──▶ (019 안내, 머묾)
     │ 코드 맞음 (oauth_email 지움)
     ├─ 점유 없음 ──▶ oauth_signup(vid, 30분) ──▶ [닉네임·약관] ──저장(consume vid)──▶ 회원 + 연결(verified) + 점유
     ├─ 연동 가능 ──▶ oauth_link(vid, CODE, 10분) ──▶ [안내 상자] ──연동(consume vid)──▶ 연결(verified)
     │                                                └─ 내 계정이 아니에요 ──▶ oauth_link 지움
     └─ 연동 불가 ──▶ A015 / 정지 A405·A406
```
