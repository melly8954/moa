# Contract: 이력 내보내기 API·파일

**Spec**: [../spec.md](../spec.md) | **Research**: [../research.md](../research.md) R1·R2·R6·R7·R8

세 API는 같은 모양이다. 새 컨트롤러 `ApiAdminHistoryExportController` 하나에 둔다(R7). `@GetMapping`에 `produces`를 두지 않는다. 오류는 모두 지금과 같은 JSON(`ErrorResponse`)이다.

| 경로 | 권한 | 검색 조건 (목록과 같음) |
|---|---|---|
| `GET /api/v1/admin/action-histories/export` | `ADMIN_ACTION_HISTORY_READ` | `from`, `to`, `actionType`, `actorLoginId`, `targetLoginId`, `targetUserId` |
| `GET /api/v1/admin/login-histories/export` | `LOGIN_HISTORY_READ` | `from`, `to`, `success`, `loginId`, `userId` |
| `GET /api/v1/admin/purge-logs/export` | `PURGE_LOG_READ` | `from`, `to`, `target` |

## 쿼리

| 이름 | 형식 | 뜻 |
|---|---|---|
| `format` | `xlsx`, `pdf` (필수, 대소문자 무시) | 형식. 없거나 다른 값이면 400 V001 |
| (검색 조건) | 목록 API와 같다 | 모두 선택. 함께 주면 AND. `page`·`size`는 받지 않는다(줘도 무시) |

## 200

| 헤더 | 값 |
|---|---|
| `Content-Type` | 엑셀 `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`, PDF `application/pdf` |
| `Content-Disposition` | `attachment; filename="{history}-{yyyyMMdd-HHmm}.{xlsx\|pdf}"` (Asia/Seoul, 예 `login-histories-20261227-1830.pdf`) |

본문은 파일 바이트. 0줄이면 머리 정보와 칸 이름 줄만 있는 파일이다(spec FR-007).

`Access-Control-Expose-Headers`에 `Content-Disposition`을 더한다(R6, 공용 `SecurityConfig`).

## 오류

| 상황 | 응답 | 기록 |
|---|---|---|
| 로그인 안 함 | 401 A001 | 없음 |
| 그 이력의 조회 권한 없음 (회원 포함) | 403 A005 | 없음 |
| `format` 없음·잘못됨, `from` > `to` | 400 V001 | 없음 |
| 줄 수가 한도를 넘음 (엑셀 10,000, PDF 2,000) | 400 `B801` "한 번에 받을 수 있는 줄 수를 넘었습니다." | 없음 |
| 파일 만들기 실패, 기록 실패 | 500 S001 | 없음 (파일도 없다) |

`B801`은 새 코드다(`ErrorCode.HISTORY_EXPORT_TOO_MANY_ROWS`). 기능마다 백 단위 대역이고 B8xx는 비어 있다(`B6xx` 길드, `B7xx` 숏폼, 025 금칙어는 `B901`로 옮긴다). 구현 PR 직전에 dev의 `ErrorCode`를 다시 보고, 겹치면 다음 빈 번호로 올린다.

## 파일

### 머리 정보 (엑셀 맨 위 다섯 줄 + 빈 줄, PDF 첫 쪽 위)

| 줄 | 이름 | 예 |
|---|---|---|
| 1 | 이력 | 접속 이력 |
| 2 | 조건 | 기간 2026-12-01 ~ 2026-12-27, 결과 실패, 아이디 kim (없으면 "전체") |
| 3 | 만든 시각 | 2026-12-27 18:30:05 (Asia/Seoul) |
| 4 | 만든 관리자 | admin |
| 5 | 줄 수 | 12 |

### 칸

칸 이름과 값은 화면과 같은 문구다. 괄호는 `ko.json` 키(서버 `HistoryExportLabels`가 같은 값을 갖고 `HistoryExportLabelsTest`가 맞춰 본다, R8). 시각은 `yyyy-MM-dd HH:mm:ss`(Asia/Seoul). 숫자 자리표시는 `{이름, number}`로 써 화면과 파일 모두 천 단위 쉼표를 붙인다(2026-12-27, 구현 때 정함). PDF 너비는 비율.

**작업 이력** (`adminActionHistory`)

| 칸 | 값 | PDF 너비 |
|---|---|---|
| 작업 시각 (`createdAt`) | 시각 | 14 |
| 작업 종류 (`actionType`) | `actionTypes.*` | 12 |
| 대상 계정 (`target`) | 아이디 닉네임#태그. 대상 없는 기록은 빈칸(금칙어 작업은 화면처럼 키워드·일괄 등록 수). 파기면 `purgedAccount` | 18 |
| 작업자 (`actor`) | 아이디. 대상과 같으면 `self`. 파기면 `purgedAccount` | 12 |
| 사유 (`reason`) | 글. 없으면 빈칸 | 20 |
| 세부 (`details`) | 화면 `details`와 같은 문장(`suspensionTypes`, `suspensionPeriods`, `restoreLocks`, `detail.*`, 025 금칙어, 026 내려받기) | 24 |

**접속 이력** (`loginHistory`)

| 칸 | 값 | PDF 너비 |
|---|---|---|
| 접속 시각 (`createdAt`) | 시각 | 16 |
| 아이디 (`loginId`) | 입력한 아이디 | 16 |
| 결과 (`result`) | `succeeded`, 아는 실패 코드면 `failure.{code}`, 모르는 코드면 `failedWithCode`, 코드 없으면 `failed` | 18 |
| IP (`ip`) | 그대로 | 14 |
| 기기 (`device`) | 종류 · OS · 브라우저 | 36 |

**파기 이력** (`purgeLog`)

| 칸 | 값 | PDF 너비 |
|---|---|---|
| 파기 시각 (`createdAt`) | 시각 | 20 |
| 대상 (`target`) | `targets.*` | 30 |
| 건수 (`count`) | 숫자 (엑셀은 숫자 칸) | 10 |
| 방법 (`method`) | `methods.*` | 20 |
| 처리자 (`actor`) | `actors.*` | 20 |

### 쪽 (PDF)

가로 A4, 글꼴 Noto Sans KR 8pt(포함), 칸 이름 줄은 회색 배경으로 쪽마다 반복, 아래 가운데 "n / 전체".

### 엑셀

시트 하나(이름은 이력 이름), 칸 이름 줄은 굵게·틀 고정, 칸 너비는 내용에 맞춘 고정 값(스트리밍이라 자동 맞춤을 쓰지 않는다).

## 작업 이력 목록 응답 (023, 더함)

`AdminActionHistoryListResponse`에 칸 하나를 더한다. 내려받기 기록이 아니면 `null`.

```json
{
  "actionType": "HISTORY_EXPORT",
  "target": null,
  "historyExport": {
    "history": "LOGIN_HISTORY",
    "format": "XLSX",
    "conditions": { "from": "2026-12-01", "to": "2026-12-27", "success": false, "loginId": "kim" },
    "rowCount": 12
  }
}
```

작업 종류 거르기(`actionType`)에 `HISTORY_EXPORT`를 쓸 수 있다.
