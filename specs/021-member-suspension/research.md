# Research: 회원 정지 (member-suspension)

정한 것과 이유. P는 plan "정해야 할 점"이다. 2026-12-12 P1~P12를 모두 추천안으로 정했고, 여기에 그대로 적었다.

## R1. 정지를 어디에 두는가 (FR-001~FR-005·FR-017, P1)

- **결정**: 두 테이블. 마이그레이션 `V20__member_suspension.sql` (dev `bc9e40e` 마지막은 020 #182의 `V19__ui_landing.sql`. 2026-12-12 `scripts/check-migration-numbers.sh` 통과. 원격 브랜치 중 dev보다 큰 번호는 없다: `docs/020-redesign`은 `V19__ui_landing`, `feat/019-basic-signup`은 `V17`. 구현 첫 작업에서 다시 본다)
  - `tb_user_suspension`: 지금 걸린 정지. PK `user_id`(1:1, `docs/db.md` "키"). 걸면 넣거나 덮고, 관리자가 풀면 지운다
  - `tb_user_suspension_history`: 정지마다 한 행. 끝난 방법(`RELEASED`·`REPLACED`)과 끝낸 관리자·시각
- **지금 정지인가**: `tb_user_suspension` 행이 있고 `ends_at`이 없거나(영구) 지금보다 뒤. 끝 시각이 지난 행은 남아 있어도 정지가 아니다(FR-004, 시각 비교). 다음 정지·해제 때 덮이거나 지워진다. 따로 정리 작업을 두지 않는다 (spec D7)
- **저절로 끝남**: 이력 행에 `end_type`이 없고 `ends_at`이 지났으면 "저절로 끝남"으로 보인다(읽을 때 계산)
- **동시**: 걸기·풀기·바꾸기는 회원 행을 잠근다(`UserReader.findForUpdateIncludingWithdrawn`, 018이 만든 것). 탈퇴·관리자 삭제·파기와도 같은 잠금이다
- **파기** (018 `MemberPurge`): `MemberPurgeRepository`에 두 테이블의 `user_id` 행 지우기를 더한다. 사유가 개인정보라 회원 파기 한 건에 든다(013 대상 종류 그대로 "회원", spec D8)
- 버린 안: 이력 하나(지금 정지를 매번 "끝나지 않은 최근 행"으로 찾고, 하나뿐을 잠금으로만 지킨다), `tb_user` 칸(키트 테이블·엔터티를 고친다)

## R2. 읽기 전용: 쓰기를 기본으로 막는다 (FR-006~FR-008, P2)

- **결정**: Spring MVC `HandlerInterceptor`(`ReadOnlyWriteInterceptor`, common/security/access)
  - 대상: 로그인한 요청(`AuthPrincipal` 있음)이고 메서드가 GET·HEAD·OPTIONS가 아니며, 경로가 `/api/v1/admin/**`가 아닌 것. 관리자 계정은 정지되지 않으므로 관리 API는 보지 않는다
  - 허용 목록(`ReadOnlyAllowList`, 메서드 + Spring 경로 패턴)에 맞으면 통과. 아니면 `WriteAccessChecker.requireWritable(userId)`를 부른다. 구현(`SuspensionAccessChecker`, Service)이 읽기 전용 정지 중이면 A406(details `until`)을 던진다. 예외는 기존 `@RestControllerAdvice`가 답한다
  - 확인은 쓰기 요청에만, PK 조회 하나다. 로그인하지 않은 요청(가입·로그인·재발급 등)은 보지 않는다
  - 등록: 새 `ReadOnlyAccessConfig`(`WebMvcConfigurer`). 키트·다른 담당 파일을 고치지 않는다
- **허용 목록** (spec FR-008, D2. 경로는 2026-12-05 dev 기준, 2026-12-12 dev `bc9e40e`에서 다시 봐 그대로다. 020 #173·#182는 사용자용 쓰기 API를 더하지 않았다. 화면 모드는 브라우저에만 둔다)

  | 메서드 | 경로 | 기능 |
  |---|---|---|
  | POST | `/api/v1/auth/logout` | 로그아웃 |
  | POST | `/api/v1/auth/token/refresh` | 재발급 (보통 로그인 정보 없이 온다) |
  | PUT | `/api/v1/users/me/password` | 비밀번호 바꾸기 |
  | PUT | `/api/v1/notifications/{id}/read`, `/api/v1/notifications/read-all` | 알림 읽음 |
  | POST, DELETE | `/api/v1/notifications/push-subscriptions` | 푸시 구독 |
  | PUT | `/api/v1/notices/seen` | 공지 확인 |
  | POST | `/api/v1/inquiries` | 문의 쓰기 |
  | DELETE | `/api/v1/inquiries/{id}` | 내 문의 지우기 |
  | POST | `/api/v1/users/me/withdrawal` | 탈퇴 (지금 비밀번호·확인 문구, 018 2026-12-06. 영구 정지면 서비스가 A407, R13) |
  | DELETE | `/api/v1/users/me/social-accounts/{provider}` | 소셜 연결 해제 |
  | DELETE | `/api/v1/parties/{id}/members/me` | 파티 나가기 |
  | DELETE | `/api/v1/parties/{id}/join-requests/me` | 내 참가 신청 취소 |

- **빠지지 않게 하는 장치** (테스트 `ReadOnlyAllowListTest`, 단위·`build`에서 돈다)
  1. 리플렉션으로 `com.moa.api.controller.v1`(admin 밖)의 모든 `@*Mapping` 중 쓰기 메서드를 "메서드 경로" 글로 모은다
  2. 테스트 안의 분류표(허용/막음)와 **같아야** 통과한다. 새 쓰기 API가 생기거나 경로가 바뀌면 실패하고, 메시지가 "spec 021 FR-008에서 허용인지 정하고 분류표에 넣으라"고 알린다
  3. 허용 목록의 모든 줄이 실제 API 하나 이상과 맞는지 본다(남은 줄, 오타)
  4. `@MessageMapping`이 하나라도 생기면 실패한다(R3을 다시 보라는 뜻)
- 기본이 막기라, 분류를 잊어도 새 API는 막힌 쪽으로 틀린다(정지 회원만 영향). 테스트는 그것을 사람이 알아채게 한다
- 버린 안: 허용 API에 `@AllowedWhileReadOnly`(008·017·007·키트 컨트롤러를 고친다), 서블릿 필터(핸들러 정보 없이 경로 문자열만 맞춘다)

## R3. 실시간(STOMP) 쓰기 (spec Edge "실시간 연결")

- 지금 `@MessageMapping`이 없다(앱 목적지 `/app`은 비었다). 파티 메시지는 REST POST로 보내 R2가 막는다
- **결정**: 018 `BlockedAccountStompInterceptor`(본인)가 SEND 프레임도 본다. 보낸 회원이 읽기 전용 정지면 `MessageDeliveryException("A406")`. SUBSCRIBE(받기)는 그대로 된다
- R2 테스트 4가 `@MessageMapping`이 생기는 순간을 알린다

## R4. 접속 차단: 기존 세션 끊기 (FR-011, US3-AC4, P3)

- 018 장치를 그대로 쓴다: `AccountAccessChecker.isBlocked`가 참이면 `AccountAccessFilter`가 요청을 로그인하지 않은 것으로(A002) 본다. 프론트가 재발급(A003)을 거쳐 랜딩(`/?next=<주소>`, 020 FR-025 `AuthGate`)으로 간다. STOMP CONNECT도 같은 확인으로 거절된다
- **바꿀 것**: `WithdrawnAccountChecker.isBlocked`(본인)가 "탈퇴" 또는 "접속 차단 정지 중"을 본다. 요청마다 쿼리를 하나로 두려고 `UserReader`(키트+018)에 두 조건을 함께 보는 메서드를 더한다 (공용 표)
- 걸 때(Application, 커밋 뒤): `authTokenService.revokeAll(userId)`(커밋 전, 같은 트랜잭션), `realtimeSessions.closeAll(userId)`(커밋 뒤). 018 탈퇴와 같다
- **재발급** (P3): 키트 `UserPrincipalLoader.load`가 접속 차단 정지 회원을 걸러 A003. 정지 트랜잭션과 겹친 재발급이 새 쿠키를 남겨도 다음 재발급이 막힌다
- 읽기 전용은 세션을 끊지 않는다 (FR-006)

## R5. 접속 차단: 로그인 안내 자리 (FR-011, D3, P5·P6)

| 자리 | 파일 | 순서·동작 |
|---|---|---|
| 아이디·비밀번호 | `UserService.authenticate` (키트) | 비밀번호 비교 → 관리자 삭제(A404) → 잠금(A007, D1 먼저) → 탈퇴(A401·A402) → **접속 차단 정지면 A405**(details `until`·`supportEmail`, 실패 이력 A405) |
| 로그인 실패 세기 | `LoginFailureService.PASSWORD_MATCHED` (019 본인) | A405를 더한다(비밀번호를 맞힌 실패라 기록을 지운다) |
| 소셜 콜백 | `SocialLoginApplication.logIn`·`SocialAccountService.findLinkedUser` (010 본인) | 잠금 → 탈퇴 → **접속 차단 정지면** 실패 이력 A405, `SIGN_IN_PATH` + `?oauthError=suspended&suspendedUntil=…`(P5). 프론트 `/sign-in`이 같은 쿼리로 랜딩 `/`에 넘긴다(020) |
| 019 연동 | `SocialLinkApplication.link` (010 본인) | 비밀번호를 맞힌 뒤, 연결 전에 정지를 본다. 접속 차단 → A405, 읽기 전용 → A406(연결·로그인 없음, P6). 실패 기록은 지운다 |
| 010 연결(설정 화면 계정 칸, 020 FR-026) | 서버는 바꿀 것 없음 | 시작 `POST /users/me/social-accounts/{provider}/link`·마침 `POST …/{provider}/complete`가 허용 목록 밖이라 R2가 A406으로 막는다. 제공자에서 돌아오는 곳은 `/settings`(`SocialLoginApplication.MANAGE_PATH`)이고, 정지 전에 시작해 정지 뒤 돌아온 경우 마침 POST가 A406이다. 화면(`social-accounts.tsx` 오류 문구 고르기)에 A406을 더한다. 접속 차단은 세션이 없다 |
| 018 복구 | `AccountRecoveryApplication` (018 본인) | 복구를 마친 뒤 접속 차단 정지면 토큰 대신 A405 (US4-AC3) |
| 비밀번호 재설정 | 바꿀 것 없음 | 재설정은 되고, 로그인하면 정지 안내 (spec Edge) |
| 화면 자리 | 랜딩 로그인 판(020 `sign-in-form.tsx`, `oauth-error-alert.tsx`), 연동 `/sign-in/link`, 복구 `/sign-in/recover` | 따로 안내 화면을 두지 않는다(P5). 아이디·비밀번호 A405는 폼 위 오류(A404와 같은 자리), 소셜은 `OAuthErrorAlert`의 `suspended` |

- 안내의 `until`은 ISO 시각(영구면 없음). 화면이 한국 시각으로 보인다. 사유는 보이지 않는다 (D9)

## R6. 오류 코드 (P4)

| 코드 | 이름 | HTTP | 쓰는 곳 | details |
|---|---|---|---|---|
| A405 | `ACCOUNT_SUSPENDED` | 401 | 접속 차단 로그인·연동·복구 | `until`(영구면 없음), `supportEmail`(설정 있으면) |
| A406 | `ACCOUNT_READ_ONLY` | 403 | 읽기 전용 쓰기, 019 연동, STOMP SEND | `until` |
| A407 | `SUSPENSION_PERMANENT` | 409 | 영구 정지의 탈퇴, 관리자 삭제(하나·한꺼번에) | 한꺼번에면 `ids` |

- 관리자 정지 API의 입력 오류는 V001, 정지할 수 없는 계정(관리자 계정·시스템·탈퇴 유예·관리자가 지움)은 B001, 없는 회원 R001, 해제할 정지가 없으면 B001
- 구현 첫 작업에서 A405~A407이 비었는지 다시 본다

## R7. 탈퇴 유예 가드 (FR-015, US5-AC5)

- `SuspensionPeriod`(enum: `DAYS_1`, `DAYS_3`, `DAYS_7`, `DAYS_30`, `PERMANENT`)에 가장 긴 기간(30일)을 둔다
- 새 `SuspensionStartupGuard`(`@Component`, 생성자에서 확인)가 `WithdrawalProperties.graceDays() < SuspensionPeriod.longestTermDays()`면 `IllegalStateException`(메시지: 유예가 가장 긴 기간 정지보다 짧다, spec 021 FR-014). 앱이 뜨지 않는다
- 테스트: `ApplicationContextRunner`로 29일은 실패, 30일은 성공 (단위)

## R8. 관리자 화면·API (FR-001~FR-003·FR-013·FR-017, D10, 002 더하기만)

- 새 컨트롤러 `ApiAdminUserSuspensionController` (`/api/v1/admin/users/{id}/suspension…`, 권한은 002와 같은 `UserPermissions.MANAGE`). contracts/suspension-api.md
- 002 파일에 더하는 것(공용 표): 목록 조건 `suspended`, 행 응답 `suspension {type, endsAt}`(지금 정지일 때만), 삭제(하나·한꺼번에)에서 영구 정지면 A407. 기존 동작·응답 칸은 그대로
- 메일 미리 보기: 018 `AdminDeletionNoticeService.channelOf`와 같은 값(`noticeChannel`)을 정지 창도 쓴다(하나 조회 응답에 이미 있다)
- 화면은 contracts/screens.md

## R9. 메일 (FR-012)

- 018 모양을 따른다: Service가 받는 주소를 골라 `AccountNoticeRequested`류 이벤트를 남기고, 커밋 뒤 리스너가 보낸다. 실패는 메일 종류와 예외 이름만 로그
- 새 `SuspensionNoticeService`(받는 주소 순서는 018 `AdminDeletionNoticeService`와 같다. Service가 Service를 부르지 않으므로 주소 고르기는 두 Reader로 같은 순서를 다시 쓴다)
- `AuthMail`에 `ACCOUNT_SUSPENDED`, `ACCOUNT_SUSPENSION_RELEASED`, 값은 새 `SuspensionNotice(type, startedAt, endsAt, reason, supportAddress)`(`toString`은 사유·주소를 숨긴다)
- 저절로 끝날 때는 보내지 않는다 (D7). 바꾸기(D6)는 새 정지 메일 한 통

## R10. 접속 이력 문구 (005)

- 실패 코드 A405가 남는다. `ko.json` `loginHistory.failure.A405` = "이용 정지" (005 haily, ko.json 더하기)

## R11. 사용자 화면 (FR-010, P7·P9)

- 새 `GET /api/v1/users/me/suspension`: 정지 중이면 `{type, endsAt, reason, supportEmail}`, 아니면 204. 키트 `/users/me` 응답은 바꾸지 않는다
- 자리 (P9, 2026-12-12 dev): 020 사용자 셸은 `UserShell` → `MoaShell`(메뉴 띠 + 본문 열)이다. 계정 화면(`(account)`: 설정·알림·비밀번호)의 `AccountShell`도 회원에게는 `UserShell`을 그리고, 로그인한 회원의 홈(`/`)도 `UserFrame` → `UserShell`이다. 그래서 `UserShell`이 `MoaShell`에 넘기는 자식 맨 앞 한 줄이면 회원이 보는 셸 화면이 모두 덮인다. 랜딩·`(public)`·`(legal)`은 셸이 없고 띠도 없다
- `SuspensionBanner`: 본문(`<main>`) 맨 위 한 줄. 문서 흐름 안이라 메뉴 띠·아래 탭 줄·본문을 가리지 않는다. 읽기 전용이면 "읽기 전용으로 이용이 정지됐어요 ({끝 시각}까지 | 해제될 때까지)"와 "자세히"(사유·운영 이메일을 펼침). 360px에서 줄바꿈하고 넘치지 않는다
- A406을 받으면 오류 문구(`errors.A406`)를 보이고 정지 조회를 다시 읽는다(띠가 바로 생긴다)
- 본인 화면: 설정 계정 칸의 010 소셜 "연결" 단추(정지 중)와 설정 맨 아래 018 탈퇴 줄(영구면 줄을 끄고 설명을 이유 문구로)만 미리 끈다 (P7). 둘 다 `useSuspension()`(내 정지 조회)을 읽는다. 설정 화면 틀(`settings/page.tsx`, `components/settings/*`, 020)은 고치지 않는다
- 랜딩 로그인 판: A405(`sign-in-form.tsx`, 020 파일이라 [공용])와 `oauthError=suspended`(`oauth-error-alert.tsx`, 010 본인)를 "이용이 정지된 계정이에요. {끝 시각}까지(영구: 해제될 때까지). 문의: {운영 이메일}"로
- 020 결정과의 관계 (P10): 020은 "이용이 제한된 회원도 로그인은 되고 기능만 막는다, 고객센터는 늘 쓴다"(2026-12-06)고 적었고 도움말 문구도 그렇다. 읽기 전용 정지는 그대로 맞는다(문의 쓰기·지우기가 허용 목록). 접속 차단 정지는 로그인이 안 되므로 020 spec 그 줄과 도움말 본문을 고친다(contracts/screens.md "도움말 문구")

## R12. 테스트 (원칙 II)

- AC마다 하나, 이름에 AC 번호. 표는 quickstart "AC와 테스트"
- API 인수 테스트(`@Tag("db")`)는 CI에서 돈다. 로컬은 `build`(단위·ArchUnit·R2·R7 테스트)와 프론트 `check`
- 시계: 끝 시각이 지난 경우(US1-AC6 등)는 DB의 `ends_at`을 과거로 바꿔 본다(서버 시계를 바꾸지 않는다)
- 기존 테스트의 단언은 바꾸지 않는다. 정지 때문에 깨지면 멈추고 묻는다
- 탈퇴 테스트(US4)는 018 새 요청 모양(`password`·`confirmation`)으로 보낸다. 시험 회원은 비밀번호가 있는 계정이라 지금 비밀번호와 "탈퇴하겠습니다"를 함께 넣는다. 영구 정지(US4-AC1)도 맞는 값을 보내 A407이 입력 확인 순서에 기대지 않게 한다
- 화면 테스트는 020 화면 기준이다: 정지 띠는 사용자 셸 본문 맨 위, 탈퇴·소셜 연결은 `/settings`, 로그인 안내는 랜딩(`/`)

## R13. 탈퇴와 정지 (FR-013, US4, P11)

- 018 탈퇴 확인이 2026-12-06에 바뀌었다: 요청 `{ password, confirmation }`, 비밀번호가 있는 계정은 지금 비밀번호, 모두 확인 문구 "탈퇴하겠습니다". 틀리면 V001(칸 `password`·`confirmation`). 자리는 설정 화면 맨 아래 탈퇴 칸이다(020 FR-026)
- **영구 정지**: `MemberWithdrawalService.withdraw`(018 본인)에서 회원 행을 잠그고 "이미 탈퇴함"(처음 시각으로 200)을 본 다음, 확인 문구·비밀번호를 비교하기 **전에** 영구 정지면 A407 (P11). 정지 Reader는 같은 회원 도메인이라 Service에서 읽을 수 있다(Service→Service 아님). 화면은 탈퇴 줄을 꺼 창을 열지 않는다
- **기간 정지**: 018대로 비밀번호·문구를 맞히면 탈퇴된다. 정지 테이블은 건드리지 않는다(복구하면 끝 시각 그대로)
- 접속 차단 회원은 세션이 없어 탈퇴 API에 오지 못한다. 복구(US4-AC3)는 R5 표
- 관리자 계정(A201, `memberActivityPolicy`)은 정지되지 않으므로 순서에 상관없다
