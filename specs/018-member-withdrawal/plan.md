# Implementation Plan: 회원 탈퇴 (member-withdrawal)

**Branch**: `feat/018-member-withdrawal` | **Date**: 2026-11-25 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/018-member-withdrawal/spec.md`

## Summary

회원이 마이페이지 "계정 관리" 탭에서 닉네임을 입력해 탈퇴하고, 30일 안에 다시 로그인해 복구하며, 30일이 지나면 매일 도는 정리가 `docs/privacy.md`대로 파기한다.
탈퇴 상태는 `tb_user.withdrawn_at`에 두고 **유예 중에는 `deleted_at`을 쓰지 않는다**. 그래서 로그인 아이디·이메일·소셜 계정이 지금의 유니크와 행으로 저절로 붙잡히고 관리자 코드를 고치지 않는다 ([research.md](./research.md) R1).
유예 중인 회원은 `User`의 기본 조회 조건에서 숨긴다. 로그인·복구·파기만 예외로 읽는다 (R8). `docs/privacy.md`의 "그 목적 말고는 쓰지 않는다"를 공통 지점 한 곳에서 지킨다.
"다음 요청부터 인증 거부"는 JWT 필터 뒤에 요청마다 PK 조회 한 번을 하는 필터로 한다. 키트 코드는 고치지 않는다 (R2).
복구는 본인 확인에 성공한 자리에서만 주는 10분짜리 서명 쿠키로 한다 (R5). 파기는 회원마다 한 트랜잭션으로 하고 `PersonalDataPurgedEvent`를 낸다. 관리자가 지운 지 30일이 지난 회원도 같은 정리가 파기한다 (R6, FR-019).

**2026-12-05 더함 (US5)**: 관리자가 지울 때 사유를 `tb_user.deleted_reason`에 남기고(R14), 저장된 뒤 019 메일 길로 회원 이메일 → 소셜 이메일에 알린다(R15). 운영 이메일은 새 설정 `app.mail.support-address`(R16). 지운 지 30일 안이면 관리자가 "삭제된 계정" 보기에서 복구한다(R17). 지운 계정으로 본인 확인에 성공하면 A404 "관리자가 삭제한 계정" 안내다(R18). 002 화면·API에는 더하기만 한다(haily 승인).

## Technical Context

**Language/Version**: Java 21 (Spring Boot 4.1.2), TypeScript 5 (Next 16.3)

**Primary Dependencies**: 기존 Spring Security·jjwt·Spring Data JPA·Flyway, 키트 websocket. 새 의존성 없음

**Storage**: MariaDB. `tb_user`에 칸 둘과 인덱스 둘, `tb_purge_log.target` COMMENT (`V<다음 번호>__member_withdrawal.sql`, 번호는 PR 직전). 새 테이블 없음

**Testing**: 인수 테스트 3개 클래스(`@Tag("db")`), 백엔드 단위, 프론트 단위, e2e 핵심 흐름 2개. `User` 조건을 바꾼 뒤 `build`와 `dbTest` 전체를 로컬에서 돌린다 (사용자 지시)

**Target Platform**: 웹 (사용자 셸, 공개 로그인 화면)

**Project Type**: 웹 서비스 (모노레포 `backend/`, `frontend/`)

**Performance Goals**: 인증된 요청마다 PK 조회 1회 추가. 파기 정리는 인덱스로 대상만 읽는다

**Constraints**: 키트 코드를 고치지 않는다 (원칙 III). 관리자 기능(002) 코드는 US5를 더하는 것 말고는 고치지 않는다 (FR-019, 2026-12-05 정정). Service는 자기 도메인만, 트랜잭션은 Application만 (`ArchitectureTest`). 로그에 이메일 원문·비밀번호·토큰·소셜 식별자 금지 (FR-020). 유예 뒤 5일 안 파기

**Scale/Scope**: API 3개 추가(탈퇴 1, 복구 2), 기존 API 2개의 응답이 늘어남(로그인, 소셜 콜백), 화면 2개 추가와 3개 변경, AC 48개. 2026-12-05 US5: API 2개 추가(관리자 복구, 운영 이메일), 기존 API 5개 변경(지우기, 한꺼번에 지우기, 목록, 하나, 로그인·콜백), 메일 2종, 마이그레이션 1개(`V18`), AC 13개

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| 원칙 | 판정 | 근거 |
|---|---|---|
| I. 스펙이 먼저다 | 통과 | spec에 미결 표시가 없다. plan이 정하는 것은 spec이 맡긴 방법뿐이다(인증 거부, 붙잡기, 파기 전 5일의 문구) |
| II. AC마다 테스트 하나 | 통과 | AC 48개의 대응을 quickstart와 tasks에 둔다. US1-AC7은 보이는 화면이 아직 없어 규칙의 단위 테스트다 |
| III. 키트를 따른다 | 통과 | `SecurityConfig`·JWT 필터·토큰·웹소켓 설정을 고치지 않고 키트의 확장점(`HttpSecurityCustomizer`, 추가 `WebSocketMessageBrokerConfigurer`)을 쓴다. 골격 회원 도메인(`User`, `UserRepository`, `UserService`)은 프로젝트가 고치는 곳이다 |
| IV. 기존 기능은 제자리에서 고친다 | 통과 | `013` FR-002·data-model, `010` contracts 콜백 표와 spec, `001` FR-005(계정 화면, 계정 줄), `docs/privacy.md`를 이 문서 PR에서 고친다. 아래 "함께 고칠 문서" |
| V. 테스트를 고쳐서 통과시키지 않는다 | 통과 | 기존 테스트를 바꿀 것은 지금 보이지 않는다. `User` 조건을 바꾼 뒤 전체를 돌려 깨지는 것이 나오면 멈추고 묻는다 |
| VI. 시크릿을 다루지 않는다 | 통과 | 복구 쿠키는 기존 JWT 키로 서명한다. 새 비밀 값이 없다 |
| `docs/privacy.md` | 통과 | 유예 보관은 복구 목적으로만(R8·R13), 30일 뒤 5일 안 파기(R6), 관리자가 지운 회원도 파기(FR-019), 해시를 모으지 않음(FR-015), 로그에 개인정보 없음(R9) |
| 기술 제약: 목록 | 해당 없음 | 새 목록이 없다 |
| 기술 제약: DB | 통과 | `docs/db.md`의 칸·인덱스 이름과 COMMENT를 따른다. 마이그레이션 번호는 `V<다음 번호>` |

Phase 1 설계 뒤 다시 확인했다. 위반이 없다.

## Project Structure

### Documentation (this feature)

```text
specs/018-member-withdrawal/
├── spec.md
├── plan.md
├── research.md            # R1 탈퇴 상태 ~ R12 테스트
├── data-model.md          # tb_user 칸 둘, 상태 변화, 파기할 때
├── quickstart.md
├── contracts/
│   ├── withdrawal-api.md
│   └── screens.md
├── checklists/requirements.md
└── tasks.md               # /speckit-tasks가 만든다
```

### Source Code (repository root)

```text
backend/
├── src/main/resources/db/migration/V<다음 번호>__member_withdrawal.sql
├── src/main/java/com/moa/common/
│   ├── security/access/       # AccountAccessChecker, AccountAccessFilter, 등록 빈(HttpSecurityCustomizer)
│   ├── security/recovery/     # 복구 쿠키, WithdrawnAccountException, 그 응답을 만드는 Advice
│   ├── security/token/RefreshTokenEraser.java
│   ├── websocket/ 밖의 moa 설정  # api/realtime: CONNECT 거절, 열린 세션 닫기
│   ├── purgelog/PurgeTarget.java            # MEMBER
│   └── exception/ErrorCode.java             # A401~A403 [공용]
├── src/main/java/com/moa/api/
│   ├── controller/v1/user/ApiMyWithdrawalController.java
│   ├── controller/v1/auth/ApiAccountRecoveryController.java
│   ├── application/v1/user/{MemberWithdrawalApplication,AccountRecoveryApplication,MemberPurgeApplication}.java
│   ├── application/v1/auth/SocialLoginApplication.java   # 탈퇴한 회원의 갈 곳
│   ├── service/user/          # MemberWithdrawalService, MemberPurgeService, MemberStatusService, WithdrawnAccountChecker,
│   │                          # MemberDisplay, UserService 변경
│   ├── service/{notification,notice}/        # 그 회원의 행 지우기
│   ├── application/v1/notification/NotificationApplication.java   # notify 한 줄 (haily, 승인됨)
│   ├── repository/{jpa,reader,writer}/user/   # 유예 회원을 보는 조회, 파기
│   ├── dto/user/              # 이벤트 record 셋, 상태 DTO
│   ├── entity/user/User.java  # withdrawn_at, purged_at, 기본 조회 조건
│   └── scheduler/MemberPurgeCleaner.java
└── src/test/java/com/moa/api/{UserRestrictionAcceptanceTest,MemberWithdrawalAcceptanceTest,MemberPurgeAcceptanceTest}.java

frontend/
├── src/app/(account)/account/profile/{page.tsx,manage/page.tsx}
├── src/app/(public)/sign-in/{page.tsx,recover/page.tsx}
├── src/components/profile/mypage-frame.tsx
├── src/components/account-management/       # 항목 목록, 탈퇴 영역, 확인 창
├── src/components/auth/                     # 탈퇴 안내, oauth-error-alert(purgePending)
├── src/api/{withdrawal,index}.ts  src/types/  src/lib/next-path.ts  messages/ko.json
└── e2e/withdrawal.spec.ts
```

**Structure Decision**: 백엔드는 009와 같은 골격 계층이다. 보안·쿠키처럼 컨트롤러 밖에서 도는 것은 `common`에 둔다(`ArchitectureTest`의 계층 규칙은 `api`만 본다). 프론트는 009 마이페이지와 010 로그인 화면 위에 더한다.

## 공용 파일 (구현 전에 바꿀 내용을 보고하고 승인받는다)

| 파일 | 바꿀 것 |
|---|---|
| `ErrorCode.java` | A401~A403 |
| `User.java`, `UserRepository.java`, `UserReader.java`, `UserService.java` | 칸 둘, 기본 조회 조건, 예외 조회, 로그인 확인 |
| `application.yaml` | `app.withdrawal.*` |
| `SocialLoginApplication.java`, `SocialAccountService.java`, `SocialLoginUserDto` (010) | 탈퇴한 회원의 갈 곳 |
| `sign-in/page.tsx`, `oauth-error-alert.tsx`, `next-path.ts`, `api/index.ts`, `ko.json` | 복구 안내, 경로, 문구 |
| (2026-12-05 US5) `User.java`(키트) | `deleted_reason` 칸, `delete(actorId, reason)`, `restoreDeleted()` 더하기만 |
| (US5) `UserService.authenticate`(키트), `UserRepository` | 지운 계정의 비밀번호를 맞혔을 때 A404 (R18) |
| (US5) `SocialLoginApplication` 콜백 분기, `SocialAccountService.findLinkedUser`(010) | 지운 회원이면 `deletedByAdmin` (R18) |
| (US5) `ErrorCode.java`, `application.yaml`(`app.mail.support-address` 한 줄), `.env.example` | A404·B401, 운영 이메일 |
| (US5) `sign-in/page.tsx`, `oauth-error-alert.tsx`, `ko.json`(`loginHistory.failure.A404`, 관리자·로그인 문구 더하기만) | 안내 문구 |

**haily(melly8954) 코드** (2026-11-25 사용자 승인. 기존 동작은 바꾸지 않고 더하기만 한다)

| 파일 | 바꿀 것 | 승인 |
|---|---|---|
| `NotificationApplication.notify` (007) | 유예 중 회원이면 저장·발송하지 않는 한 줄 (FR-022) | 2026-11-25 승인 |
| `NotificationService`와 그 reader·writer·repository (007) | 그 회원의 푸시 구독 지우기(FR-021), 알림·구독 지우기(파기). 메서드 더하기만 | 2026-11-25 승인 |
| `NoticeService`와 그 writer (006) | 그 회원의 공지 확인 지우기(파기). 메서드 더하기만 | 2026-11-25 승인 |
| `PurgeTarget`, `admin/purge-logs/page.tsx`, `types/purge-log.ts`, `ko.json` `purgeLog` (013) | 대상 종류 "회원" | 2026-11-25 승인 |
| `tb_purge_log.target` COMMENT (013 테이블, 우리 마이그레이션) | 값 목록에 `MEMBER` | 2026-11-25 승인 |

- 사용자 관리(002)·권한 관리(003) 코드는 고치지 않는다 (US1~US4)

**haily 코드, 2026-12-05 US5** (사용자가 haily 승인을 전달함: 002 화면·API에 더하기만. 고치기 직전에 diff)

| 파일 | 바꿀 것 |
|---|---|
| `ApiAdminUserController`, `UserAdminApplication`, `UserAdminService`, 요청·응답 DTO(`UserIdsRequest`, `UserSearchRequest`, `UserAdminResponse`), `UserAdminReader`·repository | 지우기 사유, "삭제된 계정" 조건, 지운 칸, `noticeChannel`, 복구 API |
| `admin/users` 화면(목록·드로어·확인 창), `api/user-admin.ts`, `types/user-admin.ts` | 사유 칸, 받는 주소 안내, "삭제된 계정" 보기, 복구 |
| `AdminUsersAcceptanceTest`, 키트 `UserAdminAcceptanceTest` (기존 테스트) | 지우기 요청 본문에 사유만 더한다. 단언은 바꾸지 않는다 (D1 정함, 사용자 승인. 파일 머리 주석에 근거 한 줄) |

## 담당자 알림 목록

`User`의 기본 조회 조건(R8)으로 막히지 않는 넷이다. 이 PR을 병합할 때 사람이 알린다.

| # | 무엇 | 담당 | 알릴 내용 |
|---|---|---|---|
| 1 | 프로필 표 직접 조회 | hyeonchang (`014` 프로필·검색, `008`) | `tb_user_profile`을 `User` 없이 읽으면 유예 중 회원의 아바타·태그·소개가 나온다. 늘 `User`와 함께 읽는다. 회원 검색·멘션도 같다 |
| 2 | 숏폼 | hyeonchang (`015`) | 작성자 이름은 막히지만 숏폼 자체는 남는다. `015` FR-015대로 유예 중에는 숨기고 "파기됨"에서 지운다. 상태는 `MemberStatusService`로 본다 |
| 3 | 개인 알림 | haily (`007`) | `notify`에 유예 중 회원을 거르는 한 줄을 이 기능이 넣는다(승인됨). 알림을 보내는 기능은 null을 실패로 보지 않는다 |
| 4 | 문의 답변 | haily (`017`) | 작성자는 조회에 없어 "탈퇴한 회원"이다. 답변 막기와 1년 보관은 `MemberStatusService`의 탈퇴 시각으로 한다. "탈퇴 뒤에는 다툼 대응 말고는 쓰지 않는다"(`docs/privacy.md`)는 017이 지킨다 |

함께 알릴 것

- `008`(hyeonchang): 멤버·신청·채팅의 이름은 왼쪽 조인이나 따로 읽기로 하고, 없으면 `MemberDisplay`의 "탈퇴한 회원"을 쓴다. 안쪽 조인이면 멤버 행이 빠질 수 있다
- `002`(haily): 사용자 관리 목록에서 유예 중 회원이 사라진다. 지운 회원은 30일 뒤 되돌릴 수 없게 파기되고, 처음 돌 때 이미 지운 회원이 한꺼번에 파기된다. 지운 소셜 회원은 파기 뒤 같은 계정으로 다시 가입할 수 있다
- `012`(haily): 유예 30일, 탈퇴해도 남는 것을 처리방침에 알린다

## 알려진 한계 (2026-11-25 사용자 확인, 그대로 둔다)

- 탈퇴하고 15분 안에 복구하면 탈퇴 전 액세스 토큰이 남은 수명 동안 다시 통과한다 ([research.md](./research.md) R2)
- 서버가 여럿이면 다른 서버에 열린 실시간 연결은 닫지 못한다. 다시 연결하면 막힌다 (R3)
- 쿠키를 쓰지 않는 앱 클라이언트는 복구할 수 없다. 소셜 로그인도 지금 같다 (R5)

## 함께 고칠 문서 (원칙 IV)

| 문서 | 고칠 것 |
|---|---|
| `013-purge-log` FR-002, data-model 규칙 | 대상 종류 "회원", 탈퇴 파기의 대상 회원 ID (이 문서 PR) |
| `013-purge-log` contracts·data-model의 값 목록 | `MEMBER` (구현 PR) |
| `010-social-login` contracts/auth-oauth 콜백 표, spec 158·244줄 | 유예 중 → `/sign-in/recover`, 파기 대기 → `purgePending`, 관리자 삭제의 파기 (이 문서 PR) |
| `001-admin-menus` FR-005 | 계정 화면에 마이페이지(프로필·계정 관리), 009가 바꾼 계정 줄·톱니 메뉴 (이 문서 PR) |
| `docs/privacy.md` 푸시 구독 줄 | "탈퇴할 때"를 더함 (이 문서 PR) |
| `docs/privacy.md` 보관 기간 표의 상태 칸 | "회원 탈퇴 스펙"이 `018`을 가리키게 (구현 PR) |
| `specs/README.md` | 018 상태 (구현 PR) |
| (2026-12-05) `002-admin-users` FR-006·FR-007 | 지우기 사유, "삭제된 계정" 보기, 복구 (haily 승인, 이 문서 PR에서 줄만 더함) |
| (2026-12-05) `005-admin-login-history` | 실패 사유 "관리자가 삭제한 계정" (A404) |
| (2026-12-05) `010-social-login` contracts 콜백 표 | 연결된 회원이 지운 상태 → `deletedByAdmin` |
| (2026-12-05) `docs/privacy.md` 보관 기간 표 | "관리자 삭제 사유" 줄 (팀 문서, 고치기 직전에 diff) |

## 결정 (2026-12-05 US5, 2026-12-05 사용자가 모두 추천안으로 정함)

| # | 무엇 | 추천 | 다른 안 | 정함 |
|---|---|---|---|---|
| D1 | 사유가 필수라 기존 테스트의 지우기 요청이 400이 된다: `AdminUsersAcceptanceTest`의 `bulkDelete` 도우미(5번 씀, 기대 204·403·409·404)와 직접 DELETE 1곳(351줄), 키트 `UserAdminAcceptanceTest`의 직접 DELETE 2곳(119·124줄, 기대 204·409). 요청 본문 검증(V001)이 권한·상태 확인보다 먼저라 403·409·404를 기대한 것도 400이 된다 | 단언(204 등)은 그대로 두고 요청에 사유만 더한다. 원칙 V의 "단언을 바꾸지 않는다"는 지키고, 요청 변경을 승인받는다 | API에서는 사유를 선택으로 두고 화면만 필수로 (FR-023의 "서버도 확인"과 어긋남) | 정함: 추천안 |
| D2 | "보낼 주소가 없으면 응답에 표시"를 어떻게 | 지우기 응답은 지금처럼 204로 두고(기존 204 단언 그대로), 하나 조회에 `noticeChannel`을 더해 확인 창이 지우기 전에 알린다 | 지우기 응답을 200 + `{ noticeSent }`로 바꿈 (기존 204 단언이 깨짐: AdminUsers 283줄, UserAdmin 119줄) | 정함: 추천안 |
| D9 | (2026-12-27) "파기 예정 계정"과 관리자 탈퇴 취소, 탈퇴 기록 | 조회는 `UserRepository`에 새 native 쿼리(PURGE_PENDING), 응답은 `UserAdminDto`·`UserAdminResponse`에 칸 더하기(haily 파일, 더하기만). 복구는 `UserAdminApplication.restore`가 탈퇴 예정이면 `MemberWithdrawalService`(user 도메인)의 새 관리자 복구를 부르고, 탈퇴·스스로 복구 Application이 023 `AdminActionHistoryService`를 같은 트랜잭션에서 부른다(ArchitectureTest: 여러 Service 조합은 Application). 작업 종류 `WITHDRAWAL_REQUEST`·`WITHDRAWAL_CANCEL`, `V25`는 COMMENT만 | 탈퇴 복구도 `RESTORE` + 새 열 `restore_from` (열 추가가 필요해 고르지 않음) | 정함: 2026-12-27 사용자 |
| D3 | 지운 계정을 관리자가 어디서 보는가 | 목록 위 "계정"·"삭제된 계정" 보기 전환(`deleted=true`) | 기본 목록에 지운 계정을 섞어 상태 열로 표시 (지금 동작이 바뀜) | 정함: 추천안 |
| D4 | 관리자 계정(`ADMIN`)을 지운 것도 복구하는가 | 회원(`USER`)만. 관리자 계정은 파기 대상이 아니라 30일 기준이 없고, 다시 만들면 된다 | 30일 안이면 관리자 계정도 복구 | 정함: 추천안 |
| D5 | 30일이 지났지만 아직 파기 전(최대 5일)인 계정의 복구 | 막는다(B401). 스스로 탈퇴의 A402와 같은 기준 | 파기 전이면 허용 | 정함: 추천안 |
| D6 | 소셜 로그인 안내에 운영 이메일을 어떻게 넘기는가 | 공개 API `GET /api/v1/auth/support-contact` | 콜백 주소(`?support=`)에 넣음 | 정함: 추천안 |
| D7 | 지운 회원과 같은 이메일의 **다른** 소셜 계정으로 처음 로그인 | 지금처럼 A015 "다른 방식으로 가입된 이메일" (그 계정 주인 확인이 없음) | 삭제 안내 (상태 노출) | 정함: 추천안 |
| D8 | 삭제 안내(A404)를 어느 상태까지 보이는가. 기존 단언 둘이 지금 동작을 본다: `MemberWithdrawalAcceptanceTest` US2-AC11(탈퇴 뒤 관리자가 지움, 맞는 비밀번호 → A006), `MemberPurgeAcceptanceTest` US3-AC16(지운 지 31일, 소셜 → `emailInUse`) | 지운 지 30일 안이고 스스로 탈퇴하지 않은 계정만 A404. 그 밖은 지금처럼. 기존 단언 둘을 그대로 둔다 | 파기 전이면 모두 A404 (기존 단언 둘을 바꿔야 함, 원칙 V 승인 필요) | 정함: 추천안 |

## Complexity Tracking

위반이 없어 비워 둔다.
