# 숏폼 API

모두 `/api/v1/shortforms` 아래다. 목록·상세·영상·썸네일·조회 남기기는 로그인 없이 부른다. 관리자·운영자 계정은 올리기·좋아요가 403 A701이다 (FR-005). 요청·응답 전체는 `/v3/api-docs`가 기준이다.

| 요청 | 누가 | 응답 | 오류 | AC |
|---|---|---|---|---|
| `POST /shortforms` multipart `file`, `gameCode`, `positionCode?`, `description` | 회원 | 201 ShortformDetail (`status=PROCESSING`) | V001(칸), B701(형식), B702(길이 3~60초), B703(200MB), B704(하루 10개), A701 | US1-AC1, AC3, AC5~AC7 |
| `GET /shortforms?tab=LATEST\|POPULAR&gameCode&positionCode&cursor&size=18` | 누구나 | 200 `{items: [ShortformSummary], nextCursor}` | V001 | US2-AC1, AC2, AC4~AC6, US6-AC1·AC2 |
| `GET /shortforms/me?cursor&size` | 회원 | 200 `{items: [ShortformSummary + status], nextCursor}` 모든 상태 | | US1-AC1, US5-AC1 |
| `GET /shortforms/{id}` | 누구나 (처리 중·실패는 올린 사람만) | 200 ShortformDetail | R001 | US3-AC7, US5-AC3 |
| `PUT /shortforms/{id}` `{gameCode, positionCode?, description}` | 올린 사람 | 200 ShortformDetail | A702, V001 | US5-AC2, AC5 |
| `DELETE /shortforms/{id}` | 올린 사람 | 204 | A702 | US1-AC4, US5-AC3, AC5 |
| `PUT /shortforms/{id}/like` / `DELETE …/like` | 회원 | 200 `{liked, likeCount}` (몇 번 불러도 같다) | A701, R001 | US4-AC1 |
| `POST /shortforms/{id}/views` 헤더 `X-Viewer-Key`(비회원) | 누구나 | 204. 하루 1회, 본인 제외 | R001 | US4-AC3~AC5 |
| `GET /shortforms/{id}/video?quality=sd\|hd` | 누구나 | 200/206 `video/mp4` (Range) | R001 | US3 |
| `GET /shortforms/{id}/thumbnail` | 누구나 | 200 `image/jpeg` | R001 | US2-AC5 |

ShortformSummary: `id, uploader{userId, displayName, avatarKey}, gameCode, positionCode, description, width, height, durationMs, hasAudio, hasHd, likeCount, viewCount, liked, createdAt`. ShortformDetail은 여기에 `status, mine`을 더한다.

## 오류 코드

A1xx(파티)·A6xx(길드)와 겹치지 않게 7번대를 쓴다.

| 코드 | 상태 | 뜻 |
|---|---|---|
| A701 | 403 | 관리자 계정은 숏폼을 올리거나 좋아요를 누를 수 없다 |
| A702 | 403 | 내 숏폼만 고치거나 지울 수 있다 |
| B701 | 400 | MP4·MOV·WebM 영상만 올릴 수 있다 |
| B702 | 400 | 영상 길이는 3~60초다 |
| B703 | 400 | 영상은 200MB까지다 |
| B704 | 409 | 하루에 10개까지 올릴 수 있다 |

## 알림

| 종류 | 제목 | 연결 |
|---|---|---|
| `SHORTFORM_READY` | `숏폼이 올라갔습니다` | `/shorts/{id}` |
| `SHORTFORM_FAILED` | `숏폼을 올리지 못했습니다` | `/my-shorts` |

## 읽기 전용 정지 (021)

허용: `DELETE /shortforms/{id}`(내 것 지우기), `POST /shortforms/{id}/views`. 막음: 올리기, 고치기, 좋아요 누르기·취소.
