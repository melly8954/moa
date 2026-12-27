# Contract: 화면 (026-history-export)

**Spec**: [../spec.md](../spec.md) | **Research**: [../research.md](../research.md) R1·R6·R12·R14

문구는 `ko.json`에 키를 더한다(공용, 더하기만). 세 화면은 같은 부품 `ExportMenu`(`src/components/admin/export-menu.tsx`, 새)를 `ListPage`의 `actions`에 둔다.

| 화면 | 대상 | 바뀜 | AC |
|---|---|---|---|
| 작업 이력 `/admin/action-histories` (023, jeonggi4007) | `ADMIN_ACTION_HISTORY_READ` | 위에 "내려받기" 메뉴. 작업 종류 거르기에 "이력 내려받기". 대상 칸은 빈칸, 세부 칸은 "접속 이력 · 엑셀 · 12줄" 한 줄 + 조건 글(파일 머리 정보와 같은 글) | US1-AC1~AC3·AC6, US2-AC1~AC3 |
| 접속 이력 `/admin/login-histories` (005, haily) | `LOGIN_HISTORY_READ` | 위에 "내려받기" 메뉴. 그 밖은 그대로 | US1-AC4 |
| 파기 이력 `/admin/purge-logs` (013, haily) | `PURGE_LOG_READ` | 위에 "내려받기" 메뉴. 그 밖은 그대로 | US1-AC5 |

## 내려받기 메뉴 (`ExportMenu`)

- 단추 "내려받기"(`Download` 아이콘) → 드롭다운 "엑셀(.xlsx)", "PDF"
- 누르면 지금 검색 조건(`useListSearch`의 `params`에서 `page`·`size`를 뺀 것)과 형식으로 API를 부르고, 받은 파일을 응답의 이름으로 저장한다(`src/lib/download.ts`)
- 받는 동안 단추는 꺼지고 "만드는 중…"
- 성공: 토스트 "내려받았어요". 줄 수는 보이지 않는다(응답 본문이 파일이라 줄 수가 없고, 화면 목록의 전체 건수는 받는 사이에 달라질 수 있다)
- `B801`: 토스트 "한 번에 받을 수 있는 줄 수를 넘었어요. 엑셀은 10,000줄, PDF는 2,000줄까지예요. 기간이나 조건을 좁혀 주세요."(수치는 `EXPORT_MAX_ROWS`)
- 그 밖의 오류: 지금 목록 화면의 오류 토스트와 같다

## 문구 (`ko.json` 새 키)

- `historyExport.button`: "내려받기"
- `historyExport.xlsx`: "엑셀(.xlsx)"
- `historyExport.pdf`: "PDF"
- `historyExport.pending`: "만드는 중…"
- `historyExport.done`: "내려받았어요"
- `historyExport.tooManyRows`: "한 번에 받을 수 있는 줄 수를 넘었어요. 엑셀은 {xlsx}줄, PDF는 {pdf}줄까지예요. 기간이나 조건을 좁혀 주세요."
- `historyExport.histories.ACTION_HISTORY`·`LOGIN_HISTORY`·`PURGE_LOG`: "작업 이력"·"접속 이력"·"파기 이력"
- `historyExport.formats.XLSX`·`PDF`: "엑셀"·"PDF"
- `historyExport.all`: "전체"
- 파일 머리 정보 이름(R6): `historyExport.header.history`·`conditions`·`createdAt`·`createdBy`·`rowCount` ("이력"·"조건"·"만든 시각"·"만든 관리자"·"줄 수")
- `adminActionHistory.actionTypes.HISTORY_EXPORT`: "이력 내려받기"
- `adminActionHistory.detail.historyExport`: "{history} · {format} · {rowCount}줄"

서버 `HistoryExportLabels`는 머리 정보 이름·이력 이름·형식 이름·"전체"도 같은 값을 갖는다(R8 맞춤 테스트).

## 접근성·좁은 화면

- 메뉴는 키트 드롭다운(`components/ui/dropdown-menu`)이라 키보드로 열고 고른다. 단추에 보이는 글이 있어 따로 `aria-label`이 필요 없다
- 받는 중에는 `aria-busy`. 토스트는 지금처럼 알림 영역에 읽힌다
- 관리 셸은 키트 모양 그대로다. 좁은 화면에서 `actions`가 줄 바꿈되는 것은 키트 `ListPage` 규칙을 따른다
