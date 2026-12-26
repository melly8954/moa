---

description: "기본 회원가입·로그인 (basic-signup) 작업 목록"
---

# Tasks: 기본 회원가입·로그인 (basic-signup)

**Input**: `specs/019-basic-signup/`의 설계 문서

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/auth-api.md, contracts/screens.md, quickstart.md

**Tests**: 원칙 II에 따라 AC마다 테스트를 하나 둔다(US1~US6 AC 48개, 이름에 AC 번호). CLAUDE.md에 따라 기능 코드를 먼저 끝내고 테스트 작업은 맨 끝(Phase 10)에 둔다. 마지막에 백엔드 전체(`build`, `dbTest`)와 e2e 전체를 로컬에서 돌린다: [공용] 로그인 화면과 키트 `authenticate`를 바꾸기 때문이다 (2026-11-28 사용자 지시, CLAUDE.md "로컬 검사"의 예외)

## Format: `[ID] [P?] [Story?] Description`

- **[P]**: 병렬 가능 (다른 파일, 의존 없음)
- **[Story]**: US1 가입, US2 코드 제한, US3 재설정, US4 실패 잠금, US5 이메일 양방향 중복, US6 탈퇴·파기
- **[공용]**: 키트·공용 파일. 2026-11-28 사용자 승인 범위(더하기만, plan "다른 담당 코드")를 넘으면 멈추고 묻는다
- **[haily, 승인됨]**: haily 코드. 2026-11-28 사용자 승인(더하기만). 승인한 범위를 넘으면 멈추고 묻는다
- 백엔드 `backend/src/main/java/com/moa/`는 `B/`, 테스트 `backend/src/test/java/com/moa/`는 `BT/`, 프론트 `frontend/src/`는 `F/`, 마이그레이션 `backend/src/main/resources/db/migration/`은 `MIG/`로 줄여 쓴다

---

## Phase 1: Setup (확인)

**Purpose**: 백필과 번호가 기대는 것을 먼저 확인한다

- [X] T001 **백필 전 겹침 세기·정규화 확인** (research R2 "마이그레이션 전 확인", quickstart 19). 조회만 한다. 로컬 DB(`.\gradlew.bat bootRun`으로 띄운 local MariaDB)에서 세 쿼리를 돌려 수를 적는다: (1) 겹침 `SELECT email, COUNT(DISTINCT user_id) FROM tb_user_social_account GROUP BY email COLLATE utf8mb4_bin HAVING COUNT(DISTINCT user_id) > 1`, (2) 정규화 안 된 값 `SELECT COUNT(*) FROM tb_user_social_account WHERE email COLLATE utf8mb4_bin <> LOWER(TRIM(email)) COLLATE utf8mb4_bin`, (3) ASCII 밖 값 `SELECT COUNT(*) FROM tb_user_social_account WHERE email REGEXP '[^ -~]'`. 또 `git fetch` 뒤 `origin/dev`에서 `tb_user_social_account`에 행을 넣는 코드가 여전히 `SocialAccountService.signUp` 하나이고 그 값이 `normalizeEmail`(`strip()`·`toLowerCase(Locale.ROOT)`)을 거치는지 다시 본다(2026-11-28 확인됨). 셋 중 하나라도 0이 아니거나 넣는 길이 늘었으면 **멈추고 보고한다**. 데이터가 있는 다른 환경이 있으면 사람이 같은 쿼리를 돌린다. 결과를 PR 설명에 적는다 — **이번 구현** (2026-11-28, 로컬 DB `moa-mariadb-1`, 조회만): 소셜 연결 0행(회원 0명)이라 겹침 0·정규화 안 된 값 0·ASCII 밖 값 0. `utf8mb4_unicode_ci` 묶음 수와 `utf8mb4_bin` 묶음 수도 0으로 같다. 넣는 길은 여전히 `SocialAccountService.signUp` 하나(`checkSignUp`의 `normalizeEmail` 값을 `oauth_signup` 쿠키로 넘김). 공용 서버 DB는 없다(각자 로컬, 018 T062와 같다). 로컬 DB의 Flyway는 V13까지라 다음 `bootRun`에서 V14부터 적용된다
- [X] T002 구현 브랜치 `feat/019-basic-signup`을 최신 `dev`에서 딴 뒤 확인한다: MIG/의 마지막 번호(계획 때 `V14`), B/common/exception/ErrorCode.java에 `A501`~`A504`, `B501`~`B508`이 비었는지(research R12), `tb_purge_log.target`의 지금 COMMENT 값 목록(data-model "파기 이력 대상"), `PurgeTarget` 값, 010 US5(연결·해제)가 그사이 구현됐는지. 다르면 data-model·contracts·이 파일의 번호·값을 먼저 고친다 — **이번 구현** (2026-11-28, dev `bfab08c` = #164 병합 461a0a4 + #161 012 구현): 마지막 마이그레이션 `V14__customer_center.sql` → 019는 **`V15__basic_signup.sql`**(PR 직전 다시 본다, T063). `A501`~`A504`·`B501`~`B508` 비어 있음. `tb_purge_log.target` 지금 COMMENT는 V14의 `(LOGIN_HISTORY, NOTIFICATION, REFRESH_TOKEN, RICH_TEXT_IMAGE, MEMBER, INQUIRY)`, `PurgeTarget`도 같은 6개. 010 US5(연결·해제)는 아직 없다(T039는 가입 길만). #161이 `sign-in/page.tsx`·`sign-up/nickname/page.tsx`를 바꿨으므로 T027·T028은 지금 dev 파일 위에서 한다. 계획과 다른 번호·값 없음
- [X] T003 haily에게 알린다(승인은 2026-11-28 사용자가 함): 005 `ko.json` 실패 사유 한 줄, 013 `PurgeTarget` 두 값·COMMENT·화면 문구, 001 로그인 화면 링크 두 개, 002는 코드 변경 없음(관리자 계정에도 임시 잠금). 013 contracts·data-model 값 목록은 haily가 고친다 (plan "다른 담당 코드") — **이번 구현**: 2026-11-28 사용자가 haily에게 보냈다

**Checkpoint**: 세 쿼리가 0이고, 번호·값이 계획과 같다

---

## Phase 2: Foundational (스키마, 설정, 공용 부품)

**Purpose**: 모든 스토리가 기대는 것. 이 단계 끝에 `.\gradlew.bat build`가 통과해야 한다

- [X] T004 MIG/V<다음 번호>__basic_signup.sql (번호는 T002에서 본 마지막 + 1, PR 직전에 다시 본다). 머리 주석 `-- moa: 회원 이메일, 이메일 점유(소셜 이메일 백필), 이메일 인증 코드, 로그인 실패 잠금. 스펙 specs/019-basic-signup (FR-005~FR-008, FR-015, FR-021, research.md R1·R2·R3·R6)`. data-model.md 그대로:
  - `tb_user_email`: `user_id BIGINT NOT NULL` PK, `email VARCHAR(255) NOT NULL COLLATE utf8mb4_bin COMMENT '인증한 회원 이메일 (공백 제거·소문자; utf8mb4_bin: 점유 해시와 같은 바이트 기준)'`, `verified_at DATETIME(6) NOT NULL COMMENT '이메일 인증 시각'`, `created_at`·`updated_at DATETIME(6) NOT NULL`, `UNIQUE KEY uk_user_email_email (email)`, 테이블 COMMENT `'회원 이메일 (PK: 1:1 테이블; 가입 인증·비밀번호 재설정에만 씀)'`
  - `tb_email_claim`: `id` PK, `email_hash CHAR(64) NOT NULL COMMENT '이메일 해시 (SHA-256 소문자 16진; 공백 제거·소문자 이메일)'`, `user_id BIGINT NOT NULL COMMENT '점유한 회원 ID'`, `created_at DATETIME(6) NOT NULL COMMENT '점유한 시각'`, `UNIQUE KEY uk_email_claim_email_hash (email_hash)`, `KEY idx_email_claim_user_id (user_id)`, 테이블 COMMENT `'이메일 점유 (감사 열 없음: 가입·연결 때 넣고 파기·연결 해제 때 삭제)'`
  - 백필: `INSERT INTO tb_email_claim (email_hash, user_id, created_at) SELECT SHA2(email, 256), MIN(user_id), MIN(created_at) FROM tb_user_social_account GROUP BY email COLLATE utf8mb4_bin;` (`LOWER(TRIM())`으로 감싸지 않는다, research R2)
  - `tb_email_verification`: data-model 표의 열·타입·COMMENT 그대로(`email_hash CHAR(64)`, `purpose VARCHAR(20)` `'쓰임 (SIGNUP, PASSWORD_RESET)'`, `mail_kind VARCHAR(20)` `'보낸 메일 (CODE, ALREADY_REGISTERED, NONE)'`, `user_id BIGINT NULL`, `code_hash CHAR(64) NOT NULL`, `status VARCHAR(20)` `'상태 (PENDING, VERIFIED, CONSUMED, REVOKED, LOCKED, SEND_FAILED)'`, `failed_attempts TINYINT NOT NULL`, `expires_at`·`created_at DATETIME(6) NOT NULL`, `verified_at`·`consumed_at DATETIME(6) NULL`), 인덱스 `idx_email_verification_email_hash_created_at`, `idx_email_verification_user_id`, `idx_email_verification_expires_at`, 테이블 COMMENT `'이메일 인증 코드 (감사 열 없음: 요청마다 한 행, 1일 뒤 삭제)'`
  - `tb_login_failure`: `id` PK, `login_key VARCHAR(50) NOT NULL`, `failed_count TINYINT NOT NULL`, `last_failed_at DATETIME(6) NOT NULL`, `locked_until DATETIME(6) NULL COMMENT '임시 잠금 풀리는 시각 (NULL: 안 잠김)'`, `UNIQUE KEY uk_login_failure_login_key (login_key)`, `KEY idx_login_failure_last_failed_at (last_failed_at)`, 테이블 COMMENT `'로그인 실패 기록 (감사 열 없음: 성공하면 삭제, 1일 뒤 삭제)'`
  - [haily, 승인됨] `ALTER TABLE tb_purge_log MODIFY COLUMN target VARCHAR(30) NOT NULL COMMENT '<T002에서 본 값 목록>, EMAIL_VERIFICATION, LOGIN_FAILURE)'`
  - `DEFAULT`·외래 키 없음. 엔진·문자셋·정렬은 V1의 다른 테이블과 같다. 다 쓰면 `bash scripts/check-migration-numbers.sh`
  - **이번 구현**: `V15__basic_signup.sql`로 만들었고, dev에 `V15__party.sql`(008)이 들어와 T063에서 `V16__basic_signup.sql`로 옮겼다. 카운터 두 칸(TINYINT)은 엔터티에 `@JdbcTypeCode(SqlTypes.TINYINT)`를 달았다(ddl validate). bootRun 확인은 사용자가 한다
- [X] T005 [P] [공용] backend/build.gradle에 `implementation 'org.springframework.boot:spring-boot-starter-mail'` 한 줄 (더하기만)
- [X] T006 [P] [공용] 설정 (더하기만, research R5 표): backend/src/main/resources/application.yaml에 `app.mail`(`sender`, `from`, `from-name`), `spring.mail`(`host` `${MAIL_HOST:smtp.gmail.com}`, `port` `${MAIL_PORT:587}`, `username`, `password`, `properties.mail.smtp.auth: true`, `starttls.enable: true`, 시간 제한 5초), `app.email-verification`(`code-ttl 10m`, `resend-interval 60s`, `hourly-limit 5`, `max-attempts 5`, `verified-ttl 30m`), `app.login-failure`(`max-attempts 5`, `lock-duration 15m`). **`app.mail.sender` 기본값: application-local.yaml·backend/src/test/resources/application-test.yaml은 `${MAIL_SENDER:fake}`, application-dev.yaml·application-prod.yaml은 `${MAIL_SENDER:off}`** — 새 설정 없이 dev를 받아도 돌아야 한다(꼭 지킬 것). backend/.env.example에 `MAIL_SENDER`, `MAIL_FROM`, `MAIL_FROM_NAME`, `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`(Gmail 앱 비밀번호, 값 없음), `EMAIL_CODE_*`, `LOGIN_FAILURE_*` 이름과 한 줄 설명
- [X] T007 [P] B/common/exception/ErrorCode.java에 contracts/auth-api.md "오류 코드" 표의 12개(`A501`~`A504`, `B501`~`B508`, HTTP 상태 그대로)
- [X] T008 [P] B/api/service/user/EmailNormalizer.java: 010 `SocialAccountService.normalizeEmail`을 그대로 옮긴다(`strip()` 뒤 `toLowerCase(Locale.ROOT)`, 비면 null, **NFC 없음**). `SocialAccountService`는 이것을 부르게 바꾼다(동작 그대로, 010 테스트가 기준). 해시 `sha256Hex(normalized)` = UTF-8 바이트 SHA-256 소문자 16진도 여기 둔다(점유 표용, MariaDB `SHA2`와 같은 값)
- [X] T009 [P] B/api/service/auth/EmailHasher.java: HMAC-SHA256(키는 `JwtProperties.secret()`에서 용도 문자열 `moa:email-verification`으로 나눈 값) — `emailHash(normalized)`, `codeHash(verificationId, code)`. 6자리 코드 만들기는 `SecureRandom` (research R3)
- [X] T010 [P] 엔터티·리포지토리 (data-model.md, `docs/db.md` "엔터티" — `@Table`을 늘 적고 인덱스는 엔터티에 적지 않는다): B/api/entity/user/UserEmail.java(`BaseTimeEntity`, `@HardDelete`), B/api/entity/user/EmailClaim.java(`@HardDelete`), B/api/entity/auth/EmailVerification.java(+ `VerificationPurpose`, `MailKind`, `VerificationStatus` enum), B/api/entity/auth/LoginFailure.java, 각각 B/api/repository/{jpa,reader,writer}/ 아래 Reader·Writer. `EmailVerificationReader.findLatestForUpdate(emailHash, purpose)`, `countSince(emailHash, since)`(`SEND_FAILED` 제외), `EmailClaimReader.findByEmailHash`, `UserEmailReader.findByEmail`
- [X] T011 [P] [haily, 승인됨] B/common/purgelog/PurgeTarget.java에 `EMAIL_VERIFICATION`(이메일 인증 코드), `LOGIN_FAILURE`(로그인 실패 기록) 두 값 (더하기만)
- [X] T012 메일 부품 (research R5): B/common/mail/AuthMailSender.java(`sendSignupCode(to, code)`, `sendAlreadyRegistered(to)`, `sendPasswordResetCode(to, code)`), AuthMailTemplates.java(제목·본문 한국어, 보내는 이름 `moa`, US2-AC7의 코드·10분·쓰임·"요청하지 않았다면 무시" / US5-AC6 안내 문구), AuthMailProperties.java(`@ConfigurationProperties("app.mail")` + `@Validated`), SmtpAuthMailSender.java(`JavaMailSender`), FakeAuthMailSender.java(메모리 우편함 최근 50통, 읽기·비우기), OffAuthMailSender.java(보내지 않음). `sender` 값으로 하나만 빈이 되게 한다. `smtp`인데 `from`·`username`·`password` 중 비면 경고 한 줄(값은 쓰지 않는다)과 함께 off로 동작한다. 로그에 이메일 원문·코드를 쓰지 않는다 (FR-020) — **이번 구현**: 구현을 고르는 `AuthMailConfig`(`@Bean`)와 `AuthMail` 종류 enum을 더했다. `sender`가 비면(.env의 `MAIL_SENDER=`) off로 본다. SMTP 예외 문장에는 받는 주소가 들어 있을 수 있어 로그에는 예외 종류만 쓴다
  - **2026-12-05 연동으로 다시 고칠 것**: 안내 메일(`sendAlreadyRegistered`) 문구를 spec US5-AC6("소셜 계정으로 로그인해 왔다면 그 계정으로 로그인하라")에 맞춘다. 연동할 수 있는 소셜 회원의 이메일은 안내 메일이 아니라 코드 메일이다(메일 종류는 Application이 정한다, T024 아래) → T065
- [X] T013 B/common/mail/AuthMailListener.java: `AuthMailRequested` 이벤트(받는 주소, 종류, 코드, verificationId — 메모리에만)를 `@TransactionalEventListener(AFTER_COMMIT)` + `@Async`로 받아 보낸다. 실패하면 그 행을 새 트랜잭션에서 `SEND_FAILED`로 바꾸고 건수·종류만 로그에 남긴다 (research R5) — **이번 구현**: 레이어 규칙(ArchitectureTest: 트랜잭션은 Application만, Writer는 Service만 부름) 때문에 `B/api/application/v1/auth/AuthMailListener.java`에 두고 `EmailVerificationService.markSendFailed`를 부른다
- [X] T014 B/api/controller/local/LocalMailOutboxController.java: `GET /api/local/mail-outbox` → `FakeAuthMailSender`의 우편함(받는 주소, 종류, 코드, 시각). **`@Profile("local")` + `@ConditionalOnBean(FakeAuthMailSender.class)`**, `@PermitAll`. 보안 설정에 `/api/local/**`를 따로 열지 않는다 (꼭 지킬 것, research R5) — **이번 구현**: `@Profile("local")`만 걸고, 가짜 발송기가 아니면(local에서 smtp·off) 404를 준다. 컴포넌트 스캔의 `@ConditionalOnBean`은 순서에 따라 믿을 수 없어 쓰지 않았다
- [X] T015 B/common/security/email/EmailFlowCookies.java: `OAuthCookies`를 본뜬 서명 쿠키 두 개 (research R4). `email_signup`(`verificationId`, `email`, Path `/api/v1/auth/sign-up`), `password_reset`(`verificationId`, `userId`, Path `/api/v1/auth/password-reset`), 둘 다 HttpOnly·SameSite=Strict·30분(`app.email-verification.verified-ttl`), `iss` = `<JWT 발급자>:email`, `typ`로 용도 구별, `secure`는 `AuthProperties.refreshCookie().secure()`. 010 파일은 고치지 않는다
  - **2026-12-05 연동으로 다시 고칠 것**: `email_signup`(`SignupTicket`)에 대상 회원 id(없으면 새 가입)를 더한다 → T064 (research R9 "아이디·비밀번호 더하기")
- [X] T016 B/api/service/auth/EmailClaimService.java (research R2): `claim(userId, normalizedEmail)` — 그 해시 행이 이미 그 회원 것이면 아무것도 안 하고, 아니면 `saveAndFlush`(남의 것이면 `DataIntegrityViolationException` → 호출한 쪽이 B506·B507로 바꾼다), `ownerOf(normalizedEmail)`, `isMemberEmail(userId, normalizedEmail)`(B506·B507 가르기), `releaseIfUnused(userId, normalizedEmail)`(010 US5 해제용), `deleteAllOf(userId)`(018 파기용) — **이번 구현**: 이름을 `B/api/service/user/EmailClaims.java`(@Component)로 했다. Service는 다른 Service를 부르지 않는 규칙이라 010 `SocialAccountService`가 부를 수 있게 `…Service`로 끝나지 않게 했다. `claim`은 남의 것이면 false를 돌려주고 오류는 부르는 쪽이 고른다. `deleteAllOf`는 US6(T042) 때 `MemberPurgeRepository`로 한다
- [X] T017 B/api/service/auth/EmailVerificationService.java (research R3, data-model "상태"): `request(purpose, email)` — 정규화 → 해시 → 그 해시의 마지막 행 `FOR UPDATE` → 60초 안이면 B504(`retryAfterSeconds`), 1시간에 5개면 B505 → 앞 행 `REVOKED` → 메일 종류 정하기(가입: 점유 표에 있으면 `ALREADY_REGISTERED`, 아니면 `CODE` / 재설정: R10 조건의 회원이면 `CODE`+`user_id`, 아니면 `NONE`) → 행 넣기(코드를 안 보내도 무작위 코드의 해시) → `AuthMailRequested` 발행(`NONE`이면 발행 안 함). 응답은 계정 유무와 상관없이 같다. `verify(purpose, email, code)` — 마지막 행이 `PENDING`·만료 전이 아니면 B502(만료)·B503(잠김)·B501, 틀리면 원자적 `failed_attempts + 1`(5면 `LOCKED`, B503), 맞으면 `VERIFIED`. `consume(verificationId, purpose)` — `UPDATE … SET status='CONSUMED', consumed_at=now WHERE id=? AND status='VERIFIED' AND verified_at > now - 30분` 1행이 아니면 false. 메일이 꺼졌으면(`off`) A504 — **이번 구현**: `verify`는 예외 대신 `VerifyOutcome`을 돌려주고 `requireVerified`가 B501~B503을 던진다. 예외로 트랜잭션이 되돌아가면 틀린 횟수가 사라지기 때문이다(Application이 verify를 새 트랜잭션에서 커밋한 뒤 requireVerified를 부른다, T024·T033). 메일 종류(CODE·ALREADY_REGISTERED·NONE)와 재설정 대상은 다른 도메인을 보므로 Application이 정해 넘긴다
- [X] T018 [P] B/api/service/auth/LoginIdPolicy.java(`^[a-z][a-z0-9_]{3,19}$`를 소문자로 바꾼 뒤 검사, 예약 접두어 `admin`, `administrator`, `root`, `system`, `moa`, `operator`, `support`, `test` 막기), B/api/service/auth/PasswordPolicy.java(8~100자, 영문·숫자 각 1개 이상, 아이디와 같지 않음). V001 칸 오류 모양은 기존과 같다 (FR-003·FR-004)
- [X] T019 B/api/service/user/MemberSignupSupport.java (research R9): `SocialAccountService`의 `requireCurrentTerms`·`saveProfile`(태그 고르기·`lastAttempt`)과 약관 동의 기록 저장을 옮긴다. `SocialAccountService`는 이것을 부른다. 010 동작은 그대로(010 테스트가 기준)
- [X] T020 [P] [공용] frontend/messages/ko.json: 새 `emailAuth` 묶음(contracts/screens.md의 모든 문구), `errors`에 `A501`~`A504`·`B501`~`B508`. [haily, 승인됨] `loginHistory.failure.A501` = "임시 잠금", 파기 이력 대상 이름 `EMAIL_VERIFICATION` "이메일 인증 코드"·`LOGIN_FAILURE` "로그인 실패 기록" (더하기만)
- [X] T021 [P] F/api/index.ts에 `api.v1.auth.emailSignup.{availability, requestCode, verifyCode, signUp}`, `api.v1.auth.passwordReset.{requestCode, verifyCode, reset}`, F/types/email-auth.ts(손으로 쓴 임시 타입, T056에서 생성 타입으로 바꾼다)

**Checkpoint**: `.\gradlew.bat build`(validate 포함 기존 테스트 통과)와 `bootRun`으로 Flyway·`ddl-auto: validate` 통과

---

## Phase 3: User Story 1 - 이메일을 인증하고 아이디·비밀번호로 가입한다 (Priority: P1) 🎯 MVP

**Goal**: 새 이메일로 코드를 받아 인증하고 계정 정보를 넣어 `USER`로 가입·로그인한다

**Independent Test**: quickstart 1~4

- [X] T022 [US1] B/api/application/v1/auth/EmailSignupApplication.java (research R9): `signUp(cookie, command)` — 태그 충돌이면 새 트랜잭션으로 최대 `NicknameTags.MAX_ATTEMPTS`번. 한 트랜잭션에서: 쿠키 읽기(없으면 A502) → `consume`(false면 A502) → `LoginIdPolicy`·`PasswordPolicy`·닉네임 → 아이디 중복(`existsByLoginIdIncludingWithdrawn`, B508) → `User`(USER, bcrypt, `password_change_required` false) 저장 → `EmailClaimService.claim`(중복이면 롤백, B506·B507) → `UserEmail`(verified_at = 행의 verified_at. `EmailClaims.claim`이 성공(flush)한 뒤에만 저장한다. `uk_user_email_email` 위반은 원인(cause)을 붙이지 않은 `ServiceException(B506)`으로 바꾼다 — 드라이버 문구에 이메일 원문이 있어 스택으로 로그에 남지 않게, `docs/privacy.md` "파기 방법" 로그 파일) → `MemberSignupSupport`로 프로필·약관 → 토큰 발급, `LoginAttemptedEvent.succeeded` (FR-001·FR-006·FR-009·FR-010) — **이번 구현**: 레이어 규칙(Application은 오류를 던지지 않음, Service는 자기 도메인 Reader·Writer만)에 따라 쿠키·한 번 쓰기는 `EmailVerificationService.requireConsumed`(없음·만료·이미 씀 → A502, 맞힌 시각을 돌려줌), 회원 쪽(규칙 → B508 → `User` → 점유 → `UserEmail` → 프로필·약관)은 새 B/api/service/user/EmailSignupService.java에 두고 Application이 한 트랜잭션으로 묶는다. 점유 실패는 지금 B506 하나이고 B506·B507 가르기는 T040에서 한다. 규칙 두 개(점유 뒤 저장, 원인 없는 B506)는 BT/api/service/user/EmailSignupServiceTest.java가 본다
  - **2026-12-05 연동으로 다시 고칠 것**: `signUp`은 대상 회원이 있는 쿠키(더하기)를 받지 않는다(A502). 더하기는 새 `addCredentials` → T066 (contracts "계정 만들기"·"더하기")
- [X] T023 [US1] B/api/repository/jpa/user/UserRepository(또는 Reader)에 `existsByLoginIdIncludingWithdrawn(loginId)` native(`active_key = 1`인 행, 탈퇴 유예 포함) (research R8) — **이번 구현**: 새 메서드를 만들지 않았다. 기존 `UserRepository.findByLoginId`(018, native `deleted_at is null` = `active_key = 1`, 탈퇴 유예 포함, `utf8mb4_unicode_ci`라 대소문자 무시)가 같은 조건이라 `UserReader.findByLoginId`를 쓴다. 키트·여러 담당이 고친 공용 파일을 건드리지 않으려는 것이다
- [X] T024 [US1] B/api/controller/v1/auth/ApiEmailSignupController.java (contracts/auth-api.md "가입"): `GET /sign-up/availability`, `POST /sign-up/email-codes`(202), `POST /sign-up/email-codes/verify`(200 + `email_signup` 쿠키), `POST /sign-up`(201, 010 sign-up과 같은 로그인 응답, 쿠키 지움). 모두 `@PermitAll`. 요청 DTO에 `@Email @Size(max=254)`, `@Pattern("\\d{6}")` — **이번 구현**: 코드 받기·확인도 B/api/application/v1/auth/EmailSignupApplication.java에 두었다(받기: 점유 표에 있으면 `ALREADY_REGISTERED`, 아니면 `CODE` / 확인: 결과를 먼저 커밋한 뒤 B501~B503). 코드 확인의 B506·B507(US5-AC5)은 T040에서 더한다. 요청 DTO는 B/api/controller/v1/auth/request/의 `EmailCodeRequest`·`EmailCodeVerifyRequest`(재설정도 함께 쓴다)·`EmailSignUpRequest`. US1-AC2~AC11 인수 테스트는 T050 파일 BT/api/EmailSignupAcceptanceTest.java에 먼저 두었다
  - **2026-12-05 연동으로 다시 고칠 것**: 코드 받기의 메일 종류를 점유 주인으로 셋으로 가른다(주인 없음·더할 수 있는 소셜 회원 → `CODE`, 그 밖 → `ALREADY_REGISTERED`). 코드 확인은 그 시점의 주인으로 응답 `next`(`ACCOUNT`/`ADD_CREDENTIALS`, 닉네임·태그·제공자)와 쿠키의 대상 회원을 정한다 → T064 (research R2 "메일 종류와 연동")
- [X] T025 [P] [US1] F/components/auth/email-code-step.tsx: 이메일 → 코드 받기 → 6칸 코드, 남은 시간 10:00, 다시 받기(60초 꺼짐·남은 초), 늘 보이는 스팸함 안내, B501(남은 횟수)·B502·B503·B504·B505 안내. 가입·찾기가 함께 쓴다 (contracts/screens.md) — **이번 구현**: 코드 칸은 `ui/input-otp`(6칸). 이메일은 코드를 보낸 뒤 읽기만이고 "이메일 바꾸기"로 처음부터. B504면 서버가 준 초까지 다시 받기를 끈다. B506·B507 등 화면마다 다른 길은 `errorExtra`로 받는다. 스키마는 F/lib/schemas/email-sign-up.ts. 새 문구는 `emailAuth.changeEmail`, `emailAuth.signUp.loginId*`·`password*` 더하기만. 테스트 tests/unit/sign-up-page.dom.test.tsx(US1-AC2·AC3, US2-AC1·AC2)
- [X] T026 [US1] F/app/(public)/sign-up/page.tsx: `email-code-step`으로 인증 → `/sign-up/account`. `availability.emailSignupEnabled = false`면 안내만. 로그인한 사람이면 첫 화면으로 (FR-011, US1-AC12) — **이번 구현**: 인증한 이메일은 주소 대신 sessionStorage(F/lib/sign-up-email.ts)로 2단계에 넘긴다. 로그인 확인은 F/components/auth/use-redirect-if-signed-in.ts(처음 열면 리프레시로 한 번 확인, SilentAuth와 같다). 테스트 US1-AC12
  - **2026-12-05 연동으로 다시 고칠 것**: 코드 확인 응답의 `next`가 `ADD_CREDENTIALS`면 닉네임·태그·제공자를 sessionStorage에 두고 `/sign-up/add-credentials`로 간다 → T067 (contracts/screens.md)
- [X] T027 [US1] F/app/(public)/sign-up/account/page.tsx: 인증한 이메일(읽기만), 아이디·비밀번호·확인·닉네임(010 닉네임 칸 부품)·약관(`012-terms-privacy` FR-005 부품), 칸 아래 오류, A502면 안내와 `/sign-up`으로. 성공하면 010 가입과 같은 로그인 처리와 이동 (US1-AC3~AC10) — **이번 구현**: 약관 칸은 새 부품 F/components/auth/sign-up-terms.tsx(010 화면과 같은 모양. 010 sign-up/nickname 화면은 바꾸지 않았다, 옮기는 것은 후속). 닉네임 칸은 010과 같은 문구·규칙(`NICKNAME_PATTERN`). A502면 안내와 /sign-up 링크(자동 이동은 안내가 사라져 하지 않는다). 저장한 이메일이 없으면 /sign-up으로. 테스트 tests/unit/sign-up-account-page.dom.test.tsx(US1-AC3·AC4·AC7·AC8·AC9·AC10)
- [X] T028 [US1] [공용] [haily, 승인됨] F/app/(public)/sign-in/page.tsx: 아이디·비밀번호 폼 아래 "회원가입"(→ `/sign-up`), "아이디·비밀번호 찾기"(→ `/sign-in/find`) 링크 두 개 (더하기만, US1-AC1) — **이번 구현**: "회원가입"(→ `/sign-up`) 링크만 더했다(사용자 승인, 더하기만). **찾기 링크는 T034로 옮김**(`/sign-in/find` 화면과 함께). 테스트 tests/unit/sign-in-links.dom.test.tsx(US1-AC1, 회원가입 링크 href)

**Checkpoint**: quickstart 1~4가 된다

---

## Phase 4: User Story 2 - 인증 코드의 만료·재발송·시도 제한 (Priority: P1)

**Goal**: 만료·간격·횟수·시도 제한이 화면과 메일에 맞게 보인다 (규칙 자체는 T017)

**Independent Test**: quickstart 7·8

- [X] T029 [US2] T017의 제한이 contracts 오류(`retryAfterSeconds`, `remainingAttempts`)를 응답 본문에 담는지 맞춘다. B/common/exception의 오류 응답에 추가 필드를 담는 기존 방식이 없으면 `ServiceException` 상세 맵으로 담는다 (US2-AC1~AC6) — **이번 구현**: T017에서 이미 `ServiceException.withDetails`로 B504 `retryAfterSeconds`, B501 `remainingAttempts`를 `ErrorResponse.details`에 담고 있어 코드는 그대로 두고 인수 테스트만 더했다(EmailSignupAcceptanceTest US2-AC1·AC2·AC4·AC5·AC6). **US2-AC3**(가입·재설정 합산)은 재설정 API가 생기는 US3(T032·T033) 때 같은 파일에 더한다
- [X] T030 [P] [US2] AuthMailTemplates의 코드 메일 본문을 US2-AC7대로 다듬는다: 6자리 코드, "10분 안에 입력", 쓰임(가입/비밀번호 재설정), "요청하지 않았다면 이 메일을 무시해 주세요" — **이번 구현**: T017의 본문이 이미 네 가지를 담고 있어 고치지 않았다. 단위 테스트 BT/common/mail/AuthMailTemplatesTest(US2-AC7, build에서 돈다)
- [X] T031 [US2] F/components/auth/email-code-step.tsx에서 서버 `retryAfterSeconds`로 다시 받기 남은 초를 맞추고, B502면 다시 받기 단추를 바로 켠다 (US2-AC1·AC2) — **이번 구현**: B502·B503이면 다시 받기를 바로 켠다. "이메일 바꾸기" 뒤 같은 이메일로 받다가 B504면 앞선 코드 단계로 돌아가고 `retryAfterSeconds`로 단추를 맞춘다. tests/unit/sign-up-page.dom.test.tsx: US2-AC1은 준비값(다시 받기 간격 0→60)만 바꿔 단추가 바로 켜지는지 보게 했고 단언은 그대로, US2-AC2는 B504 확인을 끝에 더했다

---

## Phase 5: User Story 3 - 이메일 코드로 비밀번호를 재설정한다 (Priority: P1)

**Goal**: 이메일만으로 코드를 받아 아이디를 보고 새 비밀번호를 정한다. 계정 유무가 드러나지 않는다

**Independent Test**: quickstart 9·10·12

- [X] T032 [US3] B/api/application/v1/auth/PasswordResetApplication.java (research R10): 코드 확인이 맞으면 `password_reset` 쿠키 + `loginId`. `reset(cookie, newPassword)` — 쿠키(없으면 A503) → `consume`(false면 A503) → `PasswordPolicy` → `User.changePassword` → 비밀번호 변경 요구 해제 → `AuthTokenService.revokeAll(userId)` → `LoginFailureService.clear(loginId)` (T035 뒤에 잇는다). 메일 대상 판단(R10): `tb_user_email`에 있고, `User` 기본 조회로 찾히고(탈퇴·지움 아님), 비밀번호가 있고, 관리자 잠금이 아님 (FR-012~FR-014, US3-AC1~AC8) — **이번 구현**: 판단·저장은 B/api/service/user/PasswordResetService.java(mailTarget·loginIdOf·reset), 흐름은 PasswordResetApplication. 저장 트랜잭션은 쿠키 → `requireConsumed` → 대상 확인 → `PasswordPolicy` → `changePassword`(변경 요구 해제), 커밋 뒤 `revokeAll`. 코드를 맞혔지만 그사이 대상이 아니게 됐으면(탈퇴·관리자 잠금 등) 코드 확인 단계에서 A503 — contracts/auth-api.md 코드 확인 오류 목록과 spec.md Edge Cases에 더했다. **`LoginFailureService.clear(loginId)` 잇기와 US3-AC5 테스트는 T035로 옮김**(임시 잠금이 T035에서 생긴다). 인수 테스트 BT/api/PasswordResetAcceptanceTest(US3-AC1·AC2·AC3·AC4·AC6·AC7·AC8), EmailSignupAcceptanceTest에 US2-AC3(가입·재설정 합산)
- [X] T033 [US3] B/api/controller/v1/auth/ApiPasswordResetController.java: `POST /password-reset/email-codes`(202, 계정 유무와 같은 응답), `POST /password-reset/email-codes/verify`(200 `{loginId}` + 쿠키), `POST /password-reset`(204, 쿠키 지움). `@PermitAll` — **이번 구현**: 요청 DTO `PasswordResetRequest(newPassword)`, 응답 `PasswordResetVerifiedResponse(loginId)`. 코드 받기·확인 요청은 가입의 `EmailCodeRequest`·`EmailCodeVerifyRequest`를 함께 쓴다. 쿠키는 기존 `EmailFlowCookies.writeReset·readReset·clearReset`
- [X] T034 [US3] F/app/(public)/sign-in/find/page.tsx: `email-code-step`(안내 "가입된 이메일이면 코드를 보냈어요"), 늘 보이는 "소셜 계정으로 가입했다면 그 계정으로 로그인해 주세요", 2단계 "아이디는 {loginId}예요" + 새 비밀번호·확인 → `/sign-in?reset=done`. A503이면 처음부터. F/app/(public)/sign-in/page.tsx의 `reset=done` 안내 한 줄은 T028과 같은 파일에 더하기만 (US3). T028에서 옮겨 온 "아이디·비밀번호 찾기"(→ `/sign-in/find`) 링크도 F/app/(public)/sign-in/page.tsx의 회원가입 링크 옆에 더한다([공용], 고치기 직전에 멈추고 diff를 보인다). 링크 확인은 tests/unit/sign-in-links.dom.test.tsx에 더한다(US1-AC1) — **이번 구현**: 아이디는 화면 상태에만 둔다(주소·저장소에 남기지 않음). 재설정 스키마 `passwordResetSchema(loginId)`(F/lib/schemas/email-sign-up.ts). `reset=done` 안내는 새 부품 F/components/auth/reset-done-notice.tsx를 로그인 화면에 `<Suspense>`로 더했다. 로그인 화면([공용])에는 찾기 링크·안내 부품만 더했고(사용자 승인), T028 주석을 맞게 고쳤다. 새 문구 없음. 테스트 tests/unit/find-account-page.dom.test.tsx(US3-AC1·AC3·AC4·AC7), reset-done-notice.dom.test.tsx(US3-AC4 로그인 화면 안내), sign-in-links.dom.test.tsx에 찾기 링크 href(US1-AC1)

---

## Phase 6: User Story 4 - 로그인 실패가 이어지면 잠시 잠긴다 (Priority: P1)

**Goal**: 같은 아이디로 연속 5번 틀리면 15분 잠긴다. 관리자·운영자도 같다. 없는 아이디도 같은 응답이다

**Independent Test**: quickstart 11·13·14·15

- [X] T035 [US4] B/api/service/auth/LoginFailureService.java (research R6): `@Transactional`을 두지 않는다(트랜잭션 경계는 Application, ArchitectureTest). 부르는 Application의 트랜잭션에서 돈다. `keyOf(loginId)` — `strip().toLowerCase(Locale.ROOT)` 50자 자름. `reserve(loginId)` — `LoginFailureWriter.lock`(`INSERT … ON DUPLICATE KEY UPDATE` 뒤 `SELECT … FOR UPDATE`), `locked_until > now`면 세지 않고 잠금 시각을 담은 `Attempt`, `locked_until <= now`면 0부터, 앞선 횟수가 이미 5면 비밀번호를 보지 않고 지금 15분 잠금(SC-003), 아니면 `failed_count + 1` 적음. 던지지 않고 `Attempt`를 돌려준다(커밋되게). `requireNotLocked(loginId, attempt)` — 잠금이면 `LoginAttemptedEvent.failed(loginId, "A501")` 남기고 A501(`lockedUntil`). `recordFailure(attempt, ex)` — A006이고 센 값이 5 이상이면 `locked_until = now + 15분` 적고 그 시각을 돌려줌, A007·A401·A402(비밀번호를 맞힌 뒤의 실패)면 행 지움. `failure(lockedUntil, ex)` — 잠갔으면 A501, 아니면 원래 오류. `clear(loginId)` — 행 지움. 역할로 가르지 않는다(관리자 포함, FR-015) — **T032에서 옮겨 옴**: `PasswordResetApplication.reset` 저장 트랜잭션에 `LoginFailureService.clear(loginId)`를 잇고, US3-AC5(재설정하면 임시 잠금·실패 횟수가 풀림) 테스트를 BT/api/PasswordResetAcceptanceTest에 더한다 — **이번 구현**: 위 설계대로. 재설정 연결은 `PasswordResetService.reset`이 아이디를 돌려주고 `PasswordResetApplication.reset` 저장 트랜잭션 끝에서 `clear`(비밀번호 저장과 함께 커밋·롤백되게 REQUIRES_NEW가 아니다). 단위 테스트 BT/api/service/auth/LoginFailureServiceTest(키 정규화, SC-003 여섯째 잠금, US4-AC4 지난 잠금, US4-AC2 다섯째 잠금, R7 A007이면 지움). US3-AC5는 PasswordResetAcceptanceTest에 더했다
- [X] T036 [US4] [공용] B/api/application/v1/auth/AuthTokenApplication.java `login` (research R7 표, "moa 019" 주석): 전파를 `REQUIRES_NEW`로 설정한 `TransactionTemplate`으로 단계마다 따로 커밋한다(나중에 위에 트랜잭션이 붙어도 실패 기록이 롤백되지 않게). ① `reserve` 커밋 → `requireNotLocked`(A501) ② `userService.authenticate`(지금 그대로: 비밀번호 → 관리자 잠금 A007 → 탈퇴 A401·A402) ③ 예외면 `recordFailure` 커밋 → `throw failure(...)`(접속 이력은 authenticate가 남긴 A006, 응답은 A501 또는 원래 오류) ④ 성공이면 `clear` 커밋 → 토큰 발급. 키트 `UserService`는 고치지 않는다(계획에서 바꿈: `authenticate` 안에 두면 Service→Service 호출과 Service의 트랜잭션 경계가 ArchitectureTest에 걸린다, research R6·R7). 기존 한 줄(`authenticate` 호출)을 `try` 안에 넣고 나머지는 더한다 — **이번 구현**: 사용자 승인 뒤 반영(2026-12-05). `REQUIRES_NEW`는 Application 안의 `requiresNew(callback)` 메서드(`PlatformTransactionManager`로 템플릿을 만든다)로 두어 `@RequiredArgsConstructor`를 그대로 썼다. 인수 테스트 BT/api/LoginLockAcceptanceTest(US4-AC1~AC9, FR-015 관리자 계정, SC-003 동시 10요청, R6 바깥 트랜잭션 롤백에도 기록이 남음)
- [X] T037 [US4] contracts의 A501 응답에 `lockedUntil`을 담는다(T029와 같은 방식) — **이번 구현**: `LoginFailureService`가 `ServiceException.withDetails`로 `lockedUntil`(시간대 포함 ISO-8601, `ApiTimes`)을 담는다. contracts/auth-api.md 예시를 시간대 포함으로 고쳤다. 키트 로그인 API(`ApiAuthTokenController`)의 스웨거 오류 설명에 A501을 더하는 것은 키트 파일이라 하지 않았다
- [X] T038 [US4] [공용] F/app/(public)/sign-in/page.tsx: A501이면 폼 위에 "로그인을 5번 실패해 {시각}까지 로그인할 수 없어요. 비밀번호를 잊었다면 찾기를 이용해 주세요" (더하기만, US4-AC2·AC3) — **이번 구현**: 사용자 승인 뒤 반영. `A501`이고 `details.lockedUntil`이 있으면 기존 `formError` 자리에 `emailAuth.signInNotice.locked`(시각은 `formatDateTime`)를 보인다. 없으면 지금처럼 `errors.A501`. 새 문구 없음. 테스트 tests/unit/sign-in-locked.dom.test.tsx(US4-AC2·AC3)

---

## Phase 7: User Story 5 - 이메일은 회원과 소셜 계정을 통틀어 하나만 쓴다 (Priority: P2)

**Goal**: 이메일 가입과 소셜 가입이 점유 표로 서로 막는다. 같은 사람의 계정이면 새 회원 대신 그 계정에 로그인 수단을 더한다(2026-12-04 팀 회의 "로그인 연동": 소셜 회원 이메일로 이메일 가입 → 아이디·비밀번호 더하기(FR-025), 기본 회원 이메일로 소셜 로그인 → 010 US6 연동)

**Independent Test**: quickstart 5·6·20·21. 소셜 회원의 이메일로 회원가입 → 코드 → 아이디·비밀번호 추가 화면 → 그 계정으로 로그인(아이디·비밀번호와 소셜 둘 다)

- [X] T039 [US5] B/api/service/user/SocialAccountService.java (010, 본인): `checkSignUp`은 `tb_user_social_account.existsByEmail` 대신(또는 함께) `EmailClaimService.ownerOf`로 본다. `signUp`은 `saveSocialAccount` 전에 `EmailClaimService.claim(user.getId(), signup.email())`(중복 키면 지금의 `EMAIL_IN_USE` 길과 같은 안내). 010 FR-014 동작은 그대로(010 테스트가 기준). 010 US5(연결·해제)가 그사이 구현됐으면(T002) 연결 전 `claim`, 해제 뒤 `releaseIfUnused`를 더한다
  - **이번 구현** (2026-12-05): `checkSignUp`은 `EmailClaims.ownerOf`를 먼저 보고(점유가 없으면 예전처럼 `existsByEmail`도 본다), `signUp`은 첫머리에서 같은 확인을 한 뒤 **소셜 연결을 저장한 다음에** `EmailClaims.claim`을 부른다(실패면 A015). 연결 저장 전에 점유를 넣지 않은 이유: 같은 소셜 계정 동시 가입은 연결 유일 제약이 둘째를 A012로 막아야 하는데(010 Edge 테스트), 점유를 먼저 넣으면 A015로 바뀐다. 한 트랜잭션이라 SC-002 보장은 같다 (research R2 "이번 구현"). 연결·해제(010 US5)는 아직 구현 전이라 `claim`·`releaseIfUnused`는 그때 더한다
  - **2026-12-05 연동으로 더할 것**: 주인이 연동할 수 있는 기본 회원이면 `EMAIL_IN_USE`가 아니라 `LINK_REQUIRED` — 010 tasks T067이 같은 자리를 고친다. 둘을 한 번에 한다 (010 research R15)
- [X] T040 [US5] T017·T022에서 B506·B507을 가른다: 점유 주인의 `tb_user_email.email`이 그 이메일이면 B506, 아니면 B507 (US5-AC5)
  - **2026-12-05 연동으로 더할 것**: 코드 확인 때 주인이 더할 수 있는 소셜 회원이면 B506·B507이 아니라 `next = ADD_CREDENTIALS`(T064). B507은 더할 수 없는 소셜 회원(이미 비밀번호, 관리자 잠금, 탈퇴 유예)일 때만
  - **이번 구현** (2026-12-05): 가르기는 `EmailSignupService.emailTaken(owner)` 한 곳이다. 코드 확인(`requireSignupTarget`)과 계정 만들기(`signUp`의 점유 실패) 둘 다 쓴다. 화면 안내(T041)는 아직이다
  - **이번 구현** (2026-12-05, PR CI db-test 실패로 고침): 계정 만들기는 점유 저장 **전에** 주인을 찾아 B506·B507을 가르고, 점유 저장이 유일 제약에 걸리면(그 사이 함께 가입) 주인을 다시 찾지 않고 B506이다. 처음에는 저장 실패 뒤 같은 세션에서 주인을 조회해 Hibernate가 실패한 행을 다시 flush하며 500이 났다(`EmailSignupAcceptanceTest` 동시 가입, 상태 단언). 함께 가입한 상대가 소셜 가입이면 B507이어야 하나 이 좁은 경우는 B506으로 알린다
  - **이번 구현** (2026-12-05, 교착 대비): `EmailClaims.claim`은 점유 삽입의 잠금 실패(`PessimisticLockingFailureException`: 교착·잠금 대기 초과)도 유일 위반처럼 "상대가 점유함"(false)으로 본다. 이메일 가입·소셜 가입이 같은 이메일을 함께 점유할 때 500 대신 B506·A015(409)가 된다. CI 실패의 원인은 아니었지만(단언 표현 오류) 남겨 둔다
- [X] T041 [P] [US5] F/app/(public)/sign-up/page.tsx: B506·B507이면 안내와 "아이디·비밀번호 찾기"·로그인 길 (US5-AC5)
  - **이번 구현** (2026-12-05 마무리): 1단계(코드 확인의 B506·B507)는 이미 `errorExtra`로 안내·찾기·로그인 링크가 있었다. 계정 정보 화면(`/sign-up/account`)의 B506·B507에도 같은 링크(B506만 찾기)를 더했다. 문구는 기존 키라 ko.json은 바꾸지 않았다
- [X] T064 [US5] 메일 종류·코드 확인 (research R2 "메일 종류와 연동"): B/api/service/user/EmailSignupService.java에 `credentialTarget(normalizedEmail)`(점유 주인이 더할 수 있는 소셜 회원이면 회원 id·닉네임·태그·제공자 목록, 아니면 빈 값)과 B506·B507 가르기(T040). B/api/application/v1/auth/EmailSignupApplication.java `requestCode`는 대상이 있으면 `CODE`, 대상 없이 주인만 있으면 `ALREADY_REGISTERED`. `verifyCode`는 그 시점의 주인으로 `ACCOUNT`·`ADD_CREDENTIALS`·B506·B507을 정하고, B/common/security/email/EmailFlowCookies.java `SignupTicket`에 `@Nullable Long userId`를 더한다. 응답 DTO(`EmailCodeVerifiedResponse`)에 `next`, `nickname`, `nicknameTag`, `providers` (FR-005, FR-025, US5-AC2·AC5·AC6·AC7, contracts "코드 확인")
  - **이번 구현** (2026-12-05): 이름을 쓰임에 맞췄다 — 메일 종류는 `sendsCode(email)`, 코드 확인은 `requireSignupTarget(email)`(대상 또는 빈 값, 더할 수 없으면 B506·B507), 대상은 `CredentialTarget` record. 응답 DTO는 기존 `SignUpEmailVerifiedResponse`에 칸을 더했다(`EmailCodeVerifiedResponse`라는 클래스는 없다). `verifyCode`는 `CodeVerified(ticket, target)`을 돌려준다
- [X] T065 [P] [US5] B/common/mail/AuthMailTemplates.java: 안내 메일 문구를 spec US5-AC6에 맞춘다("소셜 계정으로 로그인해 왔다면 그 계정으로 로그인하라"). 코드 메일은 그대로 (US2-AC7)
- [X] T066 [US5] 아이디·비밀번호 더하기 (research R9 "아이디·비밀번호 더하기"): [공용] B/api/entity/user/User.java(키트)에 `changeLoginId(loginId)` 더하기만 — **구현 전에 diff를 보고한다**. B/api/service/user/EmailSignupService.java `addCredentials(userId, email, verifiedAt, rawLoginId, password)`(규칙 → B508 → 대상 행 `FOR UPDATE` 다시 확인 → 점유 주인 확인 → 아이디·비밀번호 → `UserEmail`, 아니면 A502), B/api/application/v1/auth/EmailSignupApplication.java `addCredentials(ticket, command)`(한 트랜잭션, 커밋 뒤 토큰·성공 이력), `signUp`은 대상이 있는 쿠키면 A502. B/api/controller/v1/auth/ApiEmailSignupController.java `POST /sign-up/credentials`(200, 쿠키 지움), 요청 DTO `EmailCredentialsRequest(loginId, password)`. 이메일 원문·비밀번호를 로그·응답에 남기지 않는다 (FR-025, US5-AC8·AC10)
  - **이번 구현** (2026-12-05): 키트 `User.changeLoginId`는 승인받은 diff대로 더하기만 했다. 동시에 같은 아이디를 쓰면 아이디 유일 제약(`uk_user_login_id_active_key`)이 `UserEmail` 저장 때의 flush에서 걸려(삽입이 갱신보다 먼저 나간다) 그 자리에서 B508로 바꾼다. 회원 이메일 유일 제약이면 A502. 둘 다 원인(cause)을 붙이지 않는다(T044와 같은 이유)
- [X] T067 [US5] 프론트: F/api(`emailSignup.verifyCode` 응답 타입에 `next` 등, `emailSignup.addCredentials`), F/lib/sign-up-email.ts에 더하기 정보(닉네임·태그·제공자), F/app/(public)/sign-up/page.tsx가 `next`로 갈 곳을 고름, F/app/(public)/sign-up/add-credentials/page.tsx(새): contracts/screens.md 표대로(아이디·비밀번호·확인, 닉네임·약관 없음, B508·V001 칸 오류, A502 처음부터). 로그인한 사람이면 첫 화면으로. 360px에서 넘치지 않게 (US5-AC7~AC10)
  - **이번 구현** (2026-12-05, 사용자 확인 "연동이 되는지 안 보인다"): 맨 위 안내 상자, 단추 "이 계정에 연동하기"(기존 `emailAuth.addCredentials.submit` 값을 바꿈, 사용자 승인), "내 계정이 아니에요"(`DELETE /sign-up/ticket`로 쿠키만 지움), 성공 토스트. spec US5-AC7·AC8과 contracts를 함께 고쳤고, 기존 단위 테스트의 단추 이름 1곳을 승인받아 바꿨다(원칙 V, 근거는 spec 변경)
- [X] T068 [US5] [공용] frontend/messages/ko.json `emailAuth.addCredentials.*`(제목, 설명, 단추, 처음부터 다시) 더하기만. 구현 전에 바꿀 내용을 보고하고 승인받는다

---

## Phase 8: User Story 6 - 탈퇴와 파기에서 회원 이메일을 다룬다 (Priority: P2)

**Goal**: 유예 중에는 아이디·이메일이 붙잡히고, 파기하면 이메일·점유·코드가 지워진다

**Independent Test**: quickstart 16·17·18

- [X] T042 [US6] B/api/repository/jpa/user/MemberPurgeRepository.java (018, 본인): `deleteUserEmail(userId)`(`delete from tb_user_email where user_id = :userId`), `deleteEmailClaims(userId)`, `deleteEmailVerifications(userId)`(`user_id`로) 세 native 쿼리. B/api/repository/writer/user/MemberPurgeWriter.java·B/api/service/user/MemberPurgeService.java가 지금 지우기 순서 안에서 부른다. 회원 이메일의 해시로 남은 가입 코드 행도 지운다(`email_hash`, 이메일 행을 지우기 전에 해시를 구함) (FR-022, US6-AC4)
  - **이번 구현** (2026-12-05, PR CI db-test 실패로 앞당김): 010 소셜 가입이 점유 행을 만들게 되면서(T039) 파기된 소셜 회원의 이메일이 점유로 남아 같은 이메일로 다시 가입할 수 없었다(018 `MemberPurgeAcceptanceTest` US3-AC12·AC13·AC16). `MemberPurgeRepository`에 회원 이메일·소셜 연결 이메일 읽기와 `deleteUserEmail`·`deleteEmailClaims`·`deleteEmailVerificationsOf`(회원 ID)·`deleteEmailVerificationsByHash`를 더하고, `MemberPurgeService.eraseIfDue`가 소셜 연결을 지우기 전에 이메일을 읽어 `EmailHasher`로 해시를 구한 뒤 `MemberPurgeWriter.deleteEmailRows`를 부른다. 가입 코드 행은 회원 이메일뿐 아니라 소셜 연결 이메일의 해시로도 지운다(FR-025로 소셜 이메일에도 가입 코드가 간다). 파기 이력은 지금처럼 회원 한 줄(`MEMBER`)이다. 이 행들은 그 회원 파기의 일부다. 테스트(T054)는 아직
- [X] T043 [P] [US6] B/api/service/auth/EmailVerificationCleaner.java, B/api/service/auth/LoginFailureCleaner.java: `RefreshTokenCleaner`와 같은 방식(매일 새벽 `@Scheduled`, 여러 서버에서 같은 결과). 인증 코드는 `consumed_at` 또는 `expires_at`이 1일 지난 행, 실패 기록은 `last_failed_at`이 1일 지난 행을 지운다. 지운 건수를 `PurgeLogRecorder`로 `EMAIL_VERIFICATION`·`LOGIN_FAILURE`에 남긴다 (FR-021, research R11)
  - **이번 구현** (2026-12-05 마무리): Service에 트랜잭션을 둘 수 없어(ArchitectureTest) `AuthRecordCleanupApplication`(새, `@Transactional`, 파기 이력 이벤트)을 두고, 정리기는 기존 정리기 자리(`B/api/scheduler/EmailVerificationCleaner`·`LoginFailureCleaner`)에 뒀다. 매일 04:50·04:55(Asia/Seoul, 설정 `app.email-verification.cleanup-cron`·`app.login-failure.cleanup-cron`, yaml은 바꾸지 않음). 인증 코드는 `expires_at` 또는 `consumed_at`이 1일 지난 행(맞힌 뒤 쓸 수 있는 30분도 그 전에 끝난다)
- [X] T044 [US6] 로그 확인: 새로 쓴 로그 줄(메일 발송 실패, 정리기 건수, 설정 경고)에 이메일·코드·비밀번호가 들어가지 않는지 코드로 본다 (FR-020, US6-AC6). [공용] backend/src/main/resources/application.yaml `logging.level`에 `org.hibernate.orm.jdbc.error: ERROR`를 더한다(더하기만, 팀 공지): Hibernate 7.4가 유니크 위반 때 드라이버 문구(`Duplicate entry '<값>'`)를 이 로거에 WARN으로 남겨, 코드가 예외를 잡아도 이메일 원문(`uk_user_email_email`)·점유 해시(`uk_email_claim_email_hash`)가 로그에 남기 때문이다(`docs/privacy.md` "파기 방법" 로그 파일). 유니크 위반 때 로그에 이메일·해시가 없는지 확인한다
  - **이번 구현** (2026-12-05 마무리): 정리기 두 줄은 건수만 남긴다(이메일·아이디·해시 없음). 팀 공지(logging.level 두 줄)는 사람이 할 일로 남는다
  - **이번 구현**: application.yaml `logging.level.org.hibernate.orm.jdbc.error: ERROR` 더함(사용자 승인, 더하기만). 동시 가입 로그 테스트는 `EmailSignupAcceptanceTest.concurrentSignUpLeavesNoEmailInLog`(dbTest, 로컬 미실행). 코드로 본 로그 줄: `AuthMailListener`(메일 종류·예외 클래스 이름만), `AuthMailConfig`(설정 경고, 값 없음) 문제없음
  - **이번 구현 (CI 실패 수정)**: dev PR #170 db-test에서 `concurrentSignUpLeavesNoEmailInLog`가 실패했다(출력에 점유 해시·이메일). 원인은 Hibernate가 아니라 MariaDB 드라이버(mariadb-java-client 3.5.10)다. `org.mariadb.jdbc.message.server.ErrorPacket`이 서버 오류마다 slf4j WARN으로 `Error: 1062-23000: Duplicate entry '<값>' for key '…'`를 남겨, 코드가 예외를 잡아 B506으로 바꿔도 `uk_email_claim_email_hash`(해시)·`uk_user_email_email`(원문)이 로그에 남았다. [공용] application.yaml `logging.level`에 `org.mariadb.jdbc.message.server.ErrorPacket: ERROR`를 더했다(사용자 승인, 더하기만, 팀 공지 대상). 예외는 그대로 올라온다. 같은 경로인 010 소셜 가입 점유 충돌도 함께 막힌다. 재설정·잠금 인수 테스트는 이메일·해시 유일 제약 INSERT가 없고(`tb_login_failure`는 `on duplicate key update`) 로그 단언도 없어 해당 없음. 테스트 단언은 바꾸지 않음
  - **남은 것**: 019 정리기(인증 코드·점유 정리, US6) 로그 줄은 아직 코드가 없어 그 작업 때 본다. 팀 공지(logging.level 한 줄 더함). 동시 가입 테스트의 CI 결과 확인

---

## Phase 9: 문서

- [X] T045 [P] specs/010-social-login/spec.md (본인): 배경 "첫 회원 가입 경로"를 "가입 경로는 소셜(010)과 아이디·비밀번호(019)"로, FR-014·가정 240줄에 "019 회원 이메일도 이메일 점유 표로 함께 막는다", FR-001에 "회원도 아이디·비밀번호 폼을 쓴다" (spec 019 영향 목록)
- [X] T046 [P] specs/018-member-withdrawal/spec.md·data-model.md (본인): 파기 대상에 회원 이메일·이메일 점유·인증 코드를 더한다
- [X] T047 [P] specs/README.md 019 상태(구현 중 → 구현됨), `docs/privacy.md` 019 네 줄의 상태 칸(구현됨, 정리기 이름)
  - **이번 구현** (2026-12-05): `specs/README.md` 019 상태를 "구현됨"으로, `docs/privacy.md` 019 네 줄의 상태 칸을 "구현됨"과 정리기 이름(`MemberPurgeCleaner`·`EmailVerificationCleaner`·`LoginFailureCleaner`)으로 고쳤다(팀 문서, 사용자 승인). 이메일 점유의 연결 해제는 010 US5 미구현으로 적었다
- [ ] T048 PR 설명에 담당 알림 목록(spec 영향 목록: 002·005·012·013·001·008 haily·hyeonchang), T001 세 쿼리 결과, 백필 수(quickstart 20), 관리자 잠금 악용 한계와 후속(plan "한계와 후속")을 적는다

---

## Phase 10: 테스트 (PR 직전)

**Purpose**: 원칙 II. 모든 AC에 테스트 하나, 이름에 AC 번호. 기능 코드가 다 된 뒤에 쓴다

- [X] T049 [P] BT/support/MailOutbox.java: 테스트에서 `FakeAuthMailSender` 우편함을 읽고 비우는 도우미. `AcceptanceTest` 사이에 비운다. 시각은 기존 `Clock` 바꾸기 도우미(018 테스트)를 쓴다
  - **이번 구현** (2026-12-05 마무리): 따로 만들지 않았다. `FakeAuthMailSender`(test 프로필 빈)가 우편함이고 각 인수 테스트가 `@BeforeEach`에서 비운다. 시각은 `Clock` 대신 DB 시각 열을 앞당긴다(기존 019 테스트와 같다)
- [X] T050 [P] BT/api/EmailSignupAcceptanceTest.java (`@Tag("db")`): US1-AC2~AC11, US2-AC1~AC7, US5-AC1·AC2·AC5·AC6 하나씩. `US2-AC3`는 가입·재설정 합산을 본다. 동시 가입(같은 이메일 두 요청, 이메일 가입 + 구글 가입)이 회원 하나만 만드는지 (SC-002). 같은 이메일 동시 가입 테스트는 `OutputCaptureExtension`으로 잡은 출력에 그 이메일 원문과 점유 해시(`EmailNormalizer.sha256Hex`)가 없는지도 단언한다 (T044, `docs/privacy.md` "파기 방법" 로그 파일)
  - **이번 구현** (2026-12-05 마무리): US1·US2·US5-AC2·AC6~AC10은 이미 있었다. US5-AC1, US5-AC5(B506·B507), SC-002 이메일 가입 + 구글 가입 동시, test 프로필 우편함 닫힘(T055)을 더했다
  - **2026-12-05 연동으로 다시 고칠 것**: US5-AC2·AC6의 뜻이 바뀌었다(더할 수 있는 소셜 회원 이메일은 코드 메일). US5 테스트는 T069에 둔다
  - **이번 구현** (2026-12-05, PR CI db-test 실패): SC-002 동시 가입 테스트의 `containsOnly(201, 200, 409)`는 "셋이 모두 있어야 함"이라 결과 `[409, 200]`(기대대로)에서 실패했다. 이번 PR에서 새로 쓴 테스트의 표현 오류로, 뜻("201·200·409 중에서만, 409는 하나")대로 `isSubsetOf` + 409 개수 검사로 고쳤다(사용자 승인). 같은 테스트의 US5-AC1 실패는 요청 DTO가 앞뒤 공백 이메일을 정규화 전에 V001로 막은 것이라 DTO에서 공백을 지우게 고쳤다(코드 쪽)
- [X] T051 [P] BT/api/PasswordResetAcceptanceTest.java (`@Tag("db")`): US3-AC1~AC8. 없는 이메일·소셜 이메일·관리자 잠금·탈퇴 유예 이메일의 응답이 있는 계정과 같은지(본문·상태), 메일이 가지 않는지
  - **이번 구현** (2026-12-05 마무리): US3-AC1~AC8은 이미 있었다(이번에 더한 것 없음)
- [X] T052 [P] BT/api/LoginLockAcceptanceTest.java (`@Tag("db")`): US4-AC1~AC9. 관리자 계정 5번 → 잠금(FR-015), 동시 10요청에서 비밀번호 확인이 5번을 넘지 않음(SC-003), 접속 이력 실패 코드 A006·A501, 임시 잠금 중 관리자 잠금 계정은 A501(D2), 018 탈퇴 회원 순서(비밀번호 맞힘 → A401)
  - **이번 구현** (2026-12-05 마무리): D2(관리자 잠금 계정도 임시 잠금 중엔 A501, 풀린 뒤 A007, 실패 기록 지움)와 R7 018 순서(탈퇴 유예 회원도 틀리면 A006으로 세고 맞히면 A401)를 더했다
- [X] T053 [P] BT/api/SocialEmailClaimAcceptanceTest.java (`@Tag("db")`): US5-AC3·AC4(010 가입 길이 점유 표로 막힘, 본인이면 됨), 백필 해시 일치: 같은 문자열들(ASCII, 한글·악센트 포함)을 `SELECT SHA2(?, 256)`과 `EmailNormalizer.sha256Hex`로 만들어 같은지 (research R2)
  - **이번 구현** (2026-12-05 마무리): US5-AC3(019 가입 흐름으로 만든 회원 이메일 → 구글 첫 로그인이 `/sign-in/link`)과 R2 백필 해시(ASCII·한글·악센트) 둘. US5-AC4(계정 설정 연결)는 010 US5(연결·해제)가 아직 없어 그때 더한다
  - **2026-12-05 연동으로 다시 고칠 것**: US5-AC3은 "막힘"이 아니라 "연동 화면으로 감(`/sign-in/link`), 비밀번호를 맞히면 연결"이다. 연동 흐름 자체(US6-AC1~AC9)는 010 T074가 보므로, 여기서는 019 회원 이메일이 점유 표로 010 연동 판단에 쓰이는지 하나만 둔다
- [X] T069 [P] [US5] BT/api/EmailSignupAcceptanceTest.java에 US5-AC2(더할 수 있는 소셜 회원 이메일 → 같은 202, 코드 메일), US5-AC6(회원 이메일·관리자 잠금 소셜 회원·이미 비밀번호가 있는 회원 이메일 → 안내 메일), US5-AC7(코드 확인 `next = ADD_CREDENTIALS`, 닉네임·제공자), US5-AC8(더하기 → 회원 수 그대로, 아이디·비밀번호·회원 이메일 저장, 로그인 응답), US5-AC9(더한 뒤 아이디·비밀번호 로그인과 소셜 로그인이 같은 회원), US5-AC10(B508, 규칙 V001, 30분 지남·그사이 비밀번호 생김·잠김 → A502)을 하나씩. 같은 대상에 두 쿠키로 함께 더하면 하나만 됨(Edge Case "동시 요청"). 기존 단언은 바꾸지 않는다(원칙 V). 더하기 로그에 이메일·비밀번호가 없는지 `OutputCaptureExtension`으로 본다
  - **이번 구현** (2026-12-05): AC마다 하나에 Edge 둘을 더했다 — 더하기 쿠키(대상 회원 있음)로 새 가입을 보내면 A502(T066 `signUp`), 두 쿠키 동시 더하기(하나 200, 하나 A502, 로그 확인). 소셜 회원은 가짜 제공자(`FakeOAuthProviderClient`)로 010 가입 길을 거쳐 만든다. "이미 비밀번호가 있는 회원"·잠금·탈퇴는 열 값을 바꿔 만든다. dbTest는 PR CI가 돌린다
- [X] T070 [P] [US5] 프론트 단위 테스트: tests/unit/sign-up-add-credentials-page.dom.test.tsx(US5-AC7 화면 칸·닉네임 표시, US5-AC8 성공 뒤 이동, US5-AC10 B508 칸 오류·A502 처음부터), tests/unit/sign-up-page.dom.test.tsx에 `next = ADD_CREDENTIALS`면 `/sign-up/add-credentials`로 가는 것(US5-AC7)을 더한다(기존 테스트는 그대로)
  - **이번 구현** (2026-12-05): Edge 하나(저장한 계정 정보가 없으면 1단계로)를 더했다. 검사 중 기존 `US2-AC2` 테스트가 부하에서 한 번 실패해(42초 대신 43초) 원인을 고쳤다: F/components/auth/email-code-step.tsx가 B504 때 `Date.now()`를 두 번 불러 그사이 1ms가 지나면 남은 초가 1 크게 보였다. 한 시각을 쓰게 했다(단언은 그대로)
- [X] T054 [P] BT/api/MemberPurgeAcceptanceTest.java (018, 본인)에 US6-AC1~AC6을 더한다: 유예 중 아이디·이메일 막힘, 파기 뒤 `tb_user_email`·`tb_email_claim`·`tb_email_verification`에 그 회원 행 0, 다시 가입됨, 로그에 이메일·코드 없음(로그 잡기). 정리기 두 개의 1일 기준과 파기 이력 기록
  - **이번 구현** (2026-12-05 마무리): 019 US6-AC1~AC6과 정리기(R11) 하나를 `019 US6-AC…` 이름으로 더했다. 이메일 회원은 019 가입 흐름 그대로 만들고, 탈퇴는 API로 한다. AC6은 가입·재설정·탈퇴·파기 동안 로그에 이메일·해시·비밀번호·코드가 없는지 본다
- [X] T055 [P] BT/common/mail/LocalMailOutboxProfileTest.java: `ApplicationContextRunner`로 `dev`·`prod`(`MAIL_SENDER` 기본 off) 문맥에 `LocalMailOutboxController` 빈이 없고, `local`(fake)에는 있음. 또 test 프로필 인수 테스트에서 `GET /api/local/mail-outbox`가 열리지 않음(꼭 지킬 것). 설정 없이 local·test 문맥이 뜨는지(`MAIL_SENDER` 기본 fake)
  - **이번 구현** (2026-12-05 마무리): `ApplicationContextRunner`가 실제 `application.yaml`·`application-{프로필}.yaml`만 읽는다(프로필 yaml의 `.env.*` import는 처리하지 않아 비밀 값 파일을 읽지 않음, 원칙 VI). test 프로필 인수 테스트의 우편함 닫힘은 EmailSignupAcceptanceTest에 뒀다
- [X] T056 frontend/에서 `npm run gen:api`(사용자가 띄운 local 백엔드)로 F/types/schema.d.ts를 다시 만들고 T021의 손으로 쓴 타입을 바꾼다
  - **이번 구현** (2026-12-05 마무리): 백엔드를 8081 포트로 따로 띄워 `npm run gen:api -- http://localhost:8081/v3/api-docs`로 만들고 껐다(8080은 사용자 시연용이라 건드리지 않음). schema.d.ts가 다른 기능(파티 등)까지 함께 최신이 되어 diff가 크다. F/types/email-auth.ts 전부와 F/types/oauth.ts의 연동 타입을 `Schema<…>`로 바꿨다. 생성 타입의 제공자는 백엔드에 있는 `"GOOGLE"`뿐이다
- [X] T057 [P] 프론트 단위 테스트(vitest): `email-code-step`(남은 시간, 다시 받기 60초, B501 남은 횟수, B502 단추 켜짐, 스팸함 안내), `/sign-up/account` 칸 오류·A502 이동, `/sign-in/find` 두 단계, 로그인 화면 링크 두 개·A501 안내·`reset=done`. 이름에 AC 번호(US1-AC1·AC12, US2-AC1·AC2, US3-AC3·AC7, US4-AC2·AC3)
  - **이번 구현** (2026-12-05 마무리): 대부분 있었다. US2-AC5(B501 남은 횟수), US5-AC5(1단계 B506 링크, 계정 정보 화면 B507 링크)를 더했다
- [X] T058 [P] e2e(Playwright) 핵심 흐름 하나: 로그인 화면 → 회원가입 → (테스트 백엔드 우편함의 코드) → 계정 정보 → 로그인된 첫 화면 → 로그아웃 → 아이디·비밀번호 로그인 (원칙 II "핵심 흐름")
  - **이번 구현** (2026-12-05 마무리): e2e/sign-up.spec.ts: 백엔드 없이 API를 가로채 흐름 하나(@wide, 로그아웃 단추가 넓은 폭의 사이드바에 있어서)와 가입 두 화면의 가로 넘침·접근성(세 폭)
- [X] T059 `.\gradlew.bat spotlessApply`, `.\gradlew.bat build`, frontend `npm run format`, `npm run check`
- [ ] T060 **백엔드 전체**: `.\gradlew.bat dbTest` 전체를 로컬에서 돌린다 (사용자 지시. 키트 `authenticate`를 바꿔 기존 로그인·010·018 테스트가 영향을 받는다). 실패하면 테스트를 고치지 않고 원인부터 본다 (원칙 V)
  - **이번 구현** (2026-12-05): 이번 지시("dbTest는 로컬에서 돌리지 않는다")대로 돌리지 않았다. PR CI db-test가 본다
- [X] T061 **e2e 전체**: push 전에 `npm run test:e2e` 전체를 로컬에서 돌린다 ([공용] 로그인 화면·`ko.json`을 바꿨기 때문, 메모리 "e2e before push")
  - **결과** (2026-12-05, 3100 포트): 380 통과, 2 건너뜀(기존 폭 조건), 1 실패 — 017 `support.spec.ts:91`(w360). 019가 건드리지 않은 화면이고 그 테스트만 5번씩 세 폭에서 다시 돌리면 15번 모두 통과해 병렬 부하에서 흔들리는 테스트로 본다

---

## Phase 11: Polish

- [ ] T062 quickstart.md "수동 확인" 22개를 사람이 직접 한다. 실제 Gmail 발송은 `.env.local`에 `MAIL_SENDER=smtp`와 계정을 넣어 한 번 본다(값은 커밋하지 않는다)
  - **남은 것**: 사람이 직접 한다. quickstart 표를 2026-12-04 연동에 맞춰 고쳤다(6·6a~6c·20·21a)
- [X] T063 PR 직전 dev를 병합하고 마이그레이션 번호를 마지막 + 1로 맞춘다(`bash scripts/check-migration-numbers.sh`). 바뀌었으면 T001 세 쿼리를 다시 돌린다
  - **다시 확인** (2026-12-05): dev `5c6afdc`(#175)까지 포함, `check-migration-numbers.sh` 통과. 019 마이그레이션은 V16 그대로
  - **이번 구현** (2026-12-04, dev `01bd191` 병합): 번호 맞추기 끝남. dev에 `V15__party.sql`(008)이 들어와 `V15__basic_signup.sql` → `V16__basic_signup.sql`(git mv), 머리 주석 "008 V15(파티) 다음이다", `EmailNormalizer` 주석의 V15 → V16. T001 세 쿼리 다시(로컬 DB, 조회만): 소셜 연결 1행(관리자가 지운 회원), 겹침 0·정규화 안 된 값 0·ASCII 밖 값 0, 넣는 길은 여전히 `SocialAccountService.signUp` 하나. PR 직전에 dev가 또 바뀌었으면 이 작업을 다시 한다

---

## Phase 12: 더하기 화면 닉네임 고르기 (2026-12-12 사용자 결정, US5-AC11·AC12)

**Purpose**: `/sign-up/add-credentials`에서 닉네임을 "지금 닉네임 그대로"(기본)와 "새로 정하기" 중에 고른다. 새로 정하면 009 닉네임 바꾸기 규칙(규칙·태그·변경 간격 B202, 이번 변경도 한 번으로 셈)을 그대로 쓴다. 브랜치 `feat/019-link-nickname`

- [X] T071 [US5] 스펙 제자리 수정: spec.md US5-AC11·AC12(기존 AC7~AC10이 있어 다음 번호), FR-025 흐름 ①·처리 줄, US5-AC7 머리 메모, contracts/auth-api.md "코드 확인"·"더하기", contracts/screens.md `/sign-up/add-credentials` 줄
- [X] T072 [US5] 백엔드: B/api/controller/v1/auth/request/EmailCredentialsRequest.java에 선택 `nickname`(`@Size(max = 50)`, 비었거나 공백뿐이면 null = 그대로), B/api/application/v1/auth/command/EmailCredentialsCommand.java에 `nickname`. B/api/application/v1/auth/EmailSignupApplication.java `addCredentials`가 한 `TransactionTemplate` 안에서 `EmailSignupService.addCredentials` → (닉네임이 있으면) 009 `ProfileService.changeNickname`을 조합하고, 태그 충돌·프로필 행 동시 생성은 `signUp`·009와 같이 새 트랜잭션으로 다시 한다. `verifyCode`는 같은 트랜잭션에서 `ProfileService.getMyProfile(userId).nicknameChangeableAt()`를 읽어 응답 `SignUpEmailVerifiedResponse.nicknameChangeableAt`에 싣는다. Application에 `@Transactional`·예외를 두지 않고, 009 `ProfileService`·`NicknamePolicy`는 고치지 않는다 (US5-AC11·AC12)
- [X] T073 [US5] 프론트: F/lib/schemas/email-sign-up.ts `emailCredentialsSchema`에 `nicknameMode`(KEEP·NEW)·`nickname`(NEW일 때만 009·010과 같은 규칙), F/lib/sign-up-email.ts `CredentialTarget.nicknameChangeableAt`, F/app/(public)/sign-up/page.tsx가 그 값을 저장, F/app/(public)/sign-up/add-credentials/page.tsx 라디오(기본 "그대로")·"새 닉네임" 칸·변경 간격 안내(그때는 "새로 정하기" 꺼짐)·B201·B202·닉네임 V001 칸 오류. F/types/schema.d.ts는 손으로 맞춘다(gen:api 안 돌림) (US5-AC11·AC12)
- [X] T074 [US5] [공용] frontend/messages/ko.json `emailAuth.addCredentials.*`에 `descriptionNickname`, `nicknameChoice`, `nicknameMode.KEEP·NEW`, `newNickname`, `nicknameChangeableAt`, `nicknameTooSoon` 더하기만. 기존 `description` 값은 두고 화면이 새 키를 쓴다. diff는 `.review/019-link-nickname.patch`
- [X] T075 [P] [US5] BT/api/EmailSignupAcceptanceTest.java: US5-AC11(공백 닉네임 → 그대로, 태그·변경 기록 그대로), US5-AC12(변경 간격이면 코드 확인 응답에 시각·B202, 예약어 V001 칸 `nickname`, 실패 뒤 아이디·회원 이메일 저장 안 됨, 성공하면 이름·태그·변경 시각, 마이페이지 바로 다시 바꾸기 B202), Edge 롤백(닉네임은 맞고 아이디가 쓰임 B508 → 닉네임·아이디·회원 이메일 그대로). 기존 단언은 바꾸지 않는다. dbTest는 PR CI
- [X] T076 [P] [US5] tests/unit/sign-up-add-credentials-page.dom.test.tsx: US5-AC11(기본 "그대로", 입력칸 없음, 닉네임을 보내지 않음), US5-AC12(변경 간격이면 "새로 정하기" 꺼짐과 안내, 빈 닉네임 오류, B202 칸 오류, 앞뒤 공백을 지워 보냄). 기존 테스트는 그대로

---

## Phase 13: 관리자 로그인 실패 잠금 풀기 (2026-12-27, 2026-12-20 팀 회의, US7·FR-026)

**Purpose**: 사용자 관리 드로어에서 로그인 실패 잠금을 보고 바로 푼다. 023 작업 이력에 새 종류로 남긴다. 브랜치 `feat/019-login-unlock`. haily 공동 파일은 더하기만 한다 (plan "다른 담당 코드")

- [X] T077 [US7] 스펙 제자리 수정: spec.md(Clarifications 2026-12-27, US4-AC9, US7, FR-015·FR-016·FR-017·FR-026, Edge Cases, 영향 목록), contracts/auth-api.md(관리자 API, B509), contracts/screens.md(드로어), data-model.md, plan.md(D6, 다른 담당 코드), 023 spec FR-001·FR-004·SC-001·data-model·contracts, specs/README.md 019 줄
- [X] T078 [US7] 백엔드 auth: `LoginFailureRepository.findByLoginKey`, 새 `repository/reader/auth/LoginFailureReader`, `LoginFailureService.lockedUntil(loginId, now)`(잠김이면 시각, 아니면 null)·`release(loginId, now)`(행을 잠가 읽고 잠기지 않았으면 B509, 잠겼으면 지움). `ErrorCode.LOGIN_FAILURE_NOT_LOCKED`(B509, 409) 한 줄
- [X] T079 [US7] 백엔드 023: `AdminActionType.LOGIN_FAILURE_UNLOCK`, `AdminActionRecord.loginFailureUnlock`, `V24__login_failure_unlock_action.sql`(action_type COMMENT만)
- [X] T080 [US7] 백엔드 user(더하기만): `UserAdminApplication.loginFailureOf`(readOnly, 없으면 R001)·`releaseLoginFailure`(`lockRows` → `requireManageable` → `requireNotSuperAdmin` → `release` → 작업 이력), `ApiAdminUserController` `GET`·`DELETE /{id}/login-failure`, 응답 `LoginFailureResponse(lockedUntil)`
- [X] T081 [US7] 프론트: `npm run gen:api`, `api/v1/user-admin` 메서드 2개, 새 `admin/users/user-login-failure.tsx`(상태 줄·단추·확인 창·B509), `user-drawer.tsx`에 한 줄, `ko.json` `userAdmin.loginFailure.*`·`adminActionHistory.actionTypes.LOGIN_FAILURE_UNLOCK`·`errors.B509`, 작업 이력 화면 `ACTION_TYPES`에 한 값
- [X] T082 [P] [US7] BT/api/LoginFailureUnlockAcceptanceTest.java(`@Tag("db")`): US7-AC1~AC9 하나씩(AC1·AC4·AC5는 GET, AC6은 두 번 풀기). dbTest는 PR CI
- [X] T083 [P] [US7] BT/service/auth/LoginFailureServiceTest.java에 `lockedUntil`·`release` 단위 테스트를 더한다(기존 단언은 그대로)
- [X] T084 [P] [US7] 프론트 단위 테스트 tests/unit/user-login-failure.dom.test.tsx: US7-AC1(줄·시각), AC2(확인 창 문구·호출), AC4(줄 없음), AC6(B509 안내·다시 읽기), AC7(단추 없음), AC8(단추 꺼짐)
- [X] T085 `.\gradlew.bat build`(ArchitectureTest 포함), frontend `npm run check`

## Dependencies & Execution Order

- Phase 1 → Phase 2 → (Phase 3 US1 → Phase 4 US2) ∥ Phase 5 US3 ∥ Phase 6 US4 → Phase 7 US5 → Phase 8 US6 → Phase 9 → Phase 10 → Phase 11
- T001이 0이 아니면 멈춘다(백필 SQL이 앱 해시와 같다는 전제가 깨짐)
- T004(마이그레이션)가 모든 엔터티(T010)보다 먼저, T008(정규화) → T016·T017 → T022·T032
- T035 → T036(authenticate) → T032의 `clear` 연결
- T039(010)는 T016 뒤. T042(018)는 T010 뒤
- 2026-12-05 연동: T039·T040 → T064 → T065·T066 → T067·T068 → T069·T070. 010 US6(010 tasks T067~T076)은 T039와 같은 자리를 고치므로 함께 한다
- US2는 US1의 화면(T025)에 기댄다. US3·US4는 US1과 따로 만들 수 있다(Phase 2만 있으면 된다)

## Parallel Example

```text
Phase 2: T005, T006, T007, T008, T009, T010, T011, T018, T020, T021 함께
Phase 10: T049~T055, T057, T058 함께 (T056은 백엔드를 띄운 뒤)
```

## Implementation Strategy

- MVP: Phase 1~3 (US1 가입). 이것만으로 이메일 가입·로그인이 된다
- 다음: US4(실패 잠금)를 공개 가입과 같은 PR에 넣는다(spec US4 "공개 가입과 함께"). US2·US3·US5·US6도 같은 구현 PR이다
- 테스트는 맨 끝(Phase 10)에 모아 쓰고, 마지막에 백엔드 전체(dbTest)와 e2e 전체를 돌린다
