# Quickstart: 회원 정지 (021) 확인 안내

## 준비

- 백엔드 `backend/`에서 `.\gradlew.bat bootRun` (local, 시험 계정 `admin`·`user`). 메일은 local에서 가짜 발송기(로그에 종류만)
- 프론트 `frontend/`에서 `npm run dev`
- 끝 시각이 지난 경우는 DB에서 `tb_user_suspension.ends_at`을 과거로 바꿔 본다

## 수동 확인

1. `admin`으로 사용자 관리 → `user` 드로어 → "정지" → 읽기 전용·7일·사유 → 목록 상태 칸 "정지(읽기 전용)"와 조건 "정지 중"
2. `user`로 랜딩(`/`)에서 로그인 → 홈 본문 맨 위 정지 띠, "자세히"에 사유. 설정(프로필 줄 톱니)·알림 화면에도 띠 → 파티 만들기는 "읽기 전용 정지 중이라 할 수 없어요", 알림 읽음·문의 쓰기(설정 → 고객센터)·로그아웃(설정 계정 칸)은 된다. 설정 계정 칸의 소셜 "연결"은 꺼져 있고 "해제"는 된다. 360px에서 띠가 넘치지 않는다
3. `admin`이 접속 차단·영구로 바꾼다 → `user`의 열린 화면은 다음 요청에서 랜딩으로 → 틀린 비밀번호는 "아이디 또는 비밀번호", 맞는 비밀번호는 랜딩 로그인 판에 정지 안내(해제될 때까지, 운영 이메일). 도움말(`/help`) "이용이 제한됐을 때"가 두 종류로 적혀 있다(P10)
4. 접속 이력에 실패 사유 "이용 정지"
5. `admin`이 읽기 전용·영구로 바꾸면 `user`의 설정 맨 아래 탈퇴 칸에서 "탈퇴하기" 줄이 꺼지고 "영구 정지 중에는 탈퇴할 수 없어요". 관리자 삭제 창도 막힌다. 7일로 바꾸면 탈퇴 창이 열리고 지금 비밀번호와 "탈퇴하겠습니다"로 탈퇴된다
6. "정지 해제" → 띠가 사라지고 해제 메일. 드로어 이력에 정지·바뀜·해제가 최근 것부터
7. `WITHDRAWAL_GRACE_DAYS=29`로 백엔드를 띄우면 시작하지 않는다

## AC와 테스트 (원칙 II, 테스트 작업은 tasks Phase 8)

`BT/` = `backend/src/test/java/com/moa/`, `FT/` = `frontend/tests/unit/`, `E2E/` = `frontend/e2e/`. (db)는 `@Tag("db")`로 CI에서만 돈다.

| AC | 테스트 | 종류 |
|---|---|---|
| US1-AC1 | `BT/api/SuspensionAdminAcceptanceTest` 정지가 저장되고 목록·하나 조회에 종류·끝 시각 | db |
| US1-AC2 | 같은 파일: 사유 빈칸·1자·201자, 기간 없음 → V001, 저장 안 됨 | db |
| US1-AC3 | 같은 파일: 관리자 계정 정지 → B001 | db |
| US1-AC4 | 같은 파일: 정지 메일 요청(가짜 발송기, 종류·끝 시각·사유), 주소 없으면 메일 없음 | db |
| US1-AC5 | 같은 파일: 해제 → 쓰기 가능, 해제 메일, 이력 RELEASED·해제한 관리자 | db |
| US1-AC6 | 같은 파일: `ends_at` 과거 → 쓰기 가능, 목록에 정지 아님, 메일 없음 | db |
| US1-AC7 | 같은 파일: 다시 정지 → 새 종류, 이전 이력 REPLACED, 메일 한 통 | db |
| US1-AC8 | 같은 파일: 메일 실패 발송기 → 정지·해제 저장, 로그에 이메일·사유 없음(`OutputCaptureExtension`) | db |
| US1-AC9 | 같은 파일: 이력 API 최근 것부터, 끝난 방법 셋 | db |
| US2-AC1 | `E2E/suspension.spec.ts` 읽기 전용 회원의 정지 띠: 홈·`/settings`의 본문 맨 위(세 폭, 넘침·접근성) | e2e |
| US2-AC2 | `BT/api/ReadOnlySuspensionAcceptanceTest` 파티 만들기·메시지·닉네임·본문 이미지 → A406, 바뀐 것 없음 | db |
| US2-AC3 | 같은 파일: 로그아웃·비밀번호·알림 읽음·문의 쓰기·파티 나가기 → 됨 | db |
| US2-AC4 | `FT/suspension-banner.dom.test.tsx` A406을 받으면 정지 안내 문구, 띠 다시 읽기 (P7) | 단위 |
| US2-AC5 | `ReadOnlySuspensionAcceptanceTest`: 정지 전에 받은 토큰 → 읽기 됨, 쓰기 A406 | db |
| US2-AC6 | 같은 파일: 해제·끝 시각 지남 → 같은 토큰으로 쓰기 됨 | db |
| US3-AC1 | `BT/api/AccessBlockedSuspensionAcceptanceTest` 맞는 비밀번호 → A405(`until`·`supportEmail`) | db |
| US3-AC2 | 같은 파일: 틀린 비밀번호 → A006, 실패 횟수 늘어남 | db |
| US3-AC3 | 같은 파일: 연결된 소셜(가짜 구글) → `oauthError=suspended&suspendedUntil=`, 새 회원 없음 | db |
| US3-AC4 | 같은 파일: 정지 전 토큰 → A002, 재발급 A003, STOMP CONNECT 거절 (화면이 랜딩으로 가는 것은 기존 `AuthGate` 동작) | db |
| US3-AC5 | 같은 파일: 접속 이력 실패 A405 (화면 문구는 ko.json 검사) | db |
| US3-AC6 | 같은 파일: 해제 뒤 로그인 됨 | db |
| US4-AC1 | `BT/api/SuspensionWithdrawalAcceptanceTest` 영구 정지 탈퇴(맞는 지금 비밀번호 + "탈퇴하겠습니다") → A407, 탈퇴 안 됨 | db |
| US4-AC2 | 같은 파일: 기간 정지 탈퇴(맞는 지금 비밀번호 + "탈퇴하겠습니다") → 탈퇴됨, 정지 행 그대로 | db |
| US4-AC3 | 같은 파일: 복구 뒤 정지 그대로(읽기 전용 A406, 접속 차단 복구 응답 A405) | db |
| US4-AC4 | 같은 파일: 영구 정지 관리자 삭제·한꺼번에 → A407(`ids`), 아무것도 안 지워짐 | db |
| US4-AC5 | 같은 파일: 기간 정지 관리자 삭제·복구 → 정지 그대로 | db |
| US5-AC1 | `BT/api/RejoinAfterSuspensionAcceptanceTest` 유예 중 같은 이메일 기본 가입 → 019 이메일 중복과 같은 응답, 회원 없음 | db |
| US5-AC2 | 같은 파일: 유예 중 같은 소셜 로그인 → 복구 안내, 회원 없음 | db |
| US5-AC3 | 같은 파일: 다른 회원이 그 소셜 연결 → A012 | db |
| US5-AC4 | 같은 파일: 관리자가 지운 기간 정지 회원 → 새 회원 없음 | db |
| US5-AC5 | `BT/api/service/user/SuspensionStartupGuardTest` 29일 실패, 30일 성공 | 단위 |
| US5-AC6 | `RejoinAfterSuspensionAcceptanceTest`: 영구 정지 회원의 이메일·소셜 → 새 회원 없음 | db |
| US5-AC7 | 같은 파일: 파기 뒤 가입 됨, 정지 두 테이블·해시 남지 않음 | db |

함께 두는 장치 테스트 (AC가 아닌 FR·결정):

| 무엇 | 테스트 | 종류 |
|---|---|---|
| FR-007·FR-008 허용 목록 분류 (research R2) | `BT/common/security/access/ReadOnlyAllowListTest` | 단위 |
| STOMP SEND 막기 (research R3) | `ReadOnlySuspensionAcceptanceTest` "Edge STOMP SEND" | db |
| 화면 (정지 창·드로어·로그인 안내·탈퇴·연결 단추) | `FT/admin-suspension.dom.test.tsx`(US1-AC1·AC2 화면), `FT/suspension-sign-in.dom.test.tsx`(랜딩 로그인 폼 A405·`oauthError=suspended`, US3-AC1 문구), `FT/suspension-settings.dom.test.tsx`(설정 탈퇴 줄 꺼짐 US4-AC1 화면, 소셜 "연결" 꺼짐 D3)를 "(화면)"으로 | 단위 |
| 관리자 정지 핵심 흐름 | `E2E/suspension.spec.ts` "US1-AC1 (화면)" | e2e |
