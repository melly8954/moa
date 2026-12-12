---

description: "회원 정지 (member-suspension) 작업 목록"
---

# Tasks: 회원 정지 (member-suspension)

**Input**: `specs/021-member-suspension/`의 설계 문서

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/suspension-api.md, contracts/screens.md, quickstart.md

**Tests**: 원칙 II에 따라 AC마다 테스트 하나(quickstart "AC와 테스트"). CLAUDE.md에 따라 기능 코드를 먼저 끝내고 테스트 작업은 맨 끝(Phase 9)에 둔다. 로컬은 `.\gradlew.bat build`와 `npm run check`만, 공용 프론트 파일을 바꾸므로 push 전 e2e 전체(3100). `dbTest`는 PR CI가 돌린다.

## Format: `[ID] [P?] [Story?] Description`

- **[P]**: 병렬 가능 (다른 파일, 의존 없음)
- **[Story]**: US1 관리자 정지·해제, US2 읽기 전용, US3 접속 차단, US4 탈퇴·관리자 삭제, US5 재가입 제한
- **[공용]**: 공용·키트·다른 담당 파일. 직접 고치지 않고 초안을 만들어 Phase 7에서 `.review/021-shared.patch`로 모아 보이고 승인받는다 (plan "공용·키트·다른 담당 파일")
- **[002 더하기]**: 002 사용자 관리(haily). 더하기만 승인됨(사용자 전달). 기존 동작·칸을 바꾸지 않는다. 이것도 패치에 넣는다
- 백엔드 `backend/src/main/java/com/moa/`는 `B/`, 테스트 `backend/src/test/java/com/moa/`는 `BT/`, 프론트 `frontend/src/`는 `F/`로 줄여 쓴다
- plan "정해야 할 점" P1~P12는 2026-12-12 모두 추천안으로 정했다
- 화면 자리는 2026-12-12 dev(`bc9e40e`, 020 #173·#182) 기준이다: 로그인은 랜딩(`/`), 탈퇴·소셜 연결은 설정(`/settings`), 정지 띠는 사용자 셸 본문 맨 위

---

## Phase 1: Setup (확인)

- [X] T001 구현 브랜치 `feat/021-member-suspension`을 최신 `dev`에서 딴 뒤 확인한다: `bash scripts/check-migration-numbers.sh`와 dev·원격 브랜치의 마지막 마이그레이션(2026-12-12 `V19__ui_landing`, 새 파일 `V20`), `ErrorCode`에 A405·A406·A407이 비었는지, research R2 허용 목록의 경로가 지금 컨트롤러와 같은지(바뀌었으면 research R2를 먼저 고치고 보고), `ArchitectureTest` 규칙(Service→Service 금지, 자기 도메인)이 plan "Structure Decision"과 맞는지
- [X] T002 공용 초안을 둘 곳을 정한다: 스크래치패드에 저장소 경로를 따라 `us021/`를 만들고, `.review/`가 `.git/info/exclude`에 있는지 본다(없으면 한 줄 더한다, `.gitignore`는 건드리지 않는다) — **이번 구현**: 스크래치패드 사본 대신 작업 트리에서 고친 뒤 공용 diff를 `.review/021-shared-N.patch`로 떼어 내고(`git apply -R`) 승인 뒤 다시 얹었다. `.review/`는 이미 exclude에 있었다

---

## Phase 2: Foundational (저장, 상태 조회, 시작 가드)

**Purpose**: 모든 스토리가 기대는 정지 상태. 이 단계 끝에 `build`가 통과해야 한다(공용이 필요한 곳은 Phase 7 뒤)

- [X] T003 마이그레이션 `backend/src/main/resources/db/migration/V20__member_suspension.sql`: `tb_user_suspension`, `tb_user_suspension_history`, 인덱스·COMMENT (data-model.md, `docs/db.md`)
- [X] T004 [P] 엔터티·값: B/api/entity/user/`UserSuspension.java`(`@Id userId`, `BaseTimeEntity`), `UserSuspensionHistory.java`(`BaseEntity`, `toString`에서 사유 숨김), `SuspensionType.java`, `SuspensionPeriod.java`(`longestTermDays()`), `SuspensionEndType.java` — **이번 구현**: 세 enum(`SuspensionType`·`SuspensionPeriod`·`SuspensionEndType`)은 `api/dto/user`에 뒀다. 컨트롤러 요청·응답이 쓰는데 컨트롤러는 `api.entity`에 기댈 수 없다(ArchitectureTest)
- [X] T005 [P] 리포지토리·Reader·Writer: B/api/repository/jpa/user/`UserSuspensionRepository`·`UserSuspensionHistoryRepository`, reader/writer/user/`UserSuspensionReader`·`UserSuspensionWriter`(지금 정지 찾기·잠그기, 이력 쪽 조회, 지우기)
- [X] T006 DTO: B/api/dto/user/`SuspensionDto`(종류·기간·시작·끝·사유, `toString`에서 사유 숨김), `SuspensionHistoryDto`, `ActiveSuspension`(지금 정지 판단 `isActive(now)`) — **이번 구현**: `ActiveSuspension` 대신 `UserSuspension.isActive(now)`로 판단하고, 정지 띠용 `MySuspensionDto`를 더했다
- [X] T007 B/api/service/user/`UserSuspensionService.java`: `findActive(userId, now)`, `requireSuspendable(user)`(USER만, 시스템·탈퇴 유예·관리자가 지움 B001), `suspend(...)`(바꾸기 D6 포함), `release(...)`(정지 아님 B001), `history(userId, pageable)`, `isAccessBlocked`, `isPermanent`. 회원 행 잠금은 `UserReader.findForUpdateIncludingWithdrawn`(018) (research R1) — **이번 구현**: Application은 `ServiceException`을 던질 수 없어 `requireNotAccessBlocked`·`requireLinkable`·`requireNoPermanent`(002 지우기)·`findActiveAll`(목록 한 쪽)을 서비스에 더했다
- [X] T008 [US5] B/api/service/user/`SuspensionStartupGuard.java`: 유예 < 30일이면 시작 실패 (research R7, FR-015)

**Checkpoint**: `.\gradlew.bat build` 통과 (공용 없이 되는 범위)

---

## Phase 3: User Story 1 — 관리자가 정지하고 푼다 (P1)

- [X] T009 [US1] B/api/service/user/`SuspensionNoticeService.java`: 받는 주소 고르기(018 순서), 정지·해제 메일 요청 이벤트 (research R9). 메일 종류·값(`AuthMail`·`SuspensionNotice`·템플릿)은 [공용] T031
- [X] T010 [US1] B/api/application/v1/user/`UserSuspensionApplication.java`: 관리자 정지·바꾸기·해제·이력(트랜잭션), 접속 차단이면 `authTokenService.revokeAll` + 커밋 뒤 `realtimeSessions.closeAll`, 커밋 뒤 메일. 정지 대상은 회원(`USER`)뿐이고 002는 회원 행을 권한만 있으면 다루므로(002 FR-007) 따로 보호 규칙을 부르지 않는다(`UserAdminService.requireManageable`은 private, 고치지 않는다) — **이번 구현**: 정지는 `TransactionTemplate`으로 저장·토큰 지우기·메일 요청을 한 트랜잭션에 두고 커밋 뒤 `closeAll`. 정지·바꾸기는 회원 행을 먼저 잠그고, 002 지우기·한꺼번에 지우기도 같은 행을 ID 순으로 먼저 잠근 뒤 영구 정지를 본다(정지 행은 잠금 읽기). 동시에 영구 정지와 지우기를 해도 차례로 돌아 D4를 지킨다(2026-12-12 리뷰 반영)
- [X] T011 [US1] B/api/controller/v1/admin/user/`ApiAdminUserSuspensionController.java` [002 더하기, 새 파일]와 request/response (contracts/suspension-api.md "관리자"). 사유 앞뒤 공백 자르기 — **이번 구현**: 드로어에 사유를 보이려고 `GET /api/v1/admin/users/{id}/suspension`(지금 정지, 없으면 204)을 더했다
- [X] T012 [P] [US1] F/types/suspension.ts, F/api/suspension.ts(내 정지), F/api/admin-suspension.ts(정지·해제·이력). 등록 줄은 [공용] T032
- [X] T013 [US1] F/components/admin-users/`suspend-dialog.tsx`, `suspension-section.tsx`, `suspension-history.tsx` [002 더하기, 새 파일] (contracts/screens.md). 드로어에 넣는 줄은 [공용] T034

---

## Phase 4: User Story 2 — 읽기 전용 (P1)

- [X] T014 [US2] B/common/security/access/`WriteAccessChecker.java`(인터페이스), `ReadOnlyAllowList.java`(research R2 표), `ReadOnlyWriteInterceptor.java`, `ReadOnlyAccessConfig.java` (새 파일, 018 패키지)
- [X] T015 [US2] B/api/service/user/`SuspensionAccessChecker.java`: 읽기 전용 정지면 A406(details `until`). A406은 [공용] T029
- [X] T016 [US2] B/api/realtime/`BlockedAccountStompInterceptor.java`(018 본인): SEND 프레임을 읽기 전용이면 거절 (research R3)
- [X] T017 [US2] B/api/controller/v1/user/`ApiMySuspensionController.java` + Application 메서드: `GET /api/v1/users/me/suspension` (research R11)
- [X] T018 [US2] F/components/suspension/`suspension-banner.tsx`: 띠, "자세히", A406을 받으면 다시 읽기. 내 정지 조회 훅 `useSuspension()`도 여기 둔다(T026이 함께 쓴다). 셸에 넣는 줄은 [공용] T033 — **이번 구현**: A406을 받으면 띠를 다시 읽는 것은 React Query mutation 캐시 구독으로 한다(mutation으로 보낸 쓰기)

---

## Phase 5: User Story 3 — 접속 차단 (P1)

- [X] T019 [US3] B/api/service/user/`WithdrawnAccountChecker.java`(018 본인): 탈퇴 또는 접속 차단 정지 중. 조회 하나 메서드는 [공용] T029 `UserReader`
- [X] T020 [US3] B/api/service/auth/`LoginFailureService.java`(019 본인): `PASSWORD_MATCHED`에 A405
- [X] T021 [US3] B/api/application/v1/auth/`SocialLoginApplication.java`·B/api/service/user/`SocialAccountService.java`(010 본인): 연결된 회원이 접속 차단이면 실패 A405, `/sign-in?oauthError=suspended&suspendedUntil=` (research R5, P5)
- [X] T022 [US3] B/api/application/v1/auth/`SocialLinkApplication.java`(010 본인): 비밀번호를 맞힌 뒤 정지면 A405·A406, 연결·토큰 없음, 실패 기록 지움 (P6) — **이번 구현**: 010 연동 클래스는 `SocialLinkApplication`이다. 비밀번호를 맞힌 뒤 `UserSuspensionService.requireLinkable`, 실패하면 실패 기록을 지우고 다시 던진다
- [X] T023 [US3] B/api/application/v1/user/`AccountRecoveryApplication.java`(018 본인): 복구 뒤 접속 차단이면 A405
- [X] T024 [US3] F 본인 화면: `F/components/auth/oauth-error-alert.tsx`(010, `oauthError=suspended` + `suspendedUntil`, 운영 이메일), `F/app/(public)/sign-in/link`(019 연동 A405·A406), `F/app/(public)/sign-in/recover`(018 복구 A405) (contracts/screens.md "접속 차단 안내"). 랜딩 로그인 폼의 A405 분기는 020 파일이라 [공용] T033

---

## Phase 6: User Story 4·5 — 탈퇴·관리자 삭제, 재가입 제한 (P2)

- [X] T025 [US4] B/api/service/user/`MemberWithdrawalService.java`(018 본인): "이미 탈퇴함" 다음, 확인 문구·비밀번호 비교 전에 영구 정지면 A407 (research R13, P11)
- [X] T026 [US4] 설정 화면의 본인 항목(P7, contracts/screens.md "설정 화면"): F/components/account-management/`withdraw-section.tsx`(018): 영구 정지면 탈퇴 줄을 끄고 이유 문구, `withdraw-dialog.tsx`(018): A407 문구. F/components/account-management/`social-accounts.tsx`(010): 정지 중 "연결" 끔, 마침 POST A406 문구. 설정 화면 틀(`settings/page.tsx`, `components/settings/*`, 020)은 고치지 않는다 — **이번 구현**: 영구 정지면 탈퇴 줄을 누를 수 없는 `SettingsRow`로 그린다(공용 `settings-row.tsx`는 고치지 않았다)
- [X] T027 [US5] B/api/repository/jpa/user/`MemberPurgeRepository.java`·`MemberPurgeWriter`(018 본인): 두 테이블의 그 회원 행 지우기 (data-model "파기할 때")
- [X] T028 [US5] 재가입 제한은 코드가 없다(D5). 유예 중 점유·연결로 막히는 것은 Phase 9 테스트로 본다. 이 작업은 확인만: 기본 가입·소셜 가입·연결이 정지 테이블을 읽지 않는지

---

## Phase 7: 공용·키트·다른 담당 파일 (패치로 보이고 멈춘다)

**Purpose**: 고치기 직전에 diff를 모두 모아 보이고 승인받는다. 승인 전에는 반영하지 않는다

- [X] T029 [공용] 백엔드 초안(스크래치패드 `us021/`): `ErrorCode`(A405~A407, A016 주석), 키트 `UserService.authenticate`(A405), 키트 `UserPrincipalLoader`(P3), `UserReader`·`UserRepository`(막힌 계정 조회 하나)
- [X] T030 [공용] [002 더하기] 사용자 관리 백엔드 초안: `ApiAdminUserController`(조건·설명), `UserSearchRequest`, `UserAdminResponse`, `UserAdminApplication`, `UserAdminService`(영구 정지 삭제 A407, 하나·한꺼번에), `UserAdminReader`(+QueryDSL), `UserAdminRowDto`
- [X] T031 [공용] 메일 초안: `common/mail/AuthMail`, `AuthMailTemplates`, 새 `SuspensionNotice` (research R9)
- [X] T032 [공용] 프론트 초안: `messages/ko.json`(`suspension` 묶음, `errors.A405~A407`, 로그인 정지 안내, `loginHistory.failure.A405`, 사용자 관리 정지 문구는 더하기만. 020 도움말 본문은 문서 PR에서 이미 고쳤다), `F/api/index.ts` 등록 두 줄
- [X] T033 [공용] 020 초안: `F/components/shell/user-shell.tsx`에서 `MoaShell` 자식 맨 앞에 `<SuspensionBanner />` 한 줄 (P9, `account-shell.tsx`는 고치지 않는다), `F/components/auth/sign-in-form.tsx`에 A405 분기 (A404 분기와 같은 모양, P5)
- [X] T034 [공용] [002 더하기] 사용자 관리 화면 초안: 목록 상태 칸·"정지 중" 조건, 드로어 계정 상태 구역에 정지 구역 넣기, 로그인 막기 설명 한 줄, 삭제 창 A407
- [X] T035 [공용] `docs/privacy.md` 초안: 정지 이력 줄(회원이 있는 동안, 회원 파기 때 삭제), "그 회원 혼자 쓰는 행"에 정지, 재가입 제한 기록 줄 "만들지 않음(021 D5)" (spec FR-019)
- [X] T036 초안을 얹은 사본에서 검사한다: 백엔드 사본(`build`·`.env*` 빼고 복사) `build`, 프론트 사본(node_modules 연결) tsc·lint·문구 검사·단위 테스트 — **이번 구현**: 사본 대신 트리에 패치를 얹은 채 `build`·`npm run check`를 돌리고 되돌렸다
- [X] T037 T029~T035를 한 패치 `C:\dev\moa\.review\021-shared.patch`로 만들고 `git apply --check`로 확인한다. **파일 목록과 +/− 수만 보이고 멈춘다** — **이번 구현**: 패치를 둘로 나눠 승인받았다: `021-shared-1.patch`(ErrorCode, 키트 UserService·UserPrincipalLoader, UserReader·UserRepository, ReadOnlyAccessConfig), `021-shared-2.patch`(메일, 002 백엔드·화면, ko.json, 등록 줄, 셸 띠, 랜딩 로그인 폼, privacy.md)
- [X] T038 승인되면 패치를 반영하고 `.\gradlew.bat build`, `npm run check`

**Checkpoint**: 공용 반영 뒤 전체 빌드 통과

---

## Phase 8: 문서

- [X] T039 (P10·P12는 문서 PR에서 이미 고친다: 021 spec 문구, 020 spec "밴 회원" 줄) `specs/README.md` 021 줄 상태, `specs/021-member-suspension/tasks.md`에 `[X]`와 "이번 구현"(계획과 다르게 한 것과 이유)
- [ ] T040 다른 담당 알림 정리(plan "담당자 알림 목록")를 PR 설명에 적는다

---

## Phase 9: 테스트 (맨 끝, AC마다 하나)

- [X] T041 [P] [US5] BT/api/service/user/`SuspensionStartupGuardTest.java`: US5-AC5 (단위)
- [X] T042 [P] [US2] BT/common/security/access/`ReadOnlyAllowListTest.java`: 쓰기 API 분류표, 허용 줄이 실제 API와 맞음, `@MessageMapping` 없음 (research R2, 단위)
- [X] T043 [US1] BT/api/`SuspensionAdminAcceptanceTest.java`: US1-AC1~AC9 (db) — **이번 구현**: Edge 두 개를 더했다: 동시 영구 정지·지우기, 동시 영구 정지·한꺼번에 지우기. 지운 계정의 정지는 contracts대로 B001이다
- [X] T044 [US2] BT/api/`ReadOnlySuspensionAcceptanceTest.java`: US2-AC2·AC3·AC5·AC6, Edge STOMP SEND (db) — **이번 구현**: STOMP SEND Edge는 실제 포트로 뜨는 기반 클래스가 달라 `ReadOnlySuspensionRealtimeAcceptanceTest`로 나눴다
- [X] T045 [US3] BT/api/`AccessBlockedSuspensionAcceptanceTest.java`: US3-AC1~AC6 (db) — **이번 구현**: US3-AC1의 영구 정지 `until`은 계약상 칸이 없어 `isNull` 대신 `doesNotHavePath`로 본다(PR CI 실패 뒤 2026-12-12 사용자 승인)
- [X] T046 [US4] BT/api/`SuspensionWithdrawalAcceptanceTest.java`: US4-AC1~AC5 (db). 탈퇴 요청은 018 새 모양(지금 비밀번호 + "탈퇴하겠습니다")
- [X] T047 [US5] BT/api/`RejoinAfterSuspensionAcceptanceTest.java`: US5-AC1~AC4·AC6·AC7 (db)
- [X] T048 [P] 프론트 단위: `frontend/tests/unit/suspension-banner.dom.test.tsx`(US2-AC4), `admin-suspension.dom.test.tsx`(US1-AC1·AC2 화면), `suspension-sign-in.dom.test.tsx`(랜딩 로그인 폼 A405, `oauthError=suspended`: US3-AC1 화면), `suspension-settings.dom.test.tsx`(설정 탈퇴 줄 US4-AC1 화면, 소셜 "연결" 꺼짐) — **이번 구현**: `admin-suspension.dom.test.tsx`에 US4-AC4 삭제 창도 넣었다
- [X] T049 e2e `frontend/e2e/suspension.spec.ts`: US2-AC1(홈·`/settings` 본문 맨 위 띠, 세 폭 넘침·접근성), US1-AC1 (화면) 관리자 정지 흐름 (백엔드 없이 정해 둔 응답)
- [X] T050 기존 테스트가 정지 때문에 깨지는지 본다(특히 020이 고친 `account-management.dom.test.tsx`, `social-accounts-item.dom.test.tsx`, `sign-in-*.dom.test.tsx`, 설정·랜딩 e2e). 단언은 바꾸지 않고(원칙 V), 깨지면 멈추고 보고한다
- [ ] T051 최종 검사: `.\gradlew.bat build`, `npm run check`, e2e 전체(3100). `dbTest`는 로컬에서 돌리지 않는다(PR CI). diff 요약, 검사 결과, 브라우저 확인 순서(quickstart), 커밋 메시지 제안을 보이고 멈춘다

## Dependencies

- Phase 2 → Phase 3~6 (스토리끼리는 대부분 따로. US3 T019는 T029가 있어야 컴파일된다)
- Phase 3~6의 공용 의존(A405~A407, 메일, 등록 줄, 셸, 002 화면)은 Phase 7 승인 뒤에 컴파일·화면이 완성된다. 그 전에는 사본에서 검사한다(T036)
- Phase 9는 Phase 7 반영 뒤
