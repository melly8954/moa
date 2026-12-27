---

description: "길드 (guild) 작업 목록"
---

# Tasks: 길드 (guild)

**Input**: `specs/024-guild/`의 설계 문서

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/guild-api.md, contracts/guild-realtime.md, quickstart.md

**Tests**: 원칙 II에 따라 AC마다 테스트를 하나 둔다. 이름은 `@DisplayName("US<n>-AC<m> ...")`이다. 테스트는 기능 코드를 모두 만든 뒤 PR 직전에 쓴다(`CLAUDE.md`). 그래서 테스트는 맨 끝 Phase 9에 모았다. 테스트가 실패하면 테스트를 고치지 말고 spec.md부터 본다 (원칙 V).

**검사**: 로컬에서는 빠른 검사(`./gradlew build`, `npm run check`)만 돌린다. 인수 테스트와 e2e는 PR CI로 본다.

**경로 줄임**: `BE` = `backend/src/main/java/com/moa`, `BT` = `backend/src/test/java/com/moa`, `MIG` = `backend/src/main/resources/db/migration`, `FE` = `frontend/src`

**선행**: 회원 찾기 API와 창(`008-party` T062~T071)이 먼저 들어와 있어야 한다. 구현 브랜치는 `feat/008-party-member-invite` 위에서 딴다.

## 공통 규칙

- 계층과 도메인 규칙은 `008-party` tasks.md "공통 규칙"과 같고 도메인 이름은 `guild`다
- 회원은 `{userId, displayName}`으로만 싣는다 (FR-024)
- 화면 문구는 `frontend/messages/ko.json`의 `guild` 아래에 둔다

## Phase 1: Setup

- [x] T001 `MIG/V27__guild.sql`: data-model.md의 테이블 7개, 메뉴 시드 2줄, `tb_notification.type` COMMENT
- [x] T002 [P] `BE/api/entity/guild/`: 엔터티 7개와 `GuildLimits`(`app.guild.capacity=100`, `max-per-user=5`, `max-channels=20`, `invitation-days=7`, 기본값은 레코드에 둔다)
- [x] T003 [P] `BE/api/dto/guild/`: `GuildJoinPolicy`, `GuildRole`, `GuildRelation`, `GuildRequestStatus`, `GuildInvitationStatus`, `GuildMessageType`, `GuildSystemEvent`와 서비스 간 DTO
- [x] T004 [P] `BE/api/repository/{jpa,reader,writer}/guild/`: 저장소, 길드 찾기 QueryDSL(`GuildReader.search`), 락 조회(`findForUpdate`)
- [x] T005 [P] `ErrorCode`: A601~A605, B601~B616 (contracts/guild-api.md "오류 코드"), `NotificationType`: `GUILD_*` 8종
- [x] T006 [P] `BE/api/screen/GuildScreens.java`: `GUILDS`(`/guilds`, 로그인 필요 없음), `MY_GUILDS`(`/my-guilds`, 로그인 필요)

## Phase 2: 길드 만들기와 보기 (US1, US2 일부)

- [x] T010 [US1] `GuildService`: 만들기(이름 키, 5개 상한, 게임 코드 확인, "일반" 채널), 보기(초대 전용은 길드원만), 고치기, 해산
- [x] T011 [US1] `GuildApplication`, `ApiGuildController`: `POST /guilds`, `GET /guilds`, `GET /guilds/{id}`, `PUT`, `DELETE`, `GET /guilds/me`
- [x] T012 [US2] 길드 찾기 목록 정렬·거르기·쪽 (FR-019)

## Phase 3: 가입과 신청 (US2, US5 일부)

- [x] T020 [US2] `GuildMemberService.admit`: 락 순서와 확인 순서 (contracts "멤버가 되는 길"), JOINED 안내
- [x] T021 [US2] `ApiGuildMemberController`: 가입, 나가기 (US7)
- [x] T022 [US2] `GuildJoinRequestService`, `ApiGuildJoinRequestController`: 신청, 목록, 받기, 거절, 취소, 거절한 날 다시 신청 막기
- [x] T023 [US5] 내보내기(참가 제한), 역할 바꾸기, 길드장 넘기기

## Phase 4: 초대 (US4)

- [x] T030 [US4] `GuildInvitationService`, `ApiGuildInvitationController`: 초대, 수락(참가 제한 지움), 거절, 만료·해산 처리

## Phase 5: 채널과 채팅 (US3, US6)

- [x] T040 [US6] `GuildChannelService`: 만들기·이름 바꾸기·지우기, 상한·이름 겹침·마지막 채널
- [x] T041 [US3] `GuildMessageService`, 메시지 보내기·읽기(before/after 커서), 지운 채널 막기

## Phase 6: 실시간·알림·탈퇴

- [x] T050 `GuildRealtimeEvent`, `GuildRealtimeNotifier`(커밋 뒤), `GuildSubscriptionInterceptor`, `GuildSubscriptionRegistry`, `/user/queue/guilds`
- [x] T051 알림 8종 (FR-020)
- [x] T052 `GuildWithdrawalListener`와 정리기 경로 (FR-021)
- [x] T053 `ReadOnlyAllowList`에 나가기·신청 취소, 나머지 쓰기는 `ReadOnlyAllowListTest.BLOCKED` (FR-025)
- [x] T054 관리자 계정 막기 (FR-023, `MemberActivityPolicy`)

## Phase 7: 프론트

- [x] T060 `FE/types/guild.ts`, `FE/api/guild.ts`, `npm run gen:api`로 `schema.d.ts`
- [x] T061 [P] 메뉴 아이콘 `castle`(`FE/components/menu/icons.ts`, 메뉴 관리 아이콘 이름·비슷한 말)
- [x] T062 길드 찾기 `/guilds`: 검색·게임 거르기·쪽 번호(주소), 만들기 창
- [x] T063 길드 화면 `/guilds/[id]`: 정보, 가입·신청, 채널 목록, 채팅(실시간, 새 메시지 표시, 다시 이어지면 채우기), 길드원 목록과 관리 메뉴
- [x] T064 운영 창: 신청 목록, 회원 초대(`member-search-dialog` 재사용), 채널 더하기·바꾸기·지우기, 정보 고치기, 해산
- [x] T065 내 길드 `/my-guilds`: 받은 초대, 속한 길드, 대기 신청
- [x] T066 `types/notification.ts`에 `GUILD_*`, `ko.json` 문구와 오류 코드

## Phase 8: 다른 스펙 맞추기

- [x] T070 `001-admin-menus`, `021-member-suspension`, `018-member-withdrawal` spec.md 반영 확인 (설계 PR에서 고침)

## Phase 9: 테스트

- [x] T080 `BT/api/guild/GuildAcceptanceTest`: US1, US2, US6, US7 AC
- [x] T081 `BT/api/guild/GuildChatAcceptanceTest`: US3 AC
- [x] T082 `BT/api/guild/GuildInviteAcceptanceTest`: US4 AC
- [x] T083 `BT/api/guild/GuildManageAcceptanceTest`: US5 AC
- [x] T084 메뉴·연결 화면 테스트(`AdminMenusAcceptanceTest`)를 001 표에 맞춘다
- [x] T085 [P] `frontend/e2e/guild.spec.ts`: spec.md "e2e로 확인할 흐름" 두 개

## Phase 10: 분탕 막기 (2026-12-27)

spec.md Session 2026-12-27. 테스트는 이 단계의 끝에 둔다.

- [ ] T090 [US4] `ErrorCode.GUILD_REINVITE_TOO_SOON`(B618). `GuildInvitationService.invite`가 받은 회원이 24시간 안에 거절했으면 막는다 (`GuildReader.hasDeclinedInvitationSince`)
- [ ] T091 [US3] `ErrorCode.GUILD_CHAT_TOO_FAST`(B617, 429). `GuildMessageService.send`가 그 회원이 그 길드에 5초 안에 보낸 메시지 수를 세어 5개면 막는다
- [ ] T092 FE: 오류 문구 B617, B618 (`messages/ko.json` `errors`)
- [ ] T093 테스트: `GuildChatAcceptanceTest` US3-AC8, `GuildInviteAcceptanceTest` US4-AC9
