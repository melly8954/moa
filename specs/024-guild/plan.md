# Implementation Plan: 길드 (guild)

**Branch**: `docs/024-guild` (설계), `feat/024-guild` (구현) | **Date**: 2026-12-26 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/024-guild/spec.md`

## Summary

회원이 오래 가는 모임인 길드를 만들고, 운영진과 함께 가입 신청·초대로 사람을 들이고, 글자 채널에서 이야기한다. 파티(`008-party`)와 같은 계층·실시간 구조를 쓰되 코드는 `guild` 도메인으로 따로 둔다 (research.md R1).

동작은 모두 REST로 하고 커밋한 뒤 STOMP로 알린다. 길드 하나에 토픽 하나를 두고 메시지에 채널 번호를 싣는다 (R3). 정원은 길드 행 락, 회원당 5개 상한은 회원 행 락으로 지킨다 (R2). 회원 찾기는 파티 초대(`008-party` FR-033)가 만든 API와 창을 그대로 쓴다 (R5).

## Technical Context

**Language/Version**: Java 21 (Spring Boot 4.1.2), TypeScript 5 (Next 16, React 19)

**Primary Dependencies**: 더하는 의존성은 없다. 백엔드는 기존 골격(JPA + QueryDSL, Flyway, 키트 websocket), 프론트는 기존(TanStack Query, next-intl, `@stomp/stompjs`, shadcn)

**Storage**: MariaDB 11.4. 새 테이블 7개(`tb_guild`, `tb_guild_member`, `tb_guild_join_request`, `tb_guild_invitation`, `tb_guild_ban`, `tb_guild_channel`, `tb_guild_message`). 마이그레이션 `V25__guild.sql` 하나 ([data-model.md](./data-model.md))

**Testing**: 기능 코드를 모두 만든 뒤 PR 직전에 쓴다. AC마다 `@DisplayName("US<n>-AC<m> ...")` 인수 테스트(`@Tag("db")`, MockMvc + Testcontainers MariaDB). 실시간 AC는 API 테스트에서 "저장됨"과 커밋 뒤 이벤트 발행을, 전달은 파티 실시간 테스트와 같은 방식으로 본다

**Target Platform**: 웹 (넓은 화면, 좁은 화면)

**Constraints**: 길드원 100명, 회원당 5개, 채널 20개, 메시지 1000자, 초대 7일. 값은 `GuildLimits`(설정 `app.guild.*`, 다른 설정과 같은 `app.` 아래) 하나에 둔다

## Constitution Check

- I(스펙 먼저): 이 문서와 spec.md가 구현보다 먼저 병합된다
- II(AC마다 테스트): tasks.md 마지막 단계가 AC 전부를 테스트로 만든다
- III(키트 재사용): 게임 목록(code), 실시간(websocket), 알림(007)을 빌린다. 키트 파일은 고치지 않는다
- IV(기존 기능은 그 스펙을 고침): 메뉴 표(001 FR-007·FR-008), 알림 종류(007), 읽기 전용 허용 목록(021), 탈퇴 정리(018)를 그 스펙에서 고친다
- V(테스트를 맞추려고 고치지 않음), VI(시크릿 없음): 해당 없음

## Project Structure

```text
backend/src/main/java/com/moa/api/
├── controller/v1/guild/        ApiGuildController, ApiGuildMemberController, ApiGuildJoinRequestController,
│                               ApiGuildInvitationController, ApiGuildChannelController (+ request/, response/)
├── controller/ws/guild/        GuildSubscriptionInterceptor, GuildWebSocketConfig
├── application/v1/guild/       GuildApplication, GuildMemberApplication, GuildJoinRequestApplication,
│                               GuildInvitationApplication, GuildChannelApplication, GuildRealtimeEvent,
│                               GuildRealtimeNotifier, GuildSubscriptionRegistry, GuildWithdrawalListener
├── service/guild/              GuildService, GuildMemberService, GuildJoinRequestService,
│                               GuildInvitationService, GuildChannelService, GuildMessageService, GuildLimits
├── repository/{jpa,reader,writer}/guild/
├── entity/guild/               Guild, GuildMember, GuildJoinRequest, GuildInvitation, GuildBan, GuildChannel,
│                               GuildMessage
├── dto/guild/                  enum과 서비스 간 전달 객체
└── screen/GuildScreens.java    연결 화면 GUILDS, MY_GUILDS
backend/src/main/resources/db/migration/V25__guild.sql

frontend/src/
├── app/(user)/guilds/page.tsx              길드 찾기
├── app/(user)/guilds/[id]/page.tsx         길드 화면 (채널, 채팅, 길드원, 관리)
├── app/(user)/(signed-in)/my-guilds/page.tsx
├── api/guild.ts, types/guild.ts
└── components/guild/                       만들기·고치기 창, 채널 목록, 채팅, 길드원 목록, 신청 목록
```

## 흐름

- 길드원이 되는 길: Application이 `GuildMemberService.admit(guildId, userId, via)`를 부른다. 서비스는 길드 락 → 회원 락 → 확인 → 저장 → 신청·초대 정리 → 안내 메시지를 한 트랜잭션에서 한다. Application은 커밋 뒤 실시간 이벤트(`GuildRealtimeEvent`)와 알림을 보낸다
- 메시지: `GuildMessageService.send`가 채널과 길드원을 확인하고 저장한다. 커밋 뒤 `MESSAGE` 이벤트
- 구독: `GuildSubscriptionInterceptor`가 `/topic/guilds/{id}` 구독 때 길드원인지 본다. 나가거나 내보내지면 `GuildSubscriptionRegistry`로 그 회원의 구독을 끊는다
- 탈퇴: `GuildWithdrawalListener`가 탈퇴 이벤트를 받아 `GuildApplication.leaveByWithdrawal`을 부른다

## 다른 스펙에 고칠 것

- `001-admin-menus` FR-007·FR-008 표: 길드, 내 길드 줄
- `007-notifications`: 알림 종류 표에 `GUILD_*` 8종
- `021-member-suspension`: 허용 목록에 길드 나가기, 내 길드 신청 취소
- `018-member-withdrawal` FR-017: 길드 정리
