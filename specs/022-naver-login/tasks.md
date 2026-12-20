---

description: "네이버 로그인 (naver-login) 작업 목록"
---

# Tasks: 네이버 로그인 (naver-login)

**Input**: `specs/022-naver-login/`의 설계 문서

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/auth-naver.md, contracts/screens.md, quickstart.md

**Tests**: 원칙 II에 따라 AC마다 테스트 하나(아래 "AC와 테스트"). CLAUDE.md에 따라 기능 코드를 먼저 끝내고 테스트 작업은 맨 끝(Phase 11)에 둔다. 로컬은 `.\gradlew.bat build`와 `npm run check`만, 인수 테스트(dbTest)는 PR CI가 돌린다.

## Format: `[ID] [P?] [Story?] Description`

- **[P]**: 병렬 가능 (다른 파일, 의존 없음)
- **[Story]**: US1 네이버로 가입, US2 다시 로그인, US3 코드 연동, US4 실패 안내, US5 계정 관리 탭 연결, US6 019 아이디·비밀번호 더하기, US7 관리자 표시
- **[공용]**: 공용·키트·다른 담당 파일. 더하기만 하고(plan "공용·다른 담당 파일"의 기존 줄 변경 5곳은 예외), Phase 9에서 `.review/022-naver-login.patch`로 모아 보인다
- 백엔드 `backend/src/main/java/com/moa/`는 `B/`, 테스트 `backend/src/test/java/com/moa/`는 `BT/`, 프론트 `frontend/src/`는 `F/`로 줄여 쓴다
- 계층 규칙(ArchitectureTest): 트랜잭션은 Application(`TransactionTemplate`)에만, Service는 자기 도메인 Reader/Writer만, 예외(`ServiceException`)는 Service에서만 던진다

---

## Phase 1: Setup (확인)

- [x] T001 구현 브랜치 `feat/022-naver-login`을 최신 `dev`에서 따고 `bash scripts/check-migration-numbers.sh`, 원격 작업 브랜치의 마지막 마이그레이션을 본다. `V22`가 비었는지 확인하고, 겹치면 data-model.md·plan.md의 번호를 고친다
- [x] T002 `.review/`가 `.git/info/exclude`에 있는지 확인하고, 공용 초안을 둘 스크래치 폴더를 정한다. `backend/.env.local`에 `NAVER_*` 값을 넣는 법은 quickstart 2(값은 사용자가 넣는다)

---

## Phase 2: Foundational (제공자, 저장, 쿠키)

**Purpose**: 모든 스토리가 기대는 제공자·칸·대기 상태. 이 단계 끝에 `build`가 통과해야 한다

- [x] T003 마이그레이션 B/../resources/db/migration/`V22__naver_login.sql` (data-model.md 그대로. 구현 전에 `SHOW CREATE TABLE`로 `MODIFY COLUMN` 정의를 맞춘다)
- [x] T004 [P] B/common/security/oauth/`SocialProvider.java`: `NAVER` 더함(구글 뒤), `verifiesEmail()`(GOOGLE true, NAVER false). `fromPathValue("naver")`
- [x] T005 [P] B/common/security/oauth/`OAuthProperties.java`: `naver` 묶음(`Client`), B/../resources/`application.yaml` `app.oauth.naver.{client-id,client-secret,redirect-uri}` ← `NAVER_CLIENT_ID`·`NAVER_CLIENT_SECRET`·`NAVER_REDIRECT_URI`. [공용] `backend/.env.example`에 세 줄과 설명(콜백 경로, quickstart)
- [x] T006 B/common/security/oauth/`OAuthProviderClient.java`: `default authorizationUrl(state, nonce, challenge, boolean reprompt)`(기본은 reprompt 무시)
- [x] T007 B/common/security/oauth/`NaverOAuthClient.java`(새): 인가 주소(+`auth_type=reprompt`), 토큰 교환(client_secret, state), 프로필 조회, `OAuthIdentity(NAVER, id, email|null, false, null)`. 접근 토큰 미저장, 실패는 빈 값 + 로그(이유·HTTP 상태만). 구글과 같은 시간 제한. 테스트용 패키지 생성자(`RestClient`) (plan P1)
- [x] T008 [P] B/api/entity/auth/`VerificationPurpose.java` `SOCIAL_EMAIL`. B/common/mail/`AuthMail.java` `SOCIAL_EMAIL_CODE`, `AuthMailTemplates`에 코드 메일(contracts "메일"), B/api/service/auth/`EmailVerificationService.mailOf`에 쓰임 갈래
- [x] T009 [P] B/api/entity/user/`UserSocialAccount.java`: `email` NULL 허용, `emailVerified`(기존 6인자 생성자는 `true`로 남김, 7인자 더함) (data-model)
- [x] T010 B/api/repository/jpa/user/`UserSocialAccountRepository`·B/api/repository/reader/user/`UserSocialAccountReader`: `existsByEmail`·`findEarliestEmail`·해제 점유 정리 조회를 확인된 행만으로 (data-model "조회 규칙")
- [x] T011 B/common/security/oauth/`OAuthEmailPending.java`(새, toString 막음), `OAuthCookies.java`: `oauth_email` 쓰기·읽기·지우기(Strict, 10분), `oauth_signup`에 `vid`·유효 시간 인자, `oauth_link`에 `vid`·`method`(없으면 PASSWORD). `OAuthSignup`·`OAuthLinkPending`에 칸 더함(기존 생성자 남김)

**Checkpoint**: `.\gradlew.bat build` 통과

---

## Phase 3: User Story 1 — 네이버로 가입한다 (P1) 🎯 MVP

- [x] T012 [US1] B/api/application/v1/auth/`SocialLoginApplication.callback`: 연결 없음 + `verifiesEmail()==false` 갈래(관리자 삭제 확인 뒤, 구글 `checkSignUp` 앞). 이메일 정규화 실패 → `emailConsent`(T025), 그 밖 → `oauth_email` + `/sign-in/verify-email`(+next). 접속 이력 없음 (plan P3, contracts 콜백 표)
- [x] T013 [US1] B/api/service/user/`SocialAccountService`: `checkEmailOwner(email)` → 점유 없음 / 연동 가능(회원 ID) / 연동 불가 (plan P4의 자격, 정지는 빼고). 네이버 가입 저장(`signUp`)이 `email_verified=true`로 연결을 만들게 인자 더함
- [x] T014 [US1] B/api/application/v1/auth/`SocialEmailApplication.java`(새): `status(oauth_email, oauth_signup)`(US1-AC8 이어 가기), `sendCode`(019 `EmailVerificationService.request(SOCIAL_EMAIL, email, CODE, null)`), `verifyCode`(019 가입 확인과 같은 새 트랜잭션 커밋 → `requireVerified`, 그 뒤 T013으로 갈래, 정지는 `UserSuspensionService.requireLinkable`). 결과대로 쿠키 바꿈
- [x] T015 [US1] B/api/application/v1/auth/`SocialLoginApplication.signUp`: 이메일을 확인하지 않는 제공자는 `vid` 필수, 저장 트랜잭션에서 `consume(vid, SOCIAL_EMAIL)` (contracts "sign-up")
- [x] T016 [US1] B/api/controller/v1/auth/`ApiOAuthController`: `GET/POST /email-code`, `POST /email-code/verify`(요청·응답 DTO, Swagger 예시 `naver`), `authorize`의 `reprompt` 쿼리
- [x] T017 [P] [US1] F/api(oauth)·F/types: email-code 상태·보내기·확인 (손으로 타입)
- [x] T018 [US1] F/app/(public)/sign-in/verify-email/`page.tsx`(새): contracts/screens.md 그대로. 019 코드 입력 부품 재사용, 열릴 때 한 번만 보내기, `next=SIGN_UP`이면 닉네임 화면, "코드를 받을 수 없어요" 펼침, 오류 안내
- [x] T019 [P] [US1] [공용] F/components/auth/`social-buttons.tsx` `ORDER`·스타일에 `naver`, F/app/`globals.css` 네이버 토큰(plan Q6 결정대로), 네이버 로고(장식)

**Checkpoint**: 손으로 quickstart 3의 1~4

---

## Phase 4: User Story 2 — 다시 로그인한다 (P1)

- [x] T020 [US2] 연결된 네이버 회원은 지금 `logIn` 그대로 지나는지 확인(코드 없음, 이메일 없이도). 바꿀 것이 없으면 이 줄은 확인만 하고 닫는다 (FR-008·FR-011)

---

## Phase 5: User Story 3 — 코드 연동 (P2)

- [x] T021 [US3] B/api/service/user/`SocialAccountService`: `findCodeLinkTarget`(USER, 활동 중, 잠금 아님, NAVER 없음), `requireCodeLinkView(userId)`(닉네임·태그), `linkVerified(userId, provider, subject, email)`(행 잠금, 자격·점유·중복 다시, `email_verified=true`; A015·A012) (plan P4)
- [x] T022 [US3] B/api/application/v1/auth/`SocialLinkApplication`: `view`가 method별 응답(PASSWORD: loginId, CODE: nickname·tag), `linkVerified`(TransactionTemplate: consume → linkVerified → 정지 다시 → 커밋 뒤 토큰·성공 이력), 비밀번호 `link`는 CODE 쿠키를 A009로 막음
- [x] T023 [US3] B/api/controller/v1/auth/`ApiOAuthController`: `GET /link` 응답 칸 더함, `POST /link/verified`
- [x] T024 [US3] F/app/(public)/sign-in/link/`page.tsx` [공용 일부]: CODE 갈래(안내 상자, "연동하고 로그인", "내 계정이 아니에요" → DELETE 뒤 US3-AC5 안내). 이메일 확인 화면의 A015·A405·A406 안내(T018에 더함)

---

## Phase 6: User Story 4 — 실패 안내 (P2)

- [x] T025 [US4] 콜백 `emailConsent`(T012)의 접속 이력 A014. 로그인 화면 [공용] F/app/(public)/sign-in/`page.tsx`(또는 안내 부품)에 `oauthError=emailConsent` 안내와 "다시 동의하기"(`/api/v1/auth/oauth/naver/authorize?reprompt=true`)

---

## Phase 7: User Story 5 — 계정 관리 탭 연결 (P2)

- [x] T026 [US5] B/api/service/user/`SocialConnectService`: `verifiesEmail()==false`면 preview에서 이메일 확인·중복을 건너뛰고, complete에서 점유하지 않으며 `email_verified = (email != null && 점유 주인 == 이 회원)`. 해제 점유 정리는 확인된 행만 (plan P5)
- [x] T027 [P] [US5] [공용] F/components/account-management/`social-accounts.tsx` `PROVIDERS`에 `naver`, F/types/`social-accounts.ts`·F/lib/`sign-up-email.ts` 유니온에 `NAVER`

---

## Phase 8: User Story 6·7 — 019 더하기, 관리자 표시 (P3)

- [x] T028 [US6] 019 `EmailSignupService`의 주인 판단이 점유 기준이라 바뀔 것이 없는지 확인. 019 FR-025 화면의 제공자 이름(F/app/(public)/sign-up/add-credentials)에 네이버 라벨
- [x] T029 [P] [US7] [공용] F/types/`user-admin.ts` `SocialProvider`에 `"NAVER"`. 관리자 드로어·접속 이력 라벨은 ko.json 키(T030)
- [x] T030 [공용] `frontend/messages/ko.json` 키 더하기: 단추, 제공자 이름(사용자 관리·계정 관리·접속 이력 자리), 이메일 확인 화면, 안내 상자, emailConsent, 연동 완료 알림 (contracts/screens.md 문구)
- [x] T031 B/common/mail/`AuthMailTemplates` 이미 가입 안내의 "소셜 계정(구글, 디스코드)" → 제공자 나열을 고친다. **기존 단언이 이 문구를 보면 고치지 말고 멈추고 보고한다**

---

## Phase 9: 공용 패치와 다른 스펙

- [x] T032 [공용] `.review/022-naver-login.patch`: T005(.env.example)·T019·T024(남의 줄)·T025·T027·T029·T030의 diff. 머리에 기존 줄을 바꾼 5곳과 이유(plan 표). 남의 줄을 더 바꿔야 하면 멈추고 보고
- [x] T033 내 담당 스펙 제자리 수정(plan "다른 스펙 영향" 중 "구현 PR"): 010 spec·contracts·data-model, 019 FR-007·FR-025·research R2·data-model, 018 FR-024·quickstart, 021 D3. `specs/README.md` 022 상태
- [ ] T034 따로 둘 목록을 PR 설명에 적는다: 002 US3-AC5(haily), 005 라벨, 012 개인정보처리방침(배포·검수 전 필수, haily), 020 토큰 줄(hyeonchang), `docs/privacy.md`(팀, diff를 `.review/022-privacy.patch`로) (2026-12-13: 목록은 정리했다. PR을 만들 때 설명에 넣는다)

---

## Phase 10: Polish

- [x] T035 로그·toString 점검: 이메일·코드·네이버 식별자·접근 토큰이 로그와 예외 메시지에 없는지(`OAuthEmailPending`, 클라이언트 로그, 메일 이벤트)
- [ ] T036 quickstart 3 손 확인 1~9(특히 9 "필수 이메일을 뺄 수 있는지"), 결과로 research R1-1 고침 (사람이 한다: 실제 네이버 앱 값 필요)

---

## Phase 11: Tests (맨 끝, CLAUDE.md)

- [x] T037 [P] BT/support/`FakeNaverOAuthProviderClient.java`(새): 구글 `FakeOAuthProviderClient`와 같은 방식(코드 → 신원 등록, 이메일 null 가능, reprompt 기록, 켜기·끄기)
- [x] T038 BT/api/`NaverLoginAcceptanceTest.java`(새, `@Tag("db")`): 아래 표의 백엔드 AC 하나씩. 메일은 가짜 발송기 우편함
- [x] T039 [P] BT/common/security/oauth/`NaverOAuthClientTest.java`(새, 단위): US4-AC2(reprompt 주소), 프로필 파싱·이메일 없음·실패 빈 값·로그에 토큰 없음
- [x] T040 기존 테스트에서 생성자만 바뀌는 곳(연결 행 7인자 등)을 인자만 맞춘다. 단언은 바꾸지 않는다(원칙 V). 구글 테스트가 실패하면 멈추고 보고
- [x] T041 [P] 프론트 단위(tests/unit): 아래 표의 "화면" 줄(`naver-login.dom.test.tsx` 새 파일 하나에 모음)
- [ ] T042 로컬 `.\gradlew.bat build`, `npm run check`. [공용] 프론트(로그인 화면·ko.json)를 바꾸므로 메모리 규칙대로 push 전 e2e 전체. dbTest는 PR CI (2026-12-13: build·check 통과. e2e·dbTest는 사용자 지시로 로컬에서 돌리지 않고 PR CI로 본다)

### AC와 테스트

백엔드는 `NaverLoginAcceptanceTest`(db), 단위는 표시. 화면은 `naver-login.dom.test.tsx`. 테스트 이름은 `US1-AC1 ...` 모양.

| AC | 테스트 | 무엇을 보나 |
|---|---|---|
| US1-AC1 | 백엔드 | providers에 `naver`, 설정 없으면 없음 (화면: 단추가 보임) |
| US1-AC2 | 백엔드 | 콜백 → `/sign-in/verify-email` + `oauth_email`, POST email-code → `SOCIAL_EMAIL_CODE` 메일, 회원·연결·점유 없음 |
| US1-AC3 | 백엔드 | 맞는 코드 → `next=SIGN_UP` |
| US1-AC4 | 백엔드 | sign-up → 비밀번호 없는 회원, 연결 `email_verified=true`, 점유, 토큰 |
| US1-AC5 | 백엔드 | B501(남은 횟수)·B502·B503·B504, 019 가입과 합친 B505 |
| US1-AC6 | 백엔드 | 확인 전 떠남 → 행 없음, 다시 콜백 → 이메일 확인부터 |
| US1-AC7 | 화면 | "코드를 받을 수 없어요" 안내와 링크 |
| US1-AC8 | 백엔드 | 코드 맞힌 `oauth_signup`이 있으면 GET email-code가 `next=SIGN_UP`, 다른 식별자면 아님 |
| US2-AC1 | 백엔드 | 연결된 네이버 → `/auth/oauth/done`, 코드 메일 없음 |
| US2-AC2 | 백엔드 | 이메일 바뀐 신원 → 같은 회원, 저장 이메일·점유 그대로 |
| US2-AC3 | 백엔드 | 탈퇴 유예·관리자 삭제·접속 차단 정지·잠금 → 구글과 같은 주소 |
| US3-AC1 | 백엔드 | 점유된 이메일과 새 이메일의 콜백·GET·POST email-code 응답이 같음 |
| US3-AC2 | 백엔드 | `next=LINK`, GET link `method=CODE`·닉네임·태그, `loginId` 없음, 아직 연결 없음 |
| US3-AC3 | 백엔드 | link/verified → 토큰, 연결 `email_verified=true`, 비밀번호·회원 이메일·구글 연결 그대로 (기본 회원, 구글 회원 둘 다) |
| US3-AC4 | 백엔드 | 연동 뒤 콜백 → 바로 로그인 |
| US3-AC5 | 백엔드 | DELETE link 뒤 link/verified → A009, 바뀐 것 없음 (화면: 안내 문구) |
| US3-AC6 | 백엔드 | 관리자 계정·잠금·탈퇴 유예·관리자 삭제 유예·이미 네이버 연결 → verify A015 |
| US3-AC7 | 백엔드 | 읽기 전용 A406·접속 차단 A405 |
| US3-AC8 | 백엔드 | 만료 쿠키 A009, 그사이 잠금 A015, 그사이 다른 회원 연결 A012 |
| US3-AC9 | 백엔드 | 접속 이력 성공(그 회원 아이디) |
| US4-AC1 | 백엔드 | 이메일 없는 신원 → `oauthError=emailConsent&provider=naver`, A014 이력, 메일 없음 (화면: 안내와 "다시 동의하기") |
| US4-AC2 | 단위 `NaverOAuthClientTest` | reprompt면 인가 주소에 `auth_type=reprompt` |
| US4-AC3 | 백엔드 | 연결된 네이버가 이메일 없이 → 로그인 |
| US4-AC4 | 백엔드 | 취소 → `/sign-in`, state 불일치·교환 실패 → failed, 꺼짐 → disabled |
| US5-AC1 | 백엔드 | 계정 관리 탭 연결 → 코드 없이 연결 |
| US5-AC2 | 백엔드 | 남이 점유한 이메일 → 연결됨, `email_verified=false`, 점유 그대로, 이 회원 알림 주소(`noticeChannel`)에 안 쓰임 |
| US5-AC3 | 백엔드 | 내 점유 이메일과 같음 → `email_verified=true` |
| US5-AC4 | 백엔드 | 다른 회원 연결 A012, 관리자 A010, 정지 중 막힘 |
| US5-AC5 | 백엔드 | 이메일 없는 네이버 → 연결됨 |
| US5-AC6 | 백엔드 | 해제(마지막 수단 A013), 해제 뒤 콜백 → 이메일 확인 화면 |
| US6-AC1 | 백엔드 | 네이버 가입 회원 이메일로 019 코드 확인 → 더하기 화면(`ADD_CREDENTIALS`) |
| US6-AC2 | 백엔드 | 점유하지 않은 네이버 연결 이메일 → 019 새 가입(`ACCOUNT`) |
| US7-AC1 | 백엔드 | 관리자 사용자 응답 `socialProviders`에 `NAVER` (화면: 라벨 "네이버") |
| US7-AC2 | 백엔드 | 접속 이력에 네이버 성공·실패 (화면: 라벨) |

---

## Dependencies & Execution Order

- Phase 1 → Phase 2 → US1(Phase 3) → US3(Phase 5, US1의 이메일 확인 위에) → 나머지(US2·US4·US5·US6·US7은 Phase 2 뒤 서로 독립)
- Phase 9(공용 패치·스펙)는 기능 코드가 끝난 뒤, Phase 11(테스트)은 맨 끝
- T014는 T011·T013에, T022는 T021에, T024는 T018·T023에 기댄다

## Parallel Example

```text
Phase 2: T004, T005, T008, T009를 함께 (다른 파일)
Phase 11: T037, T039, T041을 함께
```

## Implementation Strategy

- MVP는 US1(+US2 확인): 네이버로 가입하고 다시 들어온다. 여기까지로 한 번 손 확인(quickstart 3의 1~4)
- 그다음 US3(코드 연동)과 US4(미동의 안내), 그 뒤 US5~US7
- 운영에서는 검수 통과 전 `NAVER_*`를 비워 단추를 숨긴다(quickstart 5)
