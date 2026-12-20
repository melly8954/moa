# Implementation Plan: 회원 정지 (member-suspension)

**Branch**: `feat/021-member-suspension` | **Date**: 2026-12-05 (2026-12-12 dev `bc9e40e`에 맞춤: 020 #173·#182, 018 탈퇴 확인 바꿈) | **Spec**: [spec.md](spec.md)

**Input**: `specs/021-member-suspension/spec.md` (D1~D10 2026-12-05 정함)

## Summary

관리자가 회원(`USER`)을 읽기 전용·접속 차단으로 1·3·7·30일 또는 영구 정지하고 푼다.

- 저장: 지금 걸린 정지(`tb_user_suspension`, 회원당 한 행)와 정지 이력(`tb_user_suspension_history`). 마이그레이션 `V20__member_suspension.sql` (research R1. `V19`는 020 `V19__ui_landing.sql`)
- 읽기 전용: 로그인한 회원의 쓰기 요청(GET·HEAD·OPTIONS 밖)을 MVC 인터셉터 하나가 기본으로 막고, 허용 목록(메서드+경로, 한 파일)만 통과시킨다. 새 API가 생기면 단위 테스트가 분류를 요구한다. STOMP는 SEND 프레임을 막는다 (R2·R3)
- 접속 차단: 018의 막힌 계정 장치(`AccountAccessChecker` → `AccountAccessFilter`, STOMP CONNECT 거절, `RealtimeSessions.closeAll`)에 "접속 차단 정지 중"을 더하고, 정지할 때 리프레시 토큰을 지운다. 로그인·소셜 콜백·019 연동은 비밀번호·제공자 확인 뒤 A405. 안내는 랜딩 로그인 판(020이 로그인 화면을 랜딩으로 합쳤다)에 보인다 (R4·R5)
- 탈퇴: 영구 정지면 지금 비밀번호·확인 문구(018, 2026-12-06)를 보기 전에 A407. 기간 정지는 018대로 (R13)
- 정지 띠: 사용자 셸(`UserShell`) 본문 맨 위 한 곳. 계정 화면(설정·알림·비밀번호)도 회원에게는 `AccountShell` → `UserShell`이라 함께 덮인다 (R11)
- 탈퇴 유예 가드: 시작할 때 `app.withdrawal.grace-days` < 30이면 뜨지 않는다 (R7)
- 관리자: 002 사용자 관리에 정지·해제·이력 API와 드로어 구역, 목록 상태·"정지 중" 조건. 메일 두 종(018 메일 부품). 005 실패 사유 "이용 정지" (R8·R9·R10)
- 파기: 018 `MemberPurge`가 두 테이블의 그 회원 행을 함께 지운다 (R1)

## Technical Context

**Language/Version**: Java 21 (Spring Boot 4.1.2, Hibernate 7), TypeScript (Next.js 16, next-intl)

**Primary Dependencies**: 키트 springboot(user-admin, rbac, websocket, login-history), 키트 web-next. moa 018 막힌 계정 장치·메일 부품, 019 로그인 실패 세기

**Storage**: MariaDB, Flyway (`V20`, research R1)

**Testing**: JUnit 5 + ArchUnit(`build`), `@Tag("db")` 인수 테스트(`dbTest`, CI만), vitest, Playwright

**Target Platform**: 웹 (관리 셸, 사용자 셸(계정 화면 포함), 랜딩 로그인 판·로그인 흐름 화면)

**Project Type**: 모노레포 웹 앱 (`backend/`, `frontend/`)

**Performance Goals**: 쓰기 요청마다 정지 확인 한 번(PK 조회). 인증된 요청마다 막힌 계정 확인은 지금처럼 한 번(조회 하나에 탈퇴·접속 차단을 함께 본다, R4)

**Constraints**: 계정 상태 노출 금지(비밀번호·제공자 확인 뒤에만 안내), 로그에 이메일 원문·사유·토큰 금지, 360px

**Scale/Scope**: 정지 이력은 회원당 수십 건 이하. 허용 목록 13개

## Constitution Check

| 원칙 | 확인 |
|---|---|
| I. 스펙이 먼저다 | 스펙에 없는 동작은 넣지 않는다. 계획에서 새로 정할 것은 "정해야 할 점" P1~P12로 물었고 2026-12-12 모두 추천안으로 정했다. P7·P12에 따라 spec 문구를, P10에 따라 020 spec 한 줄과 도움말 문구를 이 문서 PR에서 고쳤다 |
| II. AC마다 테스트 하나 | 33개 AC를 quickstart "AC와 테스트"에 하나씩 묶었다. 테스트 작업은 tasks 맨 끝 |
| III. 키트를 따른다 | 키트 파일(`UserService`, `UserPrincipalLoader`, 사용자 관리)은 더하기만 하고 공용 패치로 승인받는다 |
| IV. 제자리에서 고친다 | 010·018은 스펙 PR에서 고쳤다. privacy.md는 구현 PR에서 diff 먼저 (spec FR-019) |
| V. 테스트를 고쳐 통과시키지 않는다 | 기존 단언은 바꾸지 않는다. 기존 테스트가 정지 때문에 깨지면 멈추고 묻는다 |
| VI. 시크릿 | 다루지 않는다 |
| 목록 | 정지 이력: 업무 목록(드로어 안 쪽 번호, 5개씩, P8). 사용자 관리 목록은 002 그대로 |
| DB | `docs/db.md`: 1:1 테이블 PK(`user_id`), 이름·COMMENT·인덱스 규칙. 외래 키 없음 |

## Project Structure

### Documentation (this feature)

```text
specs/021-member-suspension/
├── spec.md
├── plan.md            # 이 파일
├── research.md        # R1~R13
├── data-model.md
├── quickstart.md      # 수동 확인, AC와 테스트
├── contracts/
│   ├── suspension-api.md
│   └── screens.md
└── tasks.md
```

### Source Code (repository root)

```text
backend/src/main/resources/db/migration/V20__member_suspension.sql          # 새
backend/src/main/java/com/moa/
├── api/entity/user/UserSuspension.java, UserSuspensionHistory.java,
│   SuspensionType.java, SuspensionPeriod.java, SuspensionEndType.java      # 새
├── api/repository/jpa/user/UserSuspension*Repository.java                   # 새
├── api/repository/reader|writer/user/UserSuspension*.java                   # 새
├── api/dto/user/SuspensionDto.java, SuspensionHistoryDto.java               # 새
├── api/service/user/UserSuspensionService.java                              # 새: 걸기·풀기·바꾸기·조회·이력
├── api/service/user/SuspensionNoticeService.java                            # 새: 메일 요청 (018 AdminDeletionNoticeService 모양)
├── api/service/user/SuspensionAccessChecker.java                            # 새: WriteAccessChecker 구현 (읽기 전용)
├── api/service/user/WithdrawnAccountChecker.java                            # 본인(018): 접속 차단도 막힌 계정
├── api/service/user/SuspensionStartupGuard.java                             # 새: 유예 ≥ 30일 (FR-015)
├── api/application/v1/user/UserSuspensionApplication.java                   # 새: 관리자 정지·해제·이력, 내 정지
├── api/controller/v1/admin/user/ApiAdminUserSuspensionController.java       # 새 [002 더하기]
├── api/controller/v1/user/ApiMySuspensionController.java                    # 새: GET /users/me/suspension
├── api/realtime/BlockedAccountStompInterceptor.java                         # 본인(018): SEND 막기
├── common/security/access/WriteAccessChecker.java, ReadOnlyWriteInterceptor.java,
│   ReadOnlyAllowList.java, ReadOnlyAccessConfig.java                        # 새 (common, 018 패키지)
└── (공용·키트·다른 담당은 아래 표)
frontend/src/
├── api/suspension.ts, types/suspension.ts                                   # 새
├── components/suspension/suspension-banner.tsx                              # 새: 정지 띠 (사용자 셸 본문 맨 위)
├── components/admin-users/suspension-section.tsx, suspend-dialog.tsx,
│   suspension-history.tsx                                                   # 새 [002 더하기]
└── (공용·다른 담당은 아래 표)
```

**Structure Decision**: 정지는 회원(user) 도메인에 둔다. `UserService.authenticate`(Service)가 같은 도메인의 정지 Reader를 읽을 수 있고(ArchitectureTest "자기 도메인"), Service가 Service를 부르지 않는다. 읽기 전용 인터셉터는 018의 `AccountAccessChecker`처럼 common에 인터페이스(`WriteAccessChecker`)를 두고 구현은 api에 둔다.

## 공용·키트·다른 담당 파일 (고치기 직전에 diff를 모아 `.review/021-shared.patch`로 보이고 멈춘다)

| 파일 | 담당 | 바꿀 것 | 이유 |
|---|---|---|---|
| `B/common/exception/ErrorCode.java` | 공용 | A405·A406·A407 더하기, A016 예약 주석 지우기 | R6 |
| `B/api/service/user/UserService.java` | 키트(user-admin) + moa | `authenticate`: 탈퇴 확인 다음에 접속 차단 정지면 A405 | R5 |
| `B/api/service/user/UserPrincipalLoader.java` | 키트 | 재발급에서 접속 차단 정지 회원 거르기 (P3) | R4 |
| `B/api/repository/reader/user/UserReader.java`, `UserRepository.java` | 키트 + moa(018) | 막힌 계정 조회에 접속 차단 정지를 함께 (조회 하나) | R4 |
| `B/api/controller/v1/admin/user/ApiAdminUserController.java`, `request/UserSearchRequest.java`, `response/UserAdminResponse.java` | 002(haily, 더하기 승인) | `suspended` 조건, 응답에 `suspension`, 삭제 설명에 A407 | R8 |
| `B/api/application/v1/user/UserAdminApplication.java`, `B/api/service/user/UserAdminService.java`, `B/api/repository/reader/user/UserAdminReader.java`(+QueryDSL), `B/api/dto/user/UserAdminRowDto.java` | 002(haily) + 018 | 조건·행에 정지, 영구 정지 삭제 막기(하나·한꺼번에) | R8, spec FR-013 |
| `B/common/mail/AuthMail.java`, `AuthMailTemplates.java`, 새 `SuspensionNotice.java` | 019(본인), common 패키지 | 메일 종류 둘과 문안 | R9 |
| `F/messages/ko.json` | 공용 | `suspension` 묶음, `errors.A405~A407`, 로그인 정지 안내(`signIn`·`signIn.oauthError.suspended`), `loginHistory.failure.A405`(005 haily), 사용자 관리 정지 문구. 020 도움말 "이용이 제한됐을 때" 본문(hyeonchang)은 P10에 따라 문서 PR에서 이미 고쳤다 | 더하기만 |
| `F/src/api/index.ts` | 공용 | `suspension`·`adminSuspension` 등록 두 줄 | |
| `F/src/components/shell/user-shell.tsx` | 020(hyeonchang) | `MoaShell`에 넘기는 자식 맨 앞에 `<SuspensionBanner />` 한 줄 (P9). `account-shell.tsx`는 회원에게 `UserShell`을 그려 고치지 않는다 | R11 |
| `F/src/components/auth/sign-in-form.tsx` | 020(hyeonchang. 019 로그인 폼을 랜딩으로 옮긴 파일) | A405 분기 하나: `until`·`supportEmail`로 정지 안내 (A404 분기와 같은 모양) | R5·R11 |
| `specs/020-ui-foundation/spec.md` | 020(hyeonchang) | P10: "이용이 제한된(밴) 회원은 로그인은 막지 않는다" 줄에 "접속 차단 정지는 로그인할 수 없고 운영 이메일로 문의한다(021)"를 붙였다 (문서 PR에서 고침, hyeonchang 리뷰) | P10 |
| `F/src/app/(admin)/admin/users/*`(드로어·목록·삭제 창) | 002(haily, 더하기 승인) | 상태 칸·조건, 드로어 정지 구역 자리, 삭제 창 A407 문구 | R8 |
| `docs/privacy.md` | 팀 문서 | 정지 이력 줄, 재가입 제한 기록 줄 "만들지 않음(021 D5)" | spec FR-019 |

본인 파일(018·019·010 담당 jeonggi4007)은 위 표에 없고 그대로 고친다: `WithdrawnAccountChecker`, `BlockedAccountStompInterceptor`, `RealtimeSessions`(바꿀 것 없음), `MemberWithdrawalService`(영구 정지 탈퇴 막기, R13), `MemberPurgeRepository`·`MemberPurgeWriter`(두 테이블 지우기), `LoginFailureService`(A405는 비밀번호를 맞힌 실패), `SocialLoginApplication`·`SocialAccountService`(콜백), `SocialLinkApplication`(019 연동), `AccountRecoveryApplication`(복구 뒤 접속 차단).
프론트 본인 파일: `components/auth/oauth-error-alert.tsx`(010, `oauthError=suspended`), `app/(public)/sign-in/link`(019 연동 A405·A406), `app/(public)/sign-in/recover`(018 복구 A405), `components/account-management/social-accounts.tsx`(010, 설정 계정 칸의 소셜 줄: 정지 중 "연결" 끔, A406 문구), `withdraw-section.tsx`·`withdraw-dialog.tsx`(018, 설정 맨 아래 탈퇴 칸: 영구 정지면 줄을 끄고 이유). 이 파일들은 020 #182에서 hyeonchang이 옮기거나 고쳤지만 담당은 그대로 010·018이다(020 spec "담당 확인" 줄). 설정 화면 틀(`app/(account)/settings/page.tsx`, `components/settings/*`)은 020 파일이고 021은 고치지 않는다.

## 담당자 알림 목록

- haily (002·005·012·017): 사용자 관리 정지 구역·목록·삭제 막기(더하기 승인 범위), 접속 이력 "이용 정지", 처리방침 문구, 읽기 전용 회원도 문의 가능
- hyeonchang (020): 사용자 셸 본문 맨 위 정지 띠 한 줄(P9), 랜딩 로그인 폼 A405 분기, 도움말 "이용이 제한됐을 때" 문구와 020 spec의 "밴 회원도 로그인" 줄(P10)
- 008 파티: 읽기 전용 회원의 파티 쓰기가 서버에서 막힌다(나가기·신청 취소만 허용). 파티 코드는 고치지 않는다

## 정해야 할 점 (계획에서 새로 생김, 2026-12-05. P5·P7·P9는 2026-12-12 dev에 맞춰 고침, P10~P12는 2026-12-12 새로. **2026-12-12 모두 추천안으로 정함**, P10은 팀 확인)

| # | 정할 것 | 결정 (추천안) | 버린 안 |
|---|---|---|---|
| P1 | 정지 저장 모양 | **정함(2026-12-12, 추천안).** **두 테이블**: 지금 걸린 정지 `tb_user_suspension`(PK `user_id`, 1:1)과 이력 `tb_user_suspension_history`. 키트 `tb_user`를 건드리지 않고, PK로 "회원당 하나"가 지켜진다. 확인은 PK 조회 하나 (R1) | (a) 이력 테이블 하나(지금 정지 = 끝나지 않은 최근 행) (b) `tb_user`에 칸 둘 + 이력 |
| P2 | 읽기 전용 쓰기 막기를 어디에 거나 | **정함(2026-12-12, 추천안).** **MVC `HandlerInterceptor` + 허용 목록 한 파일(메서드+경로)**. 다른 담당 컨트롤러를 고치지 않는다. 안전장치: 기본 막기라 새 API는 저절로 막히고, 단위 테스트가 사용자용 쓰기 API 전체를 "허용/막음" 목록과 맞춰 새 API·이름 바뀐 경로·남은 허용 줄을 실패로 알린다 (R2) | (a) 허용 API에 어노테이션 (008·017·007·키트 컨트롤러를 고친다) (b) 서블릿 필터(핸들러를 몰라 경로 문자열만 본다) |
| P3 | 접속 차단 회원의 토큰 재발급 | **정함(2026-12-12, 추천안).** **키트 `UserPrincipalLoader`에서 접속 차단 정지 회원을 거른다(한 줄)**. 정지 때 리프레시 토큰을 지우지만, 같은 순간 재발급이 겹치면 새 토큰이 남을 수 있다 (R4) | (a) 토큰 지우기만 (키트를 안 고친다, 겹치는 순간은 `AccountAccessFilter`가 막지만 재발급 쿠키는 남는다) |
| P4 | 오류 코드 | **정함(2026-12-12, 추천안).** **A405** `ACCOUNT_SUSPENDED`(401, 접속 차단 로그인, details `until`·`supportEmail`), **A406** `ACCOUNT_READ_ONLY`(403, 읽기 전용 쓰기·연결·연동, details `until`), **A407** `SUSPENSION_PERMANENT`(409, 영구 정지의 탈퇴·관리자 삭제). A4xx는 018 계정 상태 묶음이고 A405부터 비었다. A016(재가입 제한 예약)은 D5로 쓰지 않아 주석을 지운다 (R6) | 정지를 새 묶음(A6xx)으로 |
| P5 | 접속 차단 안내의 자리와 소셜 콜백 값 | **정함(2026-12-12, 추천안).** **따로 안내 화면을 두지 않는다.** 아이디·비밀번호는 랜딩 로그인 판의 폼 위 오류(A404와 같은 자리). 소셜은 콜백이 **`/sign-in?oauthError=suspended&suspendedUntil=<ISO>`**(영구면 `suspendedUntil` 없음)로 보내고, `/sign-in`이 같은 쿼리로 `/`(랜딩)에 넘겨 `OAuthErrorAlert`가 보인다. 기존 `oauthError`·`withdrawnUntil`과 같은 길이라 백엔드 `SIGN_IN_PATH`를 그대로 쓴다. 운영 이메일은 기존 `GET /api/v1/auth/support-contact`. 연동·복구 화면은 그 화면 안에 같은 문구 (R5) | (a) 콜백이 바로 `/?oauthError=…` (b) 정지 안내 전용 화면 `/sign-in/suspended` (c) 한 번 쓰는 서명 쿠키 |
| P6 | 읽기 전용 회원의 019 연동(소셜 처음 로그인 → 비밀번호) | **정함(2026-12-12, 추천안).** **비밀번호를 맞혀도 연결하지 않고 로그인도 하지 않는다. A406 "정지 중에는 소셜 계정을 연결할 수 없어요. 아이디·비밀번호로 로그인해 주세요."** 실패 횟수는 맞힌 것으로 지운다 (R5, spec D3) | 연결만 건너뛰고 로그인시킨다 |
| P7 | 화면의 막히는 단추 (spec US2-AC4) | **정함(2026-12-12, 추천안).** **각 기능 화면을 고치지 않는다.** 정지 띠 + 서버 A406을 오류 문구(`errors.A406`)로 보인다. 본인 화면만 미리 끈다: 설정 계정 칸의 010 소셜 "연결" 단추(정지 중), 설정 맨 아래 018 탈퇴 줄(영구 정지). spec US2-AC4의 "요청이 보내지지 않는다"를 "서버가 막아 아무것도 바뀌지 않고 정지 안내가 보인다"로 고친다 | (a) 프론트 `http`(키트)가 허용 목록을 복제해 요청 전에 막는다 (b) 화면마다 단추를 끈다(008 등 다른 담당) |
| P8 | 정지 이력 목록 | **정함(2026-12-12, 추천안).** **드로어 안 업무 목록, 5개씩, 쪽 번호**(최근 것부터). 주소에는 두지 않는다(드로어 상태) | 전체를 보이는 구성 목록 |
| P9 | 정지 띠 자리 | **정함(2026-12-12, 추천안).** **`UserShell`이 `MoaShell`에 넘기는 자식 맨 앞 한 줄**(020 `user-shell.tsx` 한 파일, hyeonchang에게 diff). 본문(`<main>`) 맨 위 문서 흐름 안이라 본문을 가리지 않고 본문 열 폭(넓은 화면은 넓은 폭)을 따른다. `(user)`·홈(`/`)·계정 화면(`AccountShell` → `UserShell`)이 한 곳으로 덮인다. 랜딩·`(public)`·`(legal)`에는 없다(읽기 전용 회원은 로그인 상태라 셸 화면을 본다) | (a) `MoaShell`에 띠 자리(prop)를 더해 본문 열 맨 위, 머리 줄 위(020 셸 틀 파일 둘을 고친다) (b) 각 레이아웃(`(user)`·`(account)`·홈)에 |
| P10 | 020 결정 "이용이 제한된(밴) 회원은 로그인은 막지 않고 기능에 제한을 건다. 고객센터는 늘 쓸 수 있다"(2026-12-06, 020 spec Q, 도움말 "이용이 제한됐을 때" 문구)가 021 접속 차단(로그인하면 안내만, 2026-12-05 D1)과 부딪힌다 | **정함(2026-12-12, 추천안).** **021 접속 차단을 그대로 둔다.** 020 줄도 "범위와 화면은 제재 기능 스펙이 정한다"고 넘겼다. 읽기 전용 정지는 020 문장 그대로다(로그인됨, 문의 쓰기는 허용 목록). 020 spec 그 줄에 "접속 차단 정지는 로그인할 수 없고 운영 이메일로 문의한다(021)"를 붙이고, 도움말 본문을 두 종류로 고친다. 이 문서 PR에서 고치고 hyeonchang에게 리뷰를 받는다. 설정 고객센터 설명 "이용이 제한된 계정도 고객센터는 쓸 수 있어요"는 설정을 보는 회원이 늘 로그인 상태라 그대로 맞다 | (a) 접속 차단을 없애고 읽기 전용 하나로 (b) 020 문구는 hyeonchang이 따로 고친다(이 PR은 알림만) |
| P11 | 영구 정지 탈퇴 막기와 018 새 확인(지금 비밀번호 + "탈퇴하겠습니다", 2026-12-06)의 순서 | **정함(2026-12-12, 추천안).** **이미 탈퇴함 확인 다음, 확인 문구·비밀번호 비교 전에 A407.** 영구 정지면 입력과 관계없이 안 되는 요청이라 비밀번호를 비교하지 않는다. 화면은 탈퇴 줄을 꺼 창을 열지 않는다. 테스트(US4-AC1)는 맞는 비밀번호·문구를 보내 순서에 기대지 않는다 (R13) | 입력 확인(V001) 뒤에 A407 (틀린 입력은 V001이 먼저) |
| P12 | spec 문구가 dev 화면과 어긋남 | **정함(2026-12-12, 추천안).** **이 문서 PR에서 spec을 제자리에서 고친다**(동작은 그대로): US4-AC1 "계정 관리 탭에서 탈퇴한다" → "설정 화면 탈퇴 칸에서", US5-AC3 "계정 관리 탭에서 연결한다" → "설정 화면 계정 칸에서", US3-AC4 "로그인 화면으로 간다" → "랜딩으로 간다", 범위 줄의 020 담당 "사용자 셸 위 정지 띠의 자리" → "사용자 셸 본문 맨 위 띠 한 줄, 랜딩 로그인 폼 A405, 도움말 문구(P10)" | 구현 PR에서 고친다 |

## Complexity Tracking

| 늘어난 것 | 왜 필요한가 | 더 단순한 안을 버린 이유 |
|---|---|---|
| 테이블 둘 (P1) | 지금 정지는 회원당 하나여야 하고, 이력은 쌓인다 | 하나로 두면 "하나뿐"을 잠금과 쿼리로만 지킨다 |
| 허용 목록 단위 테스트 (P2) | 기본 막기만으로는 허용해야 할 새 API가 조용히 막힌다 | 어노테이션은 다른 담당 파일을 고친다 |
