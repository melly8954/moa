# Implementation Plan: 네이버 로그인 (naver-login)

**Branch**: `feat/022-naver-login` (이 문서는 `docs/022-naver-login-plan`) | **Date**: 2026-12-13 (dev `20ec11e`) | **Spec**: [spec.md](spec.md)

**Input**: `specs/022-naver-login/spec.md` (A안, 2026-12-13 사용자 결정), research R1(개발자센터 직접 확인 포함)

## Summary

010 소셜 로그인의 서버 경유 구조(`OAuthProviderClient` 경계, 서명 쿠키 상태, `SocialLoginApplication` 콜백 분기)에 제공자 `NAVER`를 더한다. 구글과 달라지는 것은 하나다: 네이버는 이메일을 확인하지 않으므로(`SocialProvider.verifiesEmail() == false`), 연결되지 않은 네이버 식별자는 콜백에서 바로 가입·연동으로 가지 않고 **이메일 확인 대기 쿠키(`oauth_email`) → 019 코드(새 쓰임 `SOCIAL_EMAIL`) → 가입(`oauth_signup`) 또는 코드 연동(`oauth_link`, 비밀번호 없음)** 으로 간다. 계정 관리 탭 연결은 010 그대로 하되 이메일을 점유하지 않고, 연결 행에 `email_verified` 칸(V22)을 둬 확인되지 않은 네이버 이메일이 점유·019 주인 판단·018/021 알림 주소에 쓰이지 않게 한다.

## Technical Context

**Language/Version**: Java 21 (Spring Boot 3, 키트 springboot 템플릿), TypeScript (Next 16, 키트 web-next)

**Primary Dependencies**: Spring Web `RestClient`(구글 클라이언트와 같은 JDK HTTP 클라이언트·시간 제한), jjwt(서명 쿠키, 기존 `OAuthCookies`), react-query, next-intl

**Storage**: MySQL. `tb_user_social_account`(칸 더함), `tb_email_verification`(쓰임 값 더함). Flyway `V22`

**Testing**: 백엔드 인수 테스트 `@Tag("db")`(CI `db-test`), 가짜 제공자(`FakeNaverOAuthProviderClient`, 구글 `FakeOAuthProviderClient`와 같은 방식), 네이버 클라이언트 단위 테스트(`MockRestServiceServer`), 프론트 vitest dom 테스트

**Target Platform**: 웹 (PC·모바일 브라우저)

**Project Type**: web (backend + frontend 모노레포)

**Performance Goals**: 콜백 한 번에 네이버 호출 2번(토큰, 프로필). 구글과 같은 시간 제한(연결·읽기)

**Constraints**: 네이버 접근 토큰·Client Secret은 서버 밖으로 나오지 않고 저장하지 않는다(FR-013). 코드 확인 전 계정 유무가 응답·시간으로 드러나지 않는다(FR-003). 비밀번호를 묻지 않는다(SC-005)

**Scale/Scope**: 제공자 하나, 새 화면 1개(이메일 확인), 기존 화면 4개 변경(로그인 단추·안내, 연동, 계정 관리 탭, 관리자 드로어)

## Constitution Check

| 원칙 | 확인 |
|---|---|
| I. 스펙이 먼저 | spec에 `[NEEDS CLARIFICATION]` 없음. 이 plan의 결정(P1~P6)은 spec 범위 안의 방법이다. spec에 없는 동작은 더하지 않는다 |
| II. AC마다 테스트 | AC 34개 → tasks "AC와 테스트" 표. 백엔드 인수 테스트 + 프론트 dom 테스트, 이름에 AC 번호 |
| III. 키트를 따른다 | 키트 oauth 헬퍼는 없다(010 그대로). 계층 규칙(ArchitectureTest): 트랜잭션은 Application(`TransactionTemplate`), Service는 자기 도메인 Reader/Writer만, 예외는 Service에서만 던진다 |
| IV. 제자리 수정 | 010·018·019·021의 내 담당 스펙은 구현 PR에서 그 자리를 고친다. 남의 담당 스펙은 목록만 넘긴다(아래 "다른 스펙 영향") |
| V. 테스트를 고치지 않음 | 기존 구글 테스트의 단언은 바꾸지 않는다. 연결 행 칸이 늘어 생성자만 바뀌는 곳은 단언 없이 인자만 |
| VI. 시크릿 | Client ID·Secret은 환경 변수. 문서·로그에 값 없음. 이메일·코드·식별자는 로그·toString에 싣지 않는다 |
| 기술 제약 | `docs/db.md`: `BOOLEAN NOT NULL`, 기존 행이 있어 `DEFAULT` 허용, COMMENT 같은 마이그레이션에서. 목록 종류: 계정 관리 탭 제공자 줄은 구성 목록(상한 = 켜진 제공자 수) |

설계 뒤 다시 확인: 위반 없음. 복잡도 표 없음.

## 핵심 결정

### P1. 네이버 클라이언트: OAuth 2.0 인가 코드 → 토큰 → 프로필 (OIDC 안 씀)

- `NaverOAuthClient implements OAuthProviderClient` (`common/security/oauth`). 인가 `https://nid.naver.com/oauth2.0/authorize`(response_type=code, client_id, redirect_uri, state), 토큰 `https://nid.naver.com/oauth2.0/token`(grant_type=authorization_code, client_id, client_secret, code, state), 프로필 `GET https://openapi.naver.com/v1/nid/me`(Bearer)
- 신원: subject = `response.id`, email = `response.email`(없으면 null), name = null(받지 않음, spec FR-002), emailVerified = false. 접근 토큰은 메서드 안에서만 쓰고 버린다
- nonce·PKCE는 이 엔드포인트 문서에 없어 쓰지 않는다(인터페이스 인자는 무시). state는 기존 `oauth_state` 쿠키 대조가 막는다
- 재동의: 인터페이스에 `default String authorizationUrl(state, nonce, challenge, boolean reprompt)`를 더하고 네이버만 `auth_type=reprompt`를 붙인다. 시작 주소 `GET /api/v1/auth/oauth/naver/authorize?reprompt=true`
- 왜 OIDC가 아닌가: 이메일은 어차피 프로필 조회로 받고(id_token에 없음, R1), id_token 서명·jwks 확인을 더해도 얻는 것이 state + 서버 간 토큰 교환(client_secret)보다 크지 않다. `sub`가 프로필 `id`와 같은지 문서에 없어 둘을 섞으면 식별자가 갈릴 위험도 있다
- 실패(토큰·프로필 오류, `response.id` 없음)는 구글처럼 빈 값 + 로그(이유·HTTP 상태만, 이메일·토큰 없음)
- 테스트를 위해 `RestClient`를 받는 패키지 생성자를 둔다(`MockRestServiceServer`)

### P2. 제공자가 이메일을 확인하는지: `SocialProvider.verifiesEmail()`

- `GOOGLE(true)`, `NAVER(false)`. 디스코드는 이번 범위가 아니라 더하지 않는다. enum 순서 = 단추·설정 줄 순서(`enabledProviders()`가 자연 순서)라 `NAVER`는 `GOOGLE` 뒤
- `OAuthIdentity.emailVerified`는 그대로 두고(구글 값), 분기는 provider 성질로 한다. 네이버 신원이 구글 규칙(`checkSignUp`의 A014)에 잘못 들어가지 않게 콜백에서 먼저 가른다

### P3. 처음 들어오는 네이버: 이메일 확인 흐름 (019 재사용)

```text
콜백(연결 없음, verifiesEmail=false)
 ├ 관리자가 지운 연결 회원 → 지금처럼 deletedByAdmin
 ├ 이메일 없음·형식 아님 → /sign-in?oauthError=emailConsent&provider=naver (접속 이력 실패 A014)
 └ 그 밖 → oauth_email 쿠키(provider, subject, email, next) → /sign-in/verify-email
/sign-in/verify-email
 ├ GET  /api/v1/auth/oauth/email-code         → 화면 값(이메일, 다시 받기까지 남은 초). 같은 식별자로 코드를 맞힌
 │                                              oauth_signup이 아직 있으면 next=SIGN_UP (US1-AC8)
 ├ POST /api/v1/auth/oauth/email-code         → EmailVerificationService.request(SOCIAL_EMAIL, email, CODE)
 └ POST /api/v1/auth/oauth/email-code/verify  → verify(SOCIAL_EMAIL, email, code)
      ├ 점유 없음 → oauth_signup(+verificationId, 30분) → next=SIGN_UP
      ├ 연동할 수 있는 점유 주인 → oauth_link(+verificationId, 10분, method=CODE) → next=LINK
      ├ 연동할 수 없음 → 409 A015 / 정지 → 401 A405·A406(021 requireLinkable)
      └ 코드 틀림·만료 → 019와 같은 A50x
```

- **쓰임**: `VerificationPurpose.SOCIAL_EMAIL`을 새로 둔다(값 12자, 칸 VARCHAR(20)). 019 FR-007 "다른 쓰임에는 통하지 않는다"를 지키려면 가입(SIGNUP)과 나눠야 한다: SIGNUP으로 보내면 019 가입 화면의 코드로 네이버 확인이 통하고 그 반대도 된다. 발송 제한은 `countSince(emailHash)`가 쓰임을 가리지 않아 019 가입·재설정과 합쳐 센다(spec FR-005). 메일은 새 `AuthMail.SOCIAL_EMAIL_CODE`(코드 메일 모양, 쓰임 "네이버 로그인 이메일 확인")
- **코드 발송을 콜백이 아니라 화면 요청으로**: 콜백은 화면 이동이라 019의 B504(간격)·B505(한도)·A504(메일 꺼짐)를 오류 응답으로 줄 수 없다. 화면이 열리면 한 번 보내고 "코드 다시 받기"도 같은 API라 019 가입 화면과 같은 안내를 그대로 쓴다. 응답은 점유 여부와 상관없이 같다(`Requested`). 메일 종류는 늘 CODE(019 가입처럼 ALREADY_REGISTERED로 바꾸지 않는다: 코드를 맞혀야 다음으로 간다)
- **US1-AC8 이어 가기는 콜백이 아니라 화면 API에서**: 콜백은 네이버에서 넘어오는 사이트 간 이동이라 SameSite=Strict인 `oauth_signup`이 실리지 않는다(010 research R6과 같은 이유). 그래서 이메일 확인 화면의 첫 요청(같은 사이트)이 `oauth_email`과 `oauth_signup`을 함께 읽어, 같은 제공자·식별자로 코드를 맞힌 가입 대기가 있으면 코드 없이 닉네임 화면으로 보낸다
- **대기 상태는 서명 쿠키**(010과 같은 방식, 서버 세션 없음): `oauth_email`(새, `PATH=/api/v1/auth/oauth`, SameSite=Strict, 10분). 이메일·식별자가 들어 있어 toString을 막는다. 코드 확인 뒤 `oauth_email`은 지운다
- **010 가입·연동 대기와의 관계**: 새 쿠키를 늘리지 않고 기존 `oauth_signup`·`oauth_link`에 선택 칸 `verificationId`(Long, 구글은 null)를 더한다. 네이버(`verifiesEmail=false`)의 가입·연동은 이 칸이 있어야 받고, 저장 트랜잭션에서 `EmailVerificationService.consume(id, SOCIAL_EMAIL)`로 한 번만 쓴다(019 `SignupTicket`과 같은 방식). 네이버 `oauth_signup` 유효 시간은 019 `verifiedTtl()`(30분, spec FR-005·US1-AC8), `oauth_link`는 지금 값(10분, spec FR-007)
- **시간 차**: verify는 점유 조회 1번 + (주인이 있으면) 회원·정지 조회를 한다. 그 결과는 코드를 맞힌 뒤에만 나가므로 계정 유무 노출이 아니다. 코드 발송 API는 점유를 보지 않는다

### P4. 코드 연동 (spec FR-007, US3)

- 자격(`SocialAccountService.findCodeLinkTarget`): 점유 주인이 `USER`, 활동 중(탈퇴·지움 아님, `userReader.find`), 관리자 잠금 아님, 그 회원에 `NAVER` 연결이 없음. 비밀번호·회원 이메일은 보지 않는다(구글 회원도 대상). 정지는 `UserSuspensionService.requireLinkable`(021, A405·A406). Application이 두 Service를 부른다
- 화면: 기존 `/sign-in/link` 페이지를 쓴다. `GET /api/v1/auth/oauth/link`가 `method: "PASSWORD" | "CODE"`와, CODE면 `nickname`·`tag`를 준다(PASSWORD면 지금처럼 `loginId`). CODE면 비밀번호 칸 없이 "연동하고 로그인"·"내 계정이 아니에요"
- 확인: 새 `POST /api/v1/auth/oauth/link/verified`(본문 없음). `SocialLinkApplication`이 `TransactionTemplate` 안에서 `consume(verificationId, SOCIAL_EMAIL)` → `socialAccountService.linkVerified(userId, provider, subject, email)`(회원 행 잠금, 자격 다시, 점유가 그 회원 것인지, 그 회원에 NAVER 없음, 식별자가 어디에도 없음; `email_verified=true`로 저장) → 정지 다시 → 커밋 뒤 토큰 발급·성공 이력. 실패는 지금 연동과 같은 A015·A012·A009
- "내 계정이 아니에요": 지금의 `DELETE /link`(대기 버림)를 그대로 쓰고 화면이 안내(US3-AC5)를 보인다
- 비밀번호 연동(`POST /link`)은 `method=CODE` 쿠키를 받지 않는다(A009). 반대로 `/link/verified`는 `method=PASSWORD`를 받지 않는다

### P5. 연결 행의 "확인된 이메일" (V22, spec FR-010)

- `tb_user_social_account`: `email_verified BOOLEAN NOT NULL DEFAULT TRUE`(기존 행은 구글이라 참) 더함, `email`을 NULL 허용으로(이메일 없이 연결, US5-AC5), COMMENT 고침(provider에 NAVER, subject "제공자 계정 식별자 (구글 sub, 네이버 id)", email·email_verified 뜻)
- `tb_email_verification.purpose` COMMENT에 `SOCIAL_EMAIL`(MODIFY COLUMN, 정의 그대로)
- 번호: dev 마지막 `V21__signup_mail_deleted_by_admin.sql` 다음 **`V22__naver_login.sql`**. 구현 브랜치를 딸 때 `bash scripts/check-migration-numbers.sh`와 원격 브랜치의 마지막 번호를 다시 본다
- 확인되지 않은 행을 빼야 하는 곳(내 담당 Reader): `UserSocialAccountReader.existsByEmail`(가입·연결의 옛 중복 확인) → `existsByEmailAndEmailVerifiedTrue`, `findEarliestEmail`(018·021 알림 주소) → 확인된 행만, 해제의 점유 정리("남은 연결이 그 이메일을 쓰는지") → 확인된 행만
- 계정 관리 탭 연결(`SocialConnectService`): `verifiesEmail=false`면 preview의 EMAIL_UNVERIFIED·EMAIL_IN_USE를 건너뛰고, complete에서 점유하지 않으며, `email_verified = (email != null && 점유 주인 == 이 회원)`. 그 밖(A012·A010·정지·CSRF)은 그대로

### P6. 접속 이력·관리자 표시

- 로그인 아이디: 연결 없는 네이버 실패는 지금 규칙(`naver:` + subject 앞 8자). 성공(가입·코드 연동·다시 로그인)은 그 회원 아이디
- 코드 틀림은 남기지 않는다(spec 가정). 이메일 미동의는 A014 실패
- 관리자 사용자 관리·접속 이력의 제공자 이름은 응답이 enum 이름(`NAVER`)을 주므로 화면 라벨만 더한다

## 프론트

| 화면 | 바꿀 것 | 파일(담당) |
|---|---|---|
| 로그인 소셜 단추 | "네이버로 계속하기". 네이버 로그인 버튼 가이드 모양을 020 토큰 `--naver`·`--naver-foreground`·`--naver-border`로. 가이드 기본 색(흰 글자/`#03C75A`)은 대비 약 2.4:1이라 020 색 검사에 걸린다 → Q6 | `F/components/auth/social-buttons.tsx`(hyeonchang, 순서 배열·스타일 맵 줄 변경 → 패치), `F/app/globals.css`(haily·hyeonchang, 토큰 더하기만) |
| 로그인 안내 | `oauthError=emailConsent`: "이메일 제공에 동의해야 가입할 수 있어요" + "다시 동의하기"(`/api/v1/auth/oauth/naver/authorize?reprompt=true`) | `F/app/(public)/sign-in/page.tsx` 또는 안내 부품(여럿 담당, 더하기만 → 패치) |
| 이메일 확인 (새) | `/sign-in/verify-email`: 이메일 보이기, 코드 6칸, 다시 받기(남은 초), 019 오류 안내, "코드를 받을 수 없어요" 펼침(US1-AC7), 취소 | 새 파일(내 것). 019 코드 입력 부품을 다시 쓴다 |
| 연동 | `/sign-in/link`: `method=CODE`면 안내 상자 "이 이메일로 가입된 계정이 있어요 ({닉네임}#{태그})", "연동하고 로그인", "내 계정이 아니에요"(누르면 US3-AC5 안내) | `F/app/(public)/sign-in/link/page.tsx`(주로 내 것, hyeonchang 1커밋 → 패치) |
| 계정 관리 탭 | 제공자 줄에 네이버 | `F/components/account-management/social-accounts.tsx`(`PROVIDERS` 배열 줄 변경 → 패치) |
| 관리자 드로어·접속 이력 | 제공자 라벨 "네이버" | `F/types/user-admin.ts`(haily, 유니온 줄 변경 → 패치), `F/types/social-accounts.ts`·`F/lib/sign-up-email.ts`(내 것) |
| 문구 | `ko.json` 키 더하기만 | [공용] |
| API | `F/api/oauth.ts` 등에 email-code·verify·link/verified (손으로 타입) | 내 것 |

## Project Structure

### Documentation (this feature)

```text
specs/022-naver-login/
├── spec.md
├── plan.md              # 이 파일
├── research.md          # R1 네이버 문서(+개발자센터 확인), R2 A안, R3 구글로만 적힌 곳, R4 하드코딩, R5 plan 결정 근거
├── data-model.md
├── quickstart.md        # 앱 등록, 손 확인, 검수 자료, 배포 메모
├── contracts/
│   ├── auth-naver.md    # API·콜백·쿠키
│   └── screens.md       # 화면
├── checklists/requirements.md
└── tasks.md
```

### Source Code (repository root)

```text
backend/src/main/java/com/moa/
├── common/security/oauth/   SocialProvider(+NAVER, verifiesEmail), NaverOAuthClient(새), OAuthProviderClient(+reprompt),
│                            OAuthProperties(+naver), OAuthCookies(+oauth_email, verificationId·method 칸), OAuthEmailPending(새)
├── api/entity/auth/         VerificationPurpose(+SOCIAL_EMAIL)
├── api/entity/user/         UserSocialAccount(+emailVerified, email null 허용)
├── api/repository/...       UserSocialAccountRepository·Reader (확인된 행만)
├── api/service/user/        SocialAccountService(+findCodeLinkTarget, linkVerified, 네이버 가입 확인), SocialConnectService(네이버 연결)
├── api/service/auth/        EmailVerificationService(mailOf에 SOCIAL_EMAIL)
├── api/application/v1/auth/ SocialLoginApplication(콜백 갈래), SocialEmailApplication(새: 코드 보내기·확인), SocialLinkApplication(+linkVerified)
├── api/controller/v1/auth/  ApiOAuthController(+email-code, verify, link/verified, reprompt)
├── common/mail/             AuthMail(+SOCIAL_EMAIL_CODE), AuthMailTemplates
└── resources/               application.yaml(app.oauth.naver), db/migration/V22__naver_login.sql
backend/src/test/java/com/moa/  support/FakeNaverOAuthProviderClient(새), api/NaverLoginAcceptanceTest(새), common/security/oauth/NaverOAuthClientTest(새)
frontend/src/  app/(public)/sign-in/verify-email/(새), sign-in/link, components/auth, components/account-management, api, types; messages/ko.json
```

**Structure Decision**: 기존 web 모노레포 구조. 새 Application `SocialEmailApplication`은 코드 보내기·확인만 맡는다(`SocialLoginApplication`이 이미 346줄이고 019 코드 흐름은 성격이 다르다)

## 다른 스펙 영향: 이번 구현 PR에서 고칠 것 / 따로 둘 것

| 스펙·문서 | 담당 | 언제 | 무엇 |
|---|---|---|---|
| `010-social-login` spec·contracts·data-model | jeonggi4007(대부분) | **구현 PR** | FR-001·FR-006 제공자 목록, FR-014 네이버 예외, FR-016 대상 줄, Edge Cases "지금은 구글", data-model `email_verified`. haily·hyeonchang 줄은 건드리지 않고 줄을 더한다 |
| `019-basic-signup` spec·research·data-model | jeonggi4007 | **구현 PR** | FR-007 쓰임 `SOCIAL_EMAIL`, FR-025 화면 이름(제공자), research R2 "확인되지 않은 연결은 주인 아님", data-model `purpose` COMMENT |
| `018-member-withdrawal` spec·quickstart | jeonggi4007 | **구현 PR** | FR-024 받는 주소 "확인된 소셜 이메일", quickstart 네이버 줄 |
| `021-member-suspension` spec | jeonggi4007 | **구현 PR** | D3에 022 FR-007·FR-010 한 줄, 알림 주소 같은 규칙 |
| `AuthMailTemplates` "소셜 계정(구글, 디스코드)" 문구 | jeonggi4007 | **구현 PR** | "구글·네이버 등"으로. 기존 단언이 이 문구를 보면 멈추고 보고 |
| `002-admin-users` spec US3-AC5 | haily | 따로 (목록 전달) | 로그인 방식 예에 네이버 |
| `005-admin-login-history` | 키트·haily | 따로 | 라벨 "네이버"(화면 라벨은 이번 PR의 ko.json 더하기로 보인다) |
| `012-terms-privacy` 개인정보처리방침 | haily | 따로, **배포·검수 전 필수** | 수집 항목·제공자에 네이버(식별자, 연락처 이메일) |
| `020-ui-foundation` design-system | hyeonchang | 따로 (토큰은 이번 PR에서 더하기만) | 네이버 단추 토큰 줄 |
| `docs/privacy.md` | 팀 | 따로 (diff를 `.review`에) | 소셜 계정 연결 줄에 제공자·확인되지 않은 이메일 |
| `specs/README.md` 010 줄 | 팀 | 구현 PR | 022 상태만 바꾼다. 010 줄은 그대로 |

## 공용·다른 담당 파일 (add-only, `.review/022-naver-login.patch`)

기존 줄을 바꾸는 곳(더하기만으로 안 되는 곳)은 아래뿐이고, 패치 머리에 이유를 적는다.

| 파일 | 담당 | 바꾸는 줄 |
|---|---|---|
| `F/components/auth/social-buttons.tsx` | hyeonchang | `ORDER` 배열에 `"naver"`, 스타일 맵에 한 줄 더함 |
| `F/components/account-management/social-accounts.tsx` | hyeonchang 1·jeonggi 2 | `PROVIDERS` 배열 |
| `F/types/user-admin.ts` | haily | `SocialProvider` 유니온에 `"NAVER"` |
| `F/app/(public)/sign-in/page.tsx` | 여럿 | 안내 분기에 `emailConsent` 더함(더하기만) |
| `F/app/(public)/sign-in/link/page.tsx` | jeonggi 3·hyeonchang 1 | CODE 갈래 더함 |
| `F/app/globals.css` | haily·hyeonchang | 네이버 토큰 더하기만 |
| `frontend/messages/ko.json` | 공용 | 키 더하기만 |
| `backend/.env.example` | 공용 | 네이버 변수 더하기만 |

## 정해야 할 점 (사용자)

| # | 질문 | 추천 |
|---|---|---|
| Q1 | 코드 발송을 화면 요청으로(콜백이 바로 보내지 않음) 해도 되는가 | 예. 019 오류 안내를 그대로 쓰고 콜백이 오류를 삼키지 않는다 |
| Q2 | 쓰임을 `SIGNUP`과 나눠 `SOCIAL_EMAIL`을 새로 두는가 | 예. 019 FR-007 "다른 쓰임에 통하지 않는다" |
| Q3 | OIDC 대신 OAuth 2.0 + 프로필 조회 | 예 (P1) |
| Q4 | `/sign-in/link` 페이지를 CODE 갈래와 함께 쓰는가, 새 페이지를 두는가 | 함께 쓴다(안내 상자 모양·떠나기·만료 처리가 같다) |
| Q5 | 위 "기존 줄을 바꾸는" 다른 담당 파일 5개를 패치 승인으로 진행하는가 | 예. 더하기만으로는 제공자 목록을 늘릴 수 없다 |
| Q6 | 네이버 단추 색: 가이드 기본(초록 바탕+흰 글자, 대비 부족) / 가이드의 흰 바탕+초록 로고 / 020 색 검사 예외 | 네이버 버튼 가이드(개발자센터 "네이버 로그인 버튼 사용 가이드")에 흰 바탕 모양이 있으면 그것(대비를 넘는다). 없으면 가이드 기본 색 + 020 색 검사 예외(브랜드 단추). 가이드 문서는 이번에 읽지 못했다(R1과 같은 이유). hyeonchang(020)과 맞춘다 |

## Complexity Tracking

없음.
