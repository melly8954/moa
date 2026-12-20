# Research: 네이버 로그인 (022-naver-login)

스펙(spec.md)을 쓰기 전에 조사한 것과, plan 단계에 넘길 입력이다.

## R1. 네이버 로그인 공식 문서 (2026-12-13 확인)

**읽은 곳**: developers.naver.com은 이 작업 환경에서 가져오기가 막혀 직접 읽지 못했다. 네이버가 GitHub에 공개한 같은 문서의 원본(`naver/naver-openapi-guide`, `master`, `ko/login`)을 읽었다. 원본 파일에 마지막 수정일이 보이지 않아 지금 개발자센터 화면과 같은지는 확인하지 못했다. "문서에 없음" 항목 중 일부는 2026-12-13 개발자센터 화면에서 확인했다(R1-1).

- api.md: https://raw.githubusercontent.com/naver/naver-openapi-guide/master/ko/login/api/api.md
- devguide.md: https://raw.githubusercontent.com/naver/naver-openapi-guide/master/ko/login/devguide/devguide.md
- profile.md: https://raw.githubusercontent.com/naver/naver-openapi-guide/master/ko/login/profile/profile.md
- verify.md: https://raw.githubusercontent.com/naver/naver-openapi-guide/master/ko/login/verify/verify.md
- overview.md: https://raw.githubusercontent.com/naver/naver-openapi-guide/master/ko/login/overview/overview.md

| 항목 | 문서 내용 (인용) | 출처 | 스펙 반영 |
|---|---|---|---|
| email의 성격 | "연락처 이메일 주소 : 이메일 규격의 문자열"(네이버 내정보 이메일). "기본적으로 네이버 내정보에 등록되어 있는 '기본 이메일' 즉 네이버ID@naver.com 값이나 사용자가 다른 외부메일로 변경했을 경우는 변경된 이메일 주소로 됩니다." **네이버가 소유를 확인했다는 말은 없다** | devguide 3.3.1, profile.md | A안: 처음 들어올 때 코드 확인 (spec FR-003) |
| email 변경 알림 | "사용자 정보가 변경이 되는 경우 네이버에서는 서비스에게 이 사실을 별도로 알려주지는 않고 있습니다." | devguide 4.1.4 | 저장값을 따라 바꾸지 않는다 (FR-008) |
| email이 없을 수 있음 | "'이용자 식별자'를 제외한 프로필정보는 사용자의 선택에 따라서 제공이 되지 않을수 있습니다." (출력 표는 email 필수 "Y"로 적어 문서끼리 맞지 않는다) | devguide 3.3.1, profile.md | 미동의 안내·재동의 (FR-002) |
| 식별자 id | "'id'라는 애플리케이션당 유니크한 일련번호값". "같은 네이버 회원이라도 네이버 로그인을 적용한 애플리케이션이 다르면 id값이 다른 점". 2021-05-01 이후 앱은 "64자 이내로 구성된 BASE64 형식의 문자열". 바뀌는지는 **문서에 없음** | profile.md 5절, devguide 3.3.2 | 앱을 바꾸지 않는다 (가정). 저장 칸 길이는 plan (지금 `subject` VARCHAR(255)) |
| OIDC | 지원. "Open ID Connect(ODIC)를 사용하여 id_token 발급을 추가로 받는 경우 기존과 다른 API 사용이 필요합니다." 엔드포인트 `https://nid.naver.com/oauth2/authorize`·`/oauth2/token`·`/.well-known/openid-configuration`·`/oauth2/jwks`. scope `openid` 필수, PKCE(S256)·nonce 선택. "이름, 이메일 같은 회원 프로필 정보는 id_token에 담기지 않습니다." `sub`가 프로필 id와 같은지는 **문서에 없음** | devguide 3.5, 4.3.2 | OIDC 여부는 plan. 이메일은 어느 쪽이든 프로필 조회 |
| OIDC 없는 흐름 | 인가 `https://nid.naver.com/oauth2.0/authorize`(response_type=code, client_id, redirect_uri, state 필수) → 토큰 `https://nid.naver.com/oauth2.0/token`(grant_type, client_id, client_secret 필수, code, state) → 프로필 `GET https://openapi.naver.com/v1/nid/me`(Authorization: Bearer). "'code' 값을 이용한 API호출은 최초 1번만 수행할 수 있으며" | api.md 2·3절, devguide 3.4 | FR-013 |
| 동의 항목 | "네이버에서 제공받을 항목은 애플리케이션 API 설정 메뉴에서 선택할 수 있습니다." "필수 제공 항목은 사용자가 내 서비스를 사용함에 있어 반드시 제공 받아야 하는 정보로만 설정해야 하며". "추가 제공 항목은 사용자가 제공 여부를 선택할 수 있으며". 사용자가 필수 항목을 뺄 수 있는지는 **문서에 없음**(3.3.1 문장대로면 대비해야 한다) | devguide 3.3.4·3.3.5 | 이메일을 필수로 설정하되 빠진 응답에 대비 (FR-002) |
| 재동의 | `auth_type=reprompt`: "재동의 요청의 경우 'reprompt' 로 전송해야 함" (전에 거절한 항목을 다시 묻는다) | devguide 4.1.5 | "다시 동의하기" (US4-AC2) |
| 개발 중·검수 | "사전 검수를 통과하지 않아도 테스터, 관리자로 등록된 아이디는 네이버 로그인 이용이 가능하여 개발 테스트 진행에는 문제가 없지만". 모든 아이디에 열려면 사전 검수 필요. 멤버관리 탭에서 관리자·테스터 등록, 앱 등록자는 등록하지 않아도 됨. 검수: 내 애플리케이션 → "네이버 로그인 검수 상태" 탭 → 자료 첨부 → "검수 요청", 결과 2~3 영업일 메일, 반려 시 "재검수 요청". 테스트 아이디 개수 제한은 **문서에 없음** | verify.md 1·3절, devguide 3.1.4 | quickstart |
| 검수 기준 | "서비스 고유의 '별도 비밀번호'를 요구할 경우 사전 검수에서 반려됩니다". 고른 항목마다 실제 쓰임이 있어야 함("단순히 통계 목적으로 정보(성별, 연령대 등)를 수집하는 것은 활용 사례로 인정되지 않으므로"). 로고·앱 이름이 서비스를 나타내야 함. 같은 서비스 URL로 승인된 앱이 있으면 그 앱을 쓰라고 함 | verify.md 2.2·2.3·2.4·4.3 | 연동에 비밀번호 대신 코드 (FR-007), 받는 항목 최소 (FR-002) |
| state | "사이트 간 요청 위조(cross-site request forgery) 공격을 방지하기 위해 애플리케이션에서 생성한 상태 토큰값으로 URL 인코딩을 적용한 값을 사용". 길이·대조 규칙은 **문서에 없음**(예제는 세션에 저장) | api.md 3.1, devguide 3.4.2 | 010과 같이 서버가 만들고 대조 (FR-013) |
| Callback URL | "애플리케이션을 등록 시 입력한 Callback URL 값으로 URL 인코딩을 적용한 값". "등록정보와 일치하지 않는 환경에서 네이버 로그인을 시도하는 경우 ... 오류가 발생할 수 있습니다." 정확히 일치·여러 개·localhost·http 허용은 **문서에 없음** | api.md 3.1, devguide 3.4.1 | quickstart에서 개발자센터 화면으로 확인 |

### R1-1. 개발자센터에서 직접 확인한 것 (2026-12-13, 사용자 확인)

문서에 없던 항목을 moa 앱 등록 화면에서 확인했다.

| 항목 | 확인한 값 | 반영 |
|---|---|---|
| Callback URL | 최대 5개 등록. `http://localhost` 허용. 지금 등록 값 `http://localhost:3000/api/v1/auth/oauth/naver/callback` | quickstart 1-3. 로컬·dev·운영을 한 앱에 함께 둔다 |
| 서비스 URL | 1개뿐 | 서버 배포 때 운영 주소로 바꾼다 (quickstart "배포 메모") |
| 멤버관리 | 관리자 ID 최대 3개, 테스터 ID 최대 20개. 관리자는 테스터로 따로 등록하지 않아도 로그인된다 | quickstart 1-4 |
| 제공 정보 | "연락처 이메일 주소"만 필수. 나머지 항목은 고르지 않음. 이용자 식별자는 기본 제공 | spec FR-002 그대로 |
| 사용자가 동의 화면에서 필수 항목(이메일)을 뺄 수 있는지 | **아직 모름** | 구현 뒤 손 확인(quickstart 3-9). 코드는 이메일이 빠진 응답을 처리한다(spec US4) |

## R2. 네이버 이메일을 믿지 않는 이유와 고른 안 (2026-12-13 사용자 결정: A안)

- 위험: 네이버 연락처 이메일을 남의 주소로 적고 네이버로 먼저 가입하면 그 이메일을 점유한다. 진짜 주인이 그 이메일로 기본 가입하면 019 FR-025 강제 연동으로 주인의 아이디·비밀번호가 공격자 계정에 더해진다. 이미 가입된 이메일이면 그 이메일을 쓰는 다른 소셜 연결이 막힌다
- 지금 코드도 구글의 `email_verified`가 거짓이면 이메일을 쓰지 않는다(`SocialAccountService`, `SocialConnectService`의 `identity.emailVerified()` 검사). 네이버에는 이 값이 없다

| 안 | 내용 | 결과 |
|---|---|---|
| **A** | 처음 들어오는 네이버 식별자만 019 코드 메일로 소유 확인 | **고름** |
| B | `@naver.com`만 믿고 외부 메일은 코드 확인 | 연락처를 남의 `@naver.com`으로 확인 없이 바꿀 수 있는지 문서로 확인 못 함 |
| C | 네이버 이메일을 쓰지 않음(식별자로만, 점유·자동 연동 없음) | "연동도 구글과 같다" 목표와 어긋남 |

- A안에서 정한 것(spec Clarifications): 안내 상자는 코드를 맞힌 뒤에만(계정 유무 노출 막기), 연동에 비밀번호를 묻지 않음(검수 기준), 계정 관리 탭 연결은 코드 없이 하되 이메일을 점유하지 않음

## R3. 다른 스펙에서 "구글"로만 적힌 곳 (2026-12-13 grep, "디스코드"가 함께 없는 줄)

018·019·021의 spec.md 본문 규칙은 "소셜 계정"으로 적혀 있어 네이버에도 그대로 걸린다. 구글로만 적힌 곳은 아래뿐이다.

| 파일:줄 | 내용 | 고칠지 |
|---|---|---|
| `010-social-login/spec.md:27~40` | Clarifications 2026-11-16·17의 질문 ("구글 계정과 moa 회원을…", "구글이 인증한 이메일일 때만" 등) | 결정 기록이라 그대로 둔다. 본문 FR에 네이버를 더한다 |
| `010-social-login/spec.md` Edge Cases "지금 켜진 제공자만 줄이 보인다(지금은 구글)" | 계정 관리 탭 줄 | 네이버를 더한다 |
| `018-member-withdrawal/quickstart.md:8,18,24,53,57` | 확인 절차의 "구글 값", "구글 회원" | 네이버 줄을 더하거나 "소셜"로 |
| `021-member-suspension/quickstart.md:42` | "가짜 구글" | 테스트 설명이라 그대로 두어도 된다 |
| `002-admin-users/spec.md:67` (US3-AC5) | "구글로 가입한 회원", 로그인 방식 표시 | 네이버 예를 더한다 |

"구글, 디스코드"처럼 제공자를 나열한 곳(010 FR-001·FR-006, 019 FR-025 화면 이름, 이미 가입 안내 메일 문구)은 spec "다른 스펙 영향" 표에 있다.

## R4. 지금 코드에서 구글이 하드코딩된 곳 (plan 입력, 2026-12-13 기준 dev `814bd00`)

백엔드 (`backend/src/main/java/com/moa/...`)

| 위치 | 내용 |
|---|---|
| `common/security/oauth/SocialProvider.java` | enum에 `GOOGLE`만. 경로 값은 소문자 이름(`google`) |
| `common/security/oauth/GoogleOAuthClient.java` | 구글 OIDC + PKCE 전용 클라이언트. 네이버는 새 `OAuthProviderClient` 구현(토큰 + 프로필 조회) |
| `common/security/oauth/OAuthIdentity.java` | `emailVerified` 칸, 주석 "구글 sub". 네이버는 늘 거짓 → 지금 규칙이면 가입·연결이 막힌다. 022 흐름으로 갈라야 한다 |
| `common/security/oauth/OAuthProperties.java`, `resources/application.yaml:126-130` | 설정에 `google` 묶음만 (`GOOGLE_CLIENT_ID`·`GOOGLE_CLIENT_SECRET`·`GOOGLE_REDIRECT_URI`, 셋 중 하나라도 비면 끔) |
| `common/security/oauth/OAuthProviderRegistry.java`, `OAuthCookies.java` | 제공자 이름으로 찾음. enum에 더하면 따라온다 |
| `api/service/user/SocialAccountService.java:103`, `SocialConnectService.java:103` | `email == null || !identity.emailVerified()`면 막음. 네이버 가입(FR-003)·연결(FR-010) 규칙으로 갈라야 한다 |
| `api/application/v1/auth/SocialLoginApplication.java:151` | 경로 값으로 제공자 찾기 |
| `common/mail/AuthMailTemplates.java:27` | 이미 가입 안내 "소셜 계정(구글, 디스코드)으로…" |
| `controller/v1/auth/ApiOAuthController.java:77`, `response/OAuthProvidersResponse.java:9`, `SocialLinkPendingResponse.java:12`, `controller/v1/user/response/SocialAccountsResponse.java:19`, `SocialConnectStartResponse.java:8` | Swagger 예시 `google`/`GOOGLE` (동작 영향 없음) |
| `resources/db/migration/V10__social_login.sql:7-8` | COMMENT `'소셜 제공자 (GOOGLE, DISCORD)'`, `'제공자 계정 식별자 (구글 sub)'`. `provider` VARCHAR(20)이라 값은 들어간다. 연결 이메일 확인 여부 칸이 새로 필요(spec Key Entities) |
| `backend/.env.example:52-55` | 구글 변수와 콜백 경로 설명 |
| 콜백 경로 | `/api/v1/auth/oauth/{provider}/...`로 이미 일반화. enum에 더하면 `naver` 경로가 생긴다 |

프론트 (`frontend/`)

| 위치 | 내용 |
|---|---|
| `src/components/auth/social-buttons.tsx:16,21` | 순서 `["discord","google"]`, 구글 색 클래스(`bg-google` 등) |
| `src/components/account-management/social-accounts.tsx:28` | 계정 관리 탭 제공자 `["discord","google"]` |
| `src/types/user-admin.ts:8` | `SocialProvider = "GOOGLE"` (관리자 표시) |
| `src/types/social-accounts.ts:3`, `src/lib/sign-up-email.ts:11` | `"GOOGLE" \| "DISCORD"` |
| `src/app/(admin)/admin/users/user-social.tsx:21` | 드로어 로그인 방식 표시 |
| `messages/ko.json` 142 | 단추 문구 "Google로 계속하기" |
| `messages/ko.json` 220·282·290·897 | 제공자 이름 라벨 `"GOOGLE": "구글"` (사용자 관리, 계정 관리, 접속 이력 등. 키 위치는 plan에서 줄마다 확인) |
| `messages/ko.json` 1662·1689·1721 | 도움말 "Discord·Google", 쿠키 안내 |
| `src/types/oauth.ts:5` | 주석 예시 |
| `frontend/.env.local` | `NEXT_PUBLIC_GOOGLE_CLIENT_ID`(공개 값). 지금 코드에서 쓰는지 plan에서 확인 |

- 접속 이력의 로그인 방식 라벨은 `ko.json`의 제공자 이름 키를 쓰는 것으로 보인다. plan에서 확인한다
- 네이버 단추는 네이버 로그인 버튼 사용 가이드(색·로고)를 따라야 검수 기준(로고)을 넘는다. `020-ui-foundation` 토큰에 더한다

## R5. plan 결정의 근거 (2026-12-13)

- **Decision**: OAuth 2.0 인가 코드 + 프로필 조회. **Rationale**: 이메일은 프로필 조회로만 온다. id_token 확인(jwks, nonce)을 더해도 서버 간 토큰 교환(client_secret) + state 대조보다 얻는 것이 작고, `sub`와 프로필 `id`가 같은지 문서에 없다. **Alternatives**: OIDC(`/oauth2/authorize`, PKCE) — 식별자를 `sub`로 쓰면 프로필 `id`와 갈릴 위험
- **Decision**: 새 쓰임 `SOCIAL_EMAIL`. **Rationale**: 019 FR-007 "다른 쓰임에는 통하지 않는다". 발송 제한은 이메일 단위라 저절로 합쳐 센다. **Alternatives**: `SIGNUP` 재사용 — 019 가입 화면에서 받은 코드로 네이버 확인이 통하고, 가입 확인 메일 문구가 맞지 않는다
- **Decision**: 코드 발송은 화면 API. **Rationale**: 콜백은 화면 이동이라 B504·B505·A504를 오류 응답으로 줄 수 없고, 다시 받기와 같은 길이 된다. **Alternatives**: 콜백에서 보내고 오류를 쿼리로 — 오류 갈래가 둘로 갈린다
- **Decision**: 대기 상태는 서명 쿠키(`oauth_email` 새, `oauth_signup`·`oauth_link`에 `vid`). **Rationale**: 010·019가 서버 세션 없이 서명 쿠키를 쓴다. 확인 행(`tb_email_verification`)의 `consume`으로 한 번만 쓰게 한다. **Alternatives**: DB 대기 표 — 정리 작업이 늘고 010과 방식이 갈린다
- **Decision**: US1-AC8 이어 가기는 이메일 확인 화면의 GET에서. **Rationale**: 콜백은 사이트 간 이동이라 SameSite=Strict 쿠키(`oauth_signup`)가 실리지 않는다(010 research R6). **Alternatives**: `oauth_signup`을 Lax로 — 다른 사이트에서 가입 요청을 보낼 여지를 넓힌다
- **Decision**: 연결 행에 `email_verified`(V22), 이메일 NULL 허용. **Rationale**: 계정 관리 탭으로 연결한 네이버 이메일은 확인되지 않아 점유·주인 판단·알림 주소에 쓰면 안 된다(spec FR-010). **Alternatives**: 확인되지 않은 이메일은 아예 저장하지 않기 — 나중에 그 연결의 이메일을 확인할 근거(이 회원의 점유와 같음)를 잃고, 관리 화면에서 어떤 계정인지 알기 어렵다
- **Decision**: 연동 화면은 `/sign-in/link`에 CODE 갈래. **Rationale**: 대기·만료·떠나기·"처음부터 다시"가 010 US6과 같다. **Alternatives**: 새 페이지 — 같은 처리를 두 벌 둔다
