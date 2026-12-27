# Contract: 관리자 작업 이력 API·화면

**Spec**: [../spec.md](../spec.md) | **Research**: [../research.md](../research.md) R8·R10

## GET /api/v1/admin/action-histories

작업 이력 목록. 권한 `ADMIN_ACTION_HISTORY_READ` (`@RequirePermission`). 보기만 한다.

### 조건 (모두 선택, 함께 주면 AND)

| 이름 | 형식 | 뜻 |
|---|---|---|
| `from` | `YYYY-MM-DD` | 시작일 (포함) |
| `to` | `YYYY-MM-DD` | 종료일 (포함) |
| `actionType` | `SUSPEND` … `UNLOCK`, `LOGIN_FAILURE_UNLOCK`, `WITHDRAWAL_REQUEST`, `WITHDRAWAL_CANCEL` | 작업 종류 하나 |
| `actorLoginId` | 문자열 | 작업 때 작업자 아이디와 정확히 같음 |
| `targetLoginId` | 문자열 | 작업 때 대상 아이디와 정확히 같음 |
| `targetUserId` | 숫자 | 대상 계정 ID (드로어 링크) |
| `page` | 0부터 | 기본 0 |
| `size` | 1~100 | 기본 20 |

정렬은 늘 작업 시각 최신순(같으면 `id` 큰 것 먼저).

### 200

`PageResponse<AdminActionHistoryListResponse>`

```json
{
  "content": [
    {
      "id": 41,
      "createdAt": "2026-12-14T10:15:30.123456",
      "actionType": "SUSPENSION_CHANGE",
      "actor": { "userId": 1, "loginId": "admin" },
      "target": { "userId": 10, "loginId": "kim_user", "nickname": "킴", "nicknameTag": "0421" },
      "reason": "반복 욕설",
      "details": {
        "suspensionType": "ACCESS_BLOCKED",
        "suspensionPeriod": "PERMANENT",
        "suspensionEndsAt": null,
        "previousSuspensionType": "READ_ONLY",
        "previousSuspensionPeriod": "DAYS_7",
        "restoreLock": null
      }
    }
  ],
  "page": 0, "size": 20, "totalElements": 1, "totalPages": 1
}
```

- 파기로 지운 값은 `null`이다: 대상 계정 `loginId`·`nickname`·`nicknameTag`, `reason`, 작업자 `loginId`
- 프로필이 없는 계정은 `nickname`·`nicknameTag`가 `null`이다
- `details`의 칸은 작업 종류마다 다르다 ([../data-model.md](../data-model.md) "작업 종류별로 채우는 칸")

### 오류

| 상황 | 상태 | 코드 |
|---|---|---|
| 로그인 안 함 | 401 | 기존 인증 오류 |
| 권한 없음 | 403 | 기존 권한 오류 (`001` FR-003) |
| `from`이 `to`보다 늦음, 형식이 틀림, `size` 범위 밖 | 400 | V001 |

고치거나 지우는 API는 없다. 같은 주소의 POST·PUT·PATCH·DELETE는 405다(US3-AC5).

## 화면 `/admin/action-histories`

- 관리 메뉴 "운영 > 작업 이력"(파기 이력 다음). 연결 화면 `ADMIN_ACTION_HISTORIES`
- 머리 설명(FR-015): "관리자가 계정에 한 정지·삭제·복구·잠금을 1년 동안 보여요. 고치거나 지울 수 없어요. 회원의 정지 이력은 사용자 관리에서 봐요." ("사용자 관리"는 `/admin/users` 링크)
- 검색 조건: 기간(`PeriodFilter`, 처음 기간은 접속 이력·파기 이력과 같다), 작업 종류(`SelectFilter`, 선택지 10개라 선택 상자. 2026-12-27 "로그인 실패 잠금 풀기", "탈퇴 신청"·"탈퇴 취소"를 더함), 작업자 아이디, 대상 계정 아이디. 조건과 쪽은 주소에 둔다
- 대상 계정 칩: 주소에 `targetUserId`가 있으면 "대상 계정: {targetLabel}" 칩을 보이고, 지우면 `targetUserId`·`targetLabel`이 주소에서 빠진다. `targetLabel`은 표시용이고 API에 보내지 않는다
- 칸: 작업 시각(초까지) · 작업 종류 · 대상 계정("아이디 · 닉네임#태그", 아이디가 없으면 "파기된 계정") · 작업자(아이디, 없으면 "파기된 계정". 2026-12-27: 작업자가 대상과 같은 계정이면 "본인") · 사유(없으면 "-") · 세부(아래)
- 세부 글:
  - 정지: "읽기 전용 · 7일 · 2026-12-21 10:15까지" (끝 시각은 표의 다른 시각처럼 `formatDateTime`) (영구는 "영구")
  - 정지 변경: "읽기 전용 · 7일 → 접속 차단 · 영구"
  - 정지 해제: "푼 정지: 읽기 전용 · 7일"
  - 복구: "잠금 없음" / "잠금도 함께 풂" / "잠금은 그대로 둠"
  - 관리자 삭제·잠금·잠금 해제·로그인 실패 잠금 풀기·탈퇴 신청: "-"
  - 탈퇴 취소: 관리자가 했으면 복구와 같은 잠금 처리 글, 회원 스스로면 "-"
- 고치기·지우기 단추가 없다

## 사용자 관리 드로어 링크

- `user-drawer.tsx`: `ADMIN_ACTION_HISTORY_READ`가 있을 때만 "이 계정의 작업 이력 보기"
- 주소: `/admin/action-histories?targetUserId={id}&targetLabel={loginId}&from={오늘-365일}&to={오늘}` (FR-014, 기간은 보관 기간 전체)
- 기록이 없는 계정도 링크가 보이고 빈 목록이 열린다
