# Research: 이력 내보내기 (history-export)

**Date**: 2026-12-27 | **Spec**: [spec.md](./spec.md)

코드는 `origin/dev` 28ad209 기준으로 읽었고, 025(금칙어)는 그때 병합 전이라 `feat/025-forbidden-words`의 작업 이력 표·코드를 함께 읽었다. 025는 그 뒤 dev에 병합됐다(PR #211, d0a50f9, 마지막 마이그레이션 `V29`). 결정 1~9는 2026-12-27 사용자가 미리 정한 것이고, 결정 10·11(R10·R6)은 plan을 쓴 뒤 2026-12-27 사용자가 정했다 ([plan.md](./plan.md) "plan 결정").

## R1. 최대 줄 수 (결정 1)

- **Decision**: 한 번에 엑셀 10,000줄, PDF 2,000줄까지 준다. 먼저 조건에 맞는 줄 수를 세고(목록과 같은 조건, 각 Service의 기존 `getPage(…, PageRequest.of(0, 1))`의 `totalElements`), 넘으면 파일을 만들지 않고 `B801`(400, "한 번에 받을 수 있는 줄 수를 넘었습니다.")로 막는다. `ErrorCode`는 기능마다 백 단위 대역을 쓴다(B1xx 파티, B6xx 길드, B7xx 숏폼 등). 026은 비어 있는 B8xx를 쓴다. 025 금칙어의 겹침 코드는 B601에서 B901로 옮긴다(길드 B601과 겹쳤다, 2026-12-27 `fix/025-error-code-dup`) 기록은 남기지 않는다(spec FR-006·FR-011). 수치는 `HistoryExportService`의 상수 한곳과 프론트 `src/lib/download.ts`의 `EXPORT_MAX_ROWS` 한곳에 둔다. 바꾸면 둘을 함께 바꾼다(025 `BLOCKED_MESSAGE`와 같은 짝)
- **Rationale**: PDF는 줄마다 글꼴 글리프·표 칸을 그려 엑셀보다 무겁고, 2,000줄이면 가로 A4로 약 70쪽이다. 엑셀 10,000줄은 스트리밍으로 메모리 걱정이 없고 파일이 1~2MB 안이다. 수치를 응답 본문에 싣지 않는 것은 지금 오류 응답(`ErrorResponse`)에 값 칸이 없어서다. 화면은 형식을 알고 있으므로 자기 상수로 "엑셀은 10,000줄, PDF는 2,000줄까지"를 보인다
- **Alternatives considered**: 한도를 넘으면 앞쪽 한도만큼만 잘라 주기 → 사본인데 일부만 담기고, 받은 사람이 모를 수 있다. spec이 막으라고 했다. 한도를 설정(`application.yaml`)으로 → 프론트 상수와 어긋나기 쉽고 바꿀 일이 드물다

## R2. 처리 방식: 동기, 1,000줄씩 키셋으로 읽어 쓰기 (결정 2·9)

- **Decision**: 요청 한 번에 만들어 바로 내려보낸다. 순서(`HistoryExportApplication`):
  1. 시작 시각 `startedAt`을 잡는다. 이후 모든 읽기는 `created_at <= startedAt`으로 묶어, 받는 동안 생긴 기록이 섞이지 않게 한다
  2. 줄 수를 센다(R1). 넘으면 `B801`
  3. 표 쓰기(`XlsxTableWriter`/`PdfTableWriter`)를 열고 머리 정보·칸 이름을 쓴다
  4. 1,000줄씩 읽어 쓴다. 덩어리마다 읽기 전용 `TransactionTemplate`을 따로 열고 닫아, 읽은 엔터티가 영속성 컨텍스트에 쌓이지 않게 한다(`open-in-view: false`). 다음 덩어리는 앞 덩어리 마지막 줄의 `(created_at, id)`보다 앞선 것(`created_at < c or (created_at = c and id < i)`)을 같은 최신순으로 읽는다
  5. 파일을 끝까지 만든다(바이트). 실제로 쓴 줄 수를 센다
  6. 새 트랜잭션에서 작업 이력 `HISTORY_EXPORT`를 남긴다(줄 수 = 실제로 쓴 수)
  7. 커밋되면 컨트롤러가 파일을 내려보낸다
  - 5에서 실패하면 기록하지 않는다. 6에서 실패하면 오류 응답(JSON)이고 파일은 없다(spec FR-010)
- **Rationale**: 목록과 같은 정렬(`created_at desc, id desc`)이고, 세 표 모두 `created_at` 인덱스가 있어 키셋이 쪽 번호(offset)보다 뒤쪽 덩어리에서 느려지지 않는다. offset은 한 트랜잭션 스냅숏 안에서만 겹침·빠짐이 없는데, 그러려면 10,000개 엔터티가 한 영속성 컨텍스트에 쌓인다. `startedAt` 경계로 정리기(지우기)·새 기록(넣기) 모두에 흔들리지 않는다. 만든 파일은 엑셀 1~2MB, PDF 수 MB라 바이트로 들고 있어도 된다. 파일을 다 만든 뒤 기록해야 FR-010의 "파일을 만들지 못하면 기록하지 않는다"가 지켜진다
- **Alternatives considered**: `StreamingResponseBody`로 쓰면서 보내기 → 보내기 시작한 뒤에는 기록 실패를 알릴 수 없다(헤더가 이미 나감). 큰 파일 비동기(만들어 두고 알림) → 나중(spec 범위 밖, 결정 2). 한 트랜잭션 + offset → 위 메모리 문제

## R3. 엑셀 라이브러리: Apache POI `SXSSFWorkbook` (결정 3)

- **Decision**: `org.apache.poi:poi-ooxml`의 `SXSSFWorkbook(100)`으로 쓴다(100줄만 메모리, 나머지는 임시 파일). 끝나면 `dispose()`로 임시 파일을 지운다. 판은 구현 때 Maven Central의 최신 5.5.x를 고른다(2026-11 기준 5.5.1. 6.0이 나왔으면 Spring Boot 4.1과 함께 되는지 보고 고른다). 구현(2026-12-27)은 5.5.1을 쓴다. 5.5.x에서 `dispose()`는 폐기 예정이라 `close()`가 임시 파일을 지운다
- **Rationale**: 엑셀 형식을 가장 넓게 지원하고, 스트리밍으로 10,000줄도 메모리를 거의 쓰지 않는다. 라이선스 Apache-2.0. 대신 의존성이 크다(아래 표)

| 후보 | 라이선스 | 크기(대략, 의존성 포함) | 스트리밍 | 판단 |
|---|---|---|---|---|
| Apache POI `poi-ooxml` (SXSSF) | Apache-2.0 | 약 15~20MB (`poi`, `poi-ooxml`, `poi-ooxml-lite`, `xmlbeans`, `commons-compress`·`commons-io`·`commons-collections4`·`commons-math3` 등) | 됨(임시 파일) | **고름** (결정 3). 쓰기·읽기 모두 되어 인수 테스트도 같은 라이브러리로 연다 |
| fastexcel (`org.dhatim:fastexcel`) | Apache-2.0 | 약 0.2MB | 됨 | 가볍지만 읽기는 따로(`fastexcel-reader`) 두어야 하고 서식이 적다. 크기가 문제가 되면 다시 본다 |
| POI `XSSFWorkbook` (스트리밍 없음) | Apache-2.0 | POI와 같음 | 안 됨 | 10,000줄을 다 메모리에 둔다. 버림 |

- 크기는 jar 묶음 기준 어림이다. 구현 PR에서 `./gradlew dependencies`와 bootJar 크기 변화를 재어 PR 설명에 적는다

## R4. PDF 라이브러리: OpenPDF (결정 3)

- **Decision**: `com.github.librepdf:openpdf`. 판은 구현 때 Maven Central의 최신 3.0.x(2026-11 기준 3.0.6)를 고른다. 구현(2026-12-27)은 3.0.8을 쓴다(4.x는 Java 25가 필요하다). 3.0부터 패키지가 `com.lowagie`에서 `org.openpdf`로 바뀌었다. 표는 `PdfPTable`(`setHeaderRows(1)`로 쪽마다 머리줄 반복), 쪽 번호는 페이지 이벤트(`PdfPageEventHelper`)로 "n / 전체"를 쓴다
- **Rationale**: 표·머리줄 반복·쪽 이벤트가 들어 있어 코드가 짧다. 라이선스는 MPL-2.0 또는 LGPL-2.1+ 둘 중 고르는 이중 라이선스로, 고치지 않은 라이브러리를 의존성으로 쓰는 데 걸림이 없다. moa는 MPL-2.0으로 쓴다(바꾼 소스를 배포하지 않으면 공개 의무가 없다). jar가 작다
- **Alternatives considered**:

| 후보 | 라이선스 | 크기(대략) | 표·머리줄 반복 | 판단 |
|---|---|---|---|---|
| OpenPDF | MPL-2.0 또는 LGPL-2.1+ | 약 1~2MB | 있음 | **고름** |
| Apache PDFBox 3 | Apache-2.0 | 약 4~5MB (`pdfbox`, `fontbox`, `pdfbox-io`) | 없음(좌표로 직접 그림, 표는 직접 또는 다른 라이브러리) | 라이선스는 가장 편하지만 표·쪽 나눔을 직접 짜야 한다 |
| iText 7/8 | AGPL-3.0 또는 상용 | - | 있음 | AGPL이라 쓰지 않는다 |
| OpenHTMLtoPDF (HTML → PDF) | LGPL-2.1 | PDFBox 포함 약 6MB+ | CSS로 | 템플릿은 편하지만 무겁고 의존성이 많다 |

## R5. PDF 글꼴과 쪽 모양 (결정 4)

- **Decision**: Noto Sans KR 정적 TTF(Regular 한 벌)를 `backend/src/main/resources/fonts/NotoSansKR-Regular.ttf`에 두고, 라이선스 전문을 `fonts/OFL.txt`로 함께 둔다(SIL OFL 1.1은 글꼴과 함께 라이선스를 배포하라고 한다). OpenPDF에 `Identity-H`, 포함(embedded)으로 올리면 쓴 글자만 부분 집합으로 들어간다. 쪽은 가로 A4, 여백 좁게, 글자 8pt, 칸 너비는 이력마다 비율로 정한다(contracts "칸"). 머리 정보는 첫 쪽 위, 칸 이름 줄은 쪽마다 반복, 아래 가운데에 "n / 전체"
- **Rationale**: 기본 PDF 글꼴에는 한글이 없다. Noto CJK의 OTF(CFF 윤곽)는 OpenPDF에서 부분 집합 포함이 안정적이지 않아 TrueType 윤곽인 TTF를 쓴다. 파일은 수 MB라 저장소·jar가 그만큼 커진다. 굵은 글꼴은 머리줄에도 쓰지 않아(배경색으로 구별) 한 벌만 둔다. 구현(2026-12-27): Google Fonts는 가변 TTF만 주어 fontTools `instancer`로 굵기 400 정적 판을 만들었다. 출처·명령은 `fonts/README.md`. bootJar는 약 80.9MB → 104.8MB
- **Alternatives considered**: 서버 OS 글꼴 쓰기 → 배포 환경마다 다르다. 가변 글꼴(VF) → OpenPDF가 가변 축을 다루지 못한다. 굵은 글꼴 추가 → 수 MB가 더 늘어난다
- 구현 때 확인: `PdfTableWriterTest`가 한글이 든 PDF를 만들어 `PdfTextExtractor`로 같은 글이 나오는지, 글꼴이 포함됐는지 본다

## R6. 파일 안 머리 정보, 파일 이름, 헤더 (결정 5·6)

- **Decision**:
  - 머리 정보(엑셀은 맨 위 다섯 줄 뒤 빈 줄 하나, 그다음 표. PDF는 첫 쪽 위):
    1. 이력 이름 ("작업 이력", "접속 이력", "파기 이력")
    2. 조건 ("기간 2026-12-01 ~ 2026-12-27, 결과 실패, 아이디 kim". 조건이 없으면 "전체")
    3. 만든 시각 ("2026-12-27 18:30:05 (Asia/Seoul)")
    4. 만든 관리자 아이디
    5. 줄 수
  - 시각은 파일 안 모든 칸에서 Asia/Seoul, 화면과 같은 `yyyy-MM-dd HH:mm:ss`(`frontend/src/lib/format.ts` `formatDateTime`, 초 포함)
  - 파일 이름: `{history}-{yyyyMMdd-HHmm}.{xlsx|pdf}`. `{history}`는 목록 경로 끝과 같은 `action-histories`, `login-histories`, `purge-logs`. 시각은 Asia/Seoul의 만든 시각. 예: `action-histories-20261227-1830.xlsx`. 한글을 쓰지 않는다
  - 응답: `Content-Type` 엑셀 `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`, PDF `application/pdf`. `Content-Disposition: attachment; filename="…"`(025와 같이 `ContentDisposition.attachment()`)
  - 프론트는 `Content-Disposition`에서 이름을 읽는다. 백엔드 CORS 설정(`SecurityConfig` `setExposedHeaders`)에 `Content-Disposition`을 더한다(결정 11, 공용, 기존 줄 1 변경, 구현 PR 설명에 따로 적는다). 이름을 못 읽으면 프론트가 같은 규칙으로 만든다
- **Rationale**: 사본만 보고도 무엇을 언제 누가 받았는지 알아야 한다(spec FR-004). 영문 이름은 브라우저·OS마다 깨지지 않는다. 이름 규칙을 서버 한곳에 두면 시각이 화면과 1분 어긋날 일이 없다
- **Alternatives considered**: 025처럼 프론트가 이름을 만든다 → 공용 파일을 안 건드리지만 규칙이 두 곳이 된다. 머리 정보를 엑셀 두 번째 시트에 → 표만 복사하기는 좋지만 첫 화면에 안 보인다

## R7. API 자리: 새 컨트롤러 하나, 목록 경로 옆에 `/export` (결정 7)

- **Decision**: `ApiAdminHistoryExportController`(새, `controller/v1/admin/historyexport`) 하나에 세 메서드를 둔다. 경로는 각 목록 API 옆이다:
  - `GET /api/v1/admin/action-histories/export` — `@RequirePermission(ADMIN_ACTION_HISTORY_READ)`
  - `GET /api/v1/admin/login-histories/export` — `@RequirePermission(LOGIN_HISTORY_READ)`
  - `GET /api/v1/admin/purge-logs/export` — `@RequirePermission(PURGE_LOG_READ)`
  - 쿼리는 목록과 같은 검색 조건 + `format=xlsx|pdf`(필수). `page`·`size`는 받지 않는다. 검색 조건 요청 DTO는 목록의 것(`AdminActionHistorySearchRequest`, `LoginHistorySearchRequest`, `PurgeLogSearchRequest`)을 그대로 받고, `format`은 따로 `@RequestParam ExportFormat`이다
  - `@GetMapping`에 `produces`를 두지 않는다. 두면 권한 오류(A005)·V001·B801의 JSON 응답을 만들지 못한다(025 `dd77f32`에서 고친 문제). OpenAPI의 200 형식은 `@ApiResponse(content = …)`로 적는다
- **Rationale**: Spring은 같은 경로 앞부분을 다른 컨트롤러가 나눠 가질 수 있다. 새 컨트롤러에 모으면 haily의 `ApiAdminLoginHistoryController`·`ApiAdminPurgeLogController`를 고치지 않는다. 권한은 메서드에 붙인다(`@RequirePermission`은 메서드에도 붙는다)
- **Alternatives considered**: 각 컨트롤러에 메서드 더하기 → haily 파일이 둘 더 바뀐다. 한 경로 `/api/v1/admin/history-exports/{history}` → 권한을 경로 값마다 갈라야 하고, 사용자 결정(목록 옆)과 다르다

## R8. 칸과 문구: 서버 문구 표 + `ko.json` 맞춤 테스트

- **Decision**: 파일의 칸 이름과 값 문구(작업 종류, 정지 종류·기간, 복구 잠금, 금칙어 종류·처리 방식, 접속 결과와 실패 이름, 파기 대상·방법·처리자, "파기된 계정", "본인")를 `HistoryExportLabels`(`service/historyexport`) 한곳에 둔다. 단위 테스트 `HistoryExportLabelsTest`가 `frontend/messages/ko.json`을 읽어 같은 키의 값과 같은지 본다(키 이름은 contracts "칸"). 작업 이력 세부 문장은 화면 `action-histories/page.tsx`의 `details`와 같은 모양으로 만든다
- **Rationale**: 파일은 서버에서 만들고 화면 문구는 프론트 `ko.json`에 있다. 문구를 서버에 다시 적을 수밖에 없는데, 어긋나면 사본과 화면이 다르게 읽힌다. 맞춤 테스트가 어긋남을 PR에서 잡는다
- **Alternatives considered**: 서버가 빌드 때 `ko.json`을 읽어 쓰기 → 백엔드가 프론트 파일 위치에 기대고, 배포 묶음에 넣어야 한다. 프론트에서 파일 만들기 → 개인정보 대량을 브라우저로 다 내려받아야 하고, 10,000줄 PDF는 브라우저에서 무겁다

## R9. 023 표: 작업 종류 하나와 칸 넷, `V30` (결정 8)

- **Decision**: `AdminActionType.HISTORY_EXPORT` 하나를 더한다. 025가 금칙어 세부를 칸으로 둔 것처럼 `tb_admin_action_history`에 칸 넷을 더한다: `export_history`(`ACTION_HISTORY`·`LOGIN_HISTORY`·`PURGE_LOG`), `export_format`(`XLSX`·`PDF`), `export_conditions`(조건 JSON 글), `export_row_count`(줄 수). 대상·사유 칸은 모두 NULL(025가 연 대상 없는 기록). 025의 칸(`forbidden_word` … `bulk_skipped_count`)은 건드리지 않고, 새 칸은 그 뒤(`bulk_skipped_count` 다음)에 둔다. 마이그레이션은 `V30__history_export.sql`(025의 `V29` 다음). 구현 PR 직전에 dev를 합쳐 번호를 다시 보고 `scripts/check-migration-numbers.sh`로 확인한다 ([data-model.md](./data-model.md))
- **Rationale**: 025가 정한 방식(세부는 종류별 칸, 쓰지 않는 칸은 NULL)과 같아야 목록 응답·화면이 한 모양이다. 조건은 이력마다 칸이 달라(작업 이력 6개, 접속 4개, 파기 2개) 칸으로 펼치면 열이 열 개 넘게 는다. 조건은 보여 주기만 하고 검색하지 않으므로 JSON 글 한 칸이면 된다
- **Alternatives considered**: 조건도 칸으로 펼치기 → 열이 많고 다른 이력에 조건이 생길 때마다 표가 바뀐다. 세부 전체를 JSON 한 칸 → 025 방식과 달라진다
- 025와 겹침: 025는 `target_user_id` NULL 허용과 금칙어 칸 8개를 `V29`에서 연다. 026은 그 뒤에만 더한다. `AdminActionRecord`·`AdminActionDetails`·응답 DTO도 025가 더한 생성 메서드·칸 뒤에 더한다. 025는 dev에 병합됐다(d0a50f9)

## R10. 조건에 든 아이디와 계정 파기 (결정 10)

- **문제**: 조건 JSON에 아이디가 들어갈 수 있다(작업 이력의 `actorLoginId`·`targetLoginId`, 접속 이력의 `loginId`). 023 SC-004는 "파기된 계정의 아이디가 작업 이력 어디에도 남지 않는다"이고, 지금 파기 때 지우기(`AdminActionHistoryWriter.eraseAccount(userId)`)는 계정 번호로 대상·작업자 칸만 지운다. 조건 속 아이디는 계정 번호로 찾을 수 없다
- **Decision** (2026-12-27 사용자): 계정 파기 때 그 계정의 아이디(파기 직전 값)를 받아, `export_conditions`의 아이디 값이 같은 행에서 그 값만 `"(파기된 계정)"`으로 바꾼다(MariaDB `JSON_VALUE`·`JSON_REPLACE`). 계정 번호 조건(`targetUserId`, `userId`)은 지금 대상·작업자 계정 번호처럼 남긴다. 파기 흐름(`018` `MemberPurgeApplication`)이 `eraseAccount`에 아이디를 함께 넘기도록 `eraseAccount(userId, loginId)`로 넓힌다(jeonggi4007 파일)
- **Alternatives considered**: (가) 조건의 아이디는 기록하지 않고 "아이디 조건 있음"만 남긴다 → 사본이 무엇이었는지 덜 정확하다. (나) 그대로 두고 `docs/privacy.md`에 "조건 속 아이디는 1년 보관"을 적는다 → 023 SC-004와 어긋난다. 접속 이력 자체도 아이디를 1년 남기는 것(`005`)과는 같은 수준이다

## R11. 계층과 도메인 (ArchitectureTest)

| 레이어 | 클래스 | 하는 일 |
|---|---|---|
| Controller | `ApiAdminHistoryExportController` | 권한, 조건·형식 받기, 파일 응답(헤더). `ExportFile`만 받고 엔터티를 모른다 |
| Application | `HistoryExportApplication` | 줄 수 세기 → 한도 확인 → 덩어리 읽기 → 표 쓰기 → 기록. `TransactionTemplate`으로 덩어리마다·기록 때 트랜잭션. 세 도메인 Service와 `AccountSnapshotService`를 부른다 |
| Service | `HistoryExportService` (`historyexport`) | 한도 확인(넘으면 `ServiceException(B801)`), 이력마다 칸 정의와 줄 바꾸기(DTO → 문구), 파일 이름 |
| Service | `LoginHistoryService.getChunk`, `PurgeLogService.getChunk`, `AdminActionHistoryService.getChunk` | 자기 Reader의 `findChunk`를 불러 DTO로 |
| Reader | `LoginHistoryReader.findChunk`, `PurgeLogReader.findChunk`, `AdminActionHistoryReader.findChunk` | 목록과 같은 조건 + `created_at <= startedAt` + 키셋 + `limit` |
| (레이어 밖) | `common/export` `TableWriter`, `XlsxTableWriter`, `PdfTableWriter` | 머리 정보·칸 이름·줄을 받아 파일 바이트로. 이력을 모른다. `AutoCloseable` |
| (문구) | `HistoryExportLabels` (`service/historyexport`) | R8 |

- `@Transactional`은 Application에만 있다(여기서는 `TransactionTemplate`). `ServiceException`은 Service에서만 던진다. Service끼리 부르지 않는다. 컨트롤러는 `LocalDateTime`을 내보내지 않는다(파일 안의 시각은 글이다)
- 기간 오류(V001, from > to)는 줄 수를 셀 때 부르는 기존 `getPage`가 지금처럼 던진다

## R12. 다른 담당 파일

| 담당 | 파일 | 바뀌는 줄 | 왜 |
|---|---|---|---|
| haily (키트 login-history) | `api/repository/reader/loginhistory/LoginHistoryReader.java` | 메서드 `findChunk` 추가 | 덩어리 조회 (R2) |
| haily | `api/service/loginhistory/LoginHistoryService.java` | 메서드 `getChunk` 추가 | 위를 DTO로 |
| haily | `api/repository/reader/purgelog/PurgeLogReader.java` | 메서드 `findChunk` 추가 | R2 |
| haily | `api/service/purgelog/PurgeLogService.java` | 메서드 `getChunk` 추가 | R2 |
| haily | `frontend/src/app/(admin)/admin/login-histories/page.tsx` | import 한 줄, `ListPage`에 `actions={<ExportMenu … />}` 추가 | 내려받기 단추 |
| haily | `frontend/src/app/(admin)/admin/purge-logs/page.tsx` | 위와 같음 | 내려받기 단추 |
| 공용 | `backend/build.gradle` | `poi-ooxml`, `openpdf` 두 줄 추가 | R3·R4 |
| 공용 | `common/config/SecurityConfig.java` | `setExposedHeaders(List.of(LOCATION, TraceIdFilter.HEADER))`에 `CONTENT_DISPOSITION` 하나 (기존 줄 1 변경, 구현 PR 설명에 따로 적는다) | R6 (결정 11) |
| 공용 | `common/exception/ErrorCode.java` | `B801` 한 줄 | R1 |
| 공용 | `frontend/messages/ko.json`, `frontend/src/api/index.ts` | 추가만 | 문구, API |

- 키트 login-history의 엔터티·저장소(`common/helper/loginhistory`)와 haily 컨트롤러·Application·검색 요청 DTO는 바꾸지 않는다
- 구현 PR에서 `.review/026-history-export.patch`로 다른 담당 변경만 모아 보인다

## R13. 테스트 (원칙 II)

- 인수 `HistoryExportAcceptanceTest` (`@Tag("db")`): 세 이력을 JDBC로 준비하고 두 형식으로 받는다. 엑셀은 POI `XSSFWorkbook`으로 열어 머리 정보·칸 이름·줄 수·순서·값을 보고, PDF는 OpenPDF `PdfReader`+`PdfTextExtractor`로 글을 뽑아 본다. 작업 이력 기록, 한도(테스트에서 한도를 넘기는 데이터를 넣는다. PDF 2,001줄), 0줄, 권한을 본다. `@BeforeEach`에 `databaseCleaner.clean()`과 `operator()` 도우미(025 US5-AC7 교훈)
- 단위 `XlsxTableWriterTest`: 머리 정보 다섯 줄 + 빈 줄 + 칸 이름 + 줄, 10,000줄을 써도 `SXSSF` 창 100줄만 메모리에(임시 파일 지움)
- 단위 `PdfTableWriterTest`: 한글 글이 그대로 뽑히고 글꼴이 포함되며, 여러 쪽이면 쪽마다 칸 이름 줄이 있고 "n / 전체"가 있다
- 단위 `HistoryExportLabelsTest`: 서버 문구가 `ko.json`과 같다 (R8)
- 화면 dom `history-export.dom.test.tsx`: 세 화면의 내려받기 메뉴(엑셀·PDF), 지금 조건이 요청에 실리는지, `B801`이면 형식별 한도 안내, 성공 토스트. 작업 이력 화면의 "이력 내려받기" 세부(`admin-action-histories.dom.test.tsx`에 줄 추가)

## R14. 프론트: 내려받기 도우미와 메뉴

- **Decision**: `src/lib/download.ts`(새)에 `saveBlob(blob, name)`, `fileNameFrom(headers)`(R6), `readBlobError(error)`를 둔다. 응답을 `responseType: "blob"`으로 받으면 오류 본문도 Blob이라 지금 `toApiError`가 코드를 읽지 못한다(`src/api/error.ts`). `src/api/history-export.ts`가 Blob 오류를 글로 읽어 `ApiError`로 바꿔 던진다(공용 `client.ts`·`error.ts`는 바꾸지 않는다). 메뉴는 `src/components/admin/export-menu.tsx`(새): "내려받기" 단추 → 드롭다운 "엑셀(.xlsx)", "PDF"
- **Rationale**: 세 화면이 같은 부품을 쓰면 haily 화면 변경이 한 줄로 끝난다. 025 금칙어 화면의 안쪽 `saveBlob`은 이 PR에서 옮기지 않는다(025 병합 뒤 따로)
- 지금 조건은 `useListSearch`의 `params`에서 `page`·`size`를 빼고 쓴다
