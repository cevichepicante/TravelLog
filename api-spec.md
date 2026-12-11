# TravelLog API 명세서 (v2)

> 2026-12-11 개정. 서비스 흐름 재정의에 맞춰 Trips·Schedules·Photos·Places·Map·Badges를 다시 설계했다.
> 이 문서를 기준으로 OpenAPI 스펙을 만든다.

## 목차
1. [개요](#1-개요)
2. [공통 규격](#2-공통-규격)
3. [Auth](#3-auth)
4. [Users](#4-users)
5. [Trips — 다녀온 여행 기록](#5-trips)
6. [Uploads·Photos — 사진·영상](#6-uploadsphotos)
7. [Places — 방문 장소](#7-places)
8. [Map — 지구본](#8-map)
9. [Badges — 기념 뱃지](#9-badges)
10. [Schedules — 예정 여행 일정](#10-schedules)
11. [Friends — 나중 단계](#11-friends)
12. [변경 이력 (v1 → v2)](#12-변경-이력-v1--v2)

---

## 1. 개요

| 항목 | 값 |
|---|---|
| Base URL | `https://api.travellog.app/v1` |
| 서버 | Hono + Cloudflare Workers, DB: D1, 파일: R2 |
| 프로토콜 | HTTPS |
| 인증 | Bearer Token (서버 발급 JWT) |
| 날짜 | 날짜만: `YYYY-MM-DD`, 시각: ISO 8601 UTC (`2024-03-10T09:00:00Z`) |
| 좌표 | WGS84 (`latitude`, `longitude`, double) |
| 국가 코드 | ISO 3166-1 alpha-3 (`JPN`, `KOR`). 앱의 `countries.geojson`과 같은 키 |
| ID | 접두사가 붙은 문자열 (`trip_01J...`, `photo_01J...`) |

### 서비스 흐름과 API

```
[등록] 버튼
 ├─ "다녀온 여행 기록" ─▶ POST /trips → (사진) POST /uploads/presigned-urls → R2 업로드 → POST /trips/{id}/photos
 │                                    → (장소) GET /places/search → POST /trips/{id}/places
 │                                    → (뱃지) PUT /trips/{id}/badges
 └─ "예정 일정"        ─▶ POST /schedules ─(다녀온 뒤)─▶ POST /schedules/{id}/trip (일정 내용으로 여행 기록 생성)

[지구본]  GET /map/countries            → 기록이 있는 나라 마킹
          GET /map/countries/{code}     → 나라 탭: 뱃지 + 여행 목록
[여행 상세] GET /trips/{id}               → 국가, 도시, 날짜, 사진, 장소 (+ 각 메모)
```

---

## 2. 공통 규격

### 요청 헤더
```
Authorization: Bearer {accessToken}
Content-Type: application/json
Accept-Language: ko        # 오류 메시지 언어
```

### 응답 형식
```jsonc
// 단건
{ "data": { ... } }

// 목록 (커서 페이지네이션)
{ "data": { "items": [ ... ], "nextCursor": "string | null", "hasMore": true } }

// 오류
{ "error": { "code": "TRIP_NOT_FOUND", "message": "여행을 찾을 수 없습니다." } }
```

### 페이지네이션 쿼리
| 파라미터 | 타입 | 설명 |
|---|---|---|
| `cursor` | string | 이전 응답의 `nextCursor` |
| `limit` | int | 기본 20, 최대 100 |

### HTTP 상태 코드
| 코드 | 의미 |
|---|---|
| 200 / 201 / 204 | 성공 / 생성 / 바디 없음 |
| 400 | 잘못된 요청 (검증 실패) |
| 401 | 인증 필요 |
| 403 | 권한 없음 (다른 사용자의 리소스) |
| 404 | 리소스 없음 |
| 409 | 충돌 (중복 핸들, 이미 변환된 일정 등) |
| 413 | 업로드 용량 초과 |
| 500 | 서버 오류 |

### 주요 오류 코드
| 코드 | 상황 |
|---|---|
| `VALIDATION_FAILED` | 요청 필드 검증 실패 |
| `INVALID_COUNTRY_CODE` | 알 수 없는 국가 코드 |
| `INVALID_DATE_RANGE` | `endDate`가 `startDate`보다 이름 |
| `UPLOAD_NOT_FOUND` | 등록하려는 `uploadKey`가 R2에 없음 |
| `SCHEDULE_ALREADY_CONVERTED` | 이미 여행 기록으로 저장된 일정 |
| `BADGE_NOT_OWNED` | 보유하지 않은 뱃지를 여행에 등록 |

---

## 3. Auth

소셜 로그인으로 받은 `idToken`을 서버가 검증하고, 서버가 직접 JWT(access/refresh)를 발급한다.
제공자: `GOOGLE` (1차), `KAKAO` (이후), `APPLE` (Apple Developer 유료 계정 필요 → 4단계).

| 메서드 | 경로 | 설명 |
|---|---|---|
| POST | `/auth/sign-up` | 회원가입 |
| POST | `/auth/sign-in` | 로그인 |
| POST | `/auth/token/refresh` | 토큰 갱신 |
| POST | `/auth/sign-out` | 로그아웃 (refresh 토큰 폐기) → `204` |

**POST `/auth/sign-up`**
```jsonc
// Request
{ "provider": "GOOGLE", "idToken": "oauth_id_token", "nickname": "소윤", "handle": "soyoon" }
// Response 201
{ "data": { "accessToken": "...", "refreshToken": "...", "user": { /* User */ } } }
```

**POST `/auth/sign-in`**
```jsonc
// Request
{ "provider": "GOOGLE", "idToken": "oauth_id_token" }
// Response 200 — sign-up과 같음. 가입되지 않은 사용자면 404 USER_NOT_FOUND
```

**POST `/auth/token/refresh`**
```jsonc
// Request
{ "refreshToken": "..." }
// Response 200
{ "data": { "accessToken": "...", "refreshToken": "..." } }
```

---

## 4. Users

### User 객체
```jsonc
{
  "id": "user_01J...",
  "nickname": "소윤",
  "handle": "soyoon",                    // 고유 ID. 친구 찾기에 사용 (친구 단계)
  "avatarEmoji": "🌸",
  "stats": {
    "visitedCountryCnt": 5,              // 여행 기록이 있는 나라 수
    "tripCnt": 10,                       // 여행 기록 수
    "ownedBadgeCnt": 12,                 // 보유 뱃지 수 (목록은 GET /badges?owned=true)
    "scheduleCnt": 2,
    "photoCnt": 348,
    "placeCnt": 87
  },
  "storageUsedBytes": 1073741824,
  "storageTotalBytes": 5368709120        // 사용자별 업로드 한도. 넘으면 업로드 URL 발급 시 413
}
```

| 메서드 | 경로 | 설명 |
|---|---|---|
| GET | `/users/me` | 내 프로필 (통계 포함) |
| PATCH | `/users/me` | 프로필 수정 (`nickname`, `avatarEmoji` 중 변경할 필드만) |

---

## 5. Trips

다녀온 여행 기록. **여행 하나에 국가는 하나**, 도시는 여러 개(문자열 목록).
> 도시 목록의 데이터 출처는 미정 (Mapbox 데이터 활용 검토 중).

### Trip 객체 (상세)
```jsonc
{
  "id": "trip_01J...",
  "title": "2024.03 일본",              // 필수. 사용자가 입력하지 않으면 앱이 날짜 + 국가로 채워서 보냄
  "countryCode": "JPN",
  "cities": ["오사카", "교토"],
  "startDate": "2024-03-10",
  "endDate": "2024-03-15",
  "coverPhoto": { "id": "photo_01J...", "thumbnailUrl": "https://..." },  // 첫 번째 사진, 없으면 null
  "badges": [ /* Badge 객체 */ ],
  "photos": [ /* Photo 객체, order 순 */ ],
  "places": [ /* Place 객체, order 순 */ ],
  "fromScheduleId": "sch_01J...",       // 일정에서 만든 여행이면 일정 ID, 아니면 null
  "createdAt": "2024-03-20T10:00:00Z",
  "updatedAt": "2024-03-20T10:00:00Z"
}
```

### TripSummary 객체 (목록용)
`photos`, `places` 대신 개수만 담는다.
```jsonc
{
  "id": "trip_01J...", "title": "2024.03 일본", "countryCode": "JPN", "cities": ["오사카", "교토"],
  "startDate": "2024-03-10", "endDate": "2024-03-15",
  "coverPhoto": { "id": "photo_01J...", "thumbnailUrl": "https://..." },
  "badges": [ /* Badge 객체 */ ],
  "photoCnt": 42, "placeCnt": 10
}
```

| 메서드 | 경로 | 설명 |
|---|---|---|
| GET | `/trips` | 여행 목록 (`TripSummary`, 최신 시작일 순) |
| POST | `/trips` | 여행 생성 |
| GET | `/trips/{tripId}` | 여행 상세 (`Trip`: 사진·장소·뱃지 포함) |
| PATCH | `/trips/{tripId}` | 여행 수정 |
| DELETE | `/trips/{tripId}` | 여행 삭제 (사진 파일, 장소 함께 삭제) → `204` |

**GET `/trips`** 쿼리: `q`(제목·도시 검색), `countryCode`, `cursor`, `limit`

**POST `/trips`**
```jsonc
// Request — title 필수. 사용자 미입력 시 앱이 날짜 + 국가 조합으로 채움 (형식은 추후 정의)
{ "title": "2024 오사카", "countryCode": "JPN", "cities": ["오사카", "교토"], "startDate": "2024-03-10", "endDate": "2024-03-15" }
// Response 201
{ "data": { /* Trip (photos, places, badges는 빈 배열) */ } }
```

**PATCH `/trips/{tripId}`** — `title`, `countryCode`, `cities`, `startDate`, `endDate` 중 변경할 필드만. 응답은 `Trip`.

> 날짜 검증은 `startDate ≤ endDate`만 한다. 기록/일정 구분은 사용자가 등록 화면에서 직접 고르므로 미래 날짜인지는 검사하지 않는다.

---

## 6. Uploads·Photos

사진과 영상은 **R2에 직접 업로드**한 뒤 여행에 등록한다. 서버를 거치지 않으므로 큰 영상도 Workers 요청 크기 제한에 걸리지 않는다.

```
1. POST /uploads/presigned-urls   → 파일마다 uploadKey + uploadUrl 발급
2. PUT  {uploadUrl}               → 앱이 R2에 파일 직접 업로드 (영상은 썸네일 이미지도 따로 업로드)
3. POST /trips/{tripId}/photos    → uploadKey와 메타데이터(EXIF)를 한 번에 등록
```

### Photo 객체
```jsonc
{
  "id": "photo_01J...",
  "tripId": "trip_01J...",
  "order": 0,
  "mediaType": "PHOTO",                 // PHOTO | VIDEO
  "url": "https://cdn.travellog.app/...",
  "thumbnailUrl": "https://cdn.travellog.app/...",
  "width": 4032, "height": 3024,
  "durationSec": null,                  // VIDEO만
  "takenAt": "2024-03-10T09:00:00Z",    // EXIF 촬영 시각, 없으면 null
  "latitude": 34.6937, "longitude": 135.5023,  // EXIF 위치, 없으면 null
  "memo": "도톤보리 야경",               // 항목당 1개, 없으면 null
  "createdAt": "2024-03-20T10:00:00Z"
}
```

| 메서드 | 경로 | 설명 |
|---|---|---|
| POST | `/uploads/presigned-urls` | 업로드 URL 발급 (최대 50개) |
| POST | `/trips/{tripId}/photos` | 사진·영상 일괄 등록 (최대 50개) |
| PATCH | `/photos/{photoId}` | 메모, 촬영 시각, 위치, 순서 수정 |
| DELETE | `/photos/{photoId}` | 삭제 (R2 파일 포함) → `204` |

**POST `/uploads/presigned-urls`**
```jsonc
// Request
{ "files": [ { "fileName": "IMG_0001.HEIC", "contentType": "image/heic", "sizeBytes": 2483021 } ] }
// Response 200 — files와 같은 순서
{ "data": { "items": [ { "uploadKey": "u/user_01J/2f9c...", "uploadUrl": "https://<r2-presigned>", "expiresAt": "2024-03-20T10:15:00Z" } ] } }
```
- 허용 형식: `image/jpeg`, `image/png`, `image/heic`, `image/webp`, `video/mp4`, `video/quicktime`
- 사용자 저장 한도(`storageTotalBytes`)를 넘으면 `413`

**POST `/trips/{tripId}/photos`**
```jsonc
// Request
{
  "items": [
    {
      "uploadKey": "u/user_01J/2f9c...",
      "thumbnailUploadKey": null,       // VIDEO는 필수 (앱이 만든 썸네일 이미지)
      "mediaType": "PHOTO",
      "width": 4032, "height": 3024, "durationSec": null,
      "takenAt": "2024-03-10T09:00:00Z",              // 앱이 EXIF에서 읽은 값, 없으면 null
      "latitude": 34.6937, "longitude": 135.5023,     // 없으면 null → 서버가 원본 EXIF로 보완 시도
      "memo": null
    }
  ]
}
// Response 201
{ "data": { "items": [ /* Photo */ ] } }
```

**PATCH `/photos/{photoId}`** — `memo`, `takenAt`, `latitude`, `longitude`, `order` 중 변경할 필드만. `null`을 보내면 값을 지운다.

---

## 7. Places

방문 장소. 구글맵·네이버맵 등 외부 장소 정보를 가져와 저장한다.
**방문 시각(`visitedAt`)은 선택값**이다.

### Place 객체
```jsonc
{
  "id": "place_01J...",
  "tripId": "trip_01J...",
  "order": 0,
  "source": "GOOGLE",                   // GOOGLE | NAVER | MANUAL
  "sourceId": "ChIJ...",                // 외부 장소 ID. MANUAL이면 null
  "name": "오사카성",
  "address": "1-1 Osakajo, Chuo Ward, Osaka",
  "category": "관광명소",
  "latitude": 34.6873, "longitude": 135.5262,
  "visitedAt": "2024-03-11T10:00:00Z",  // 모르면 null
  "memo": null,                          // 항목당 1개
  "createdAt": "2024-03-20T10:00:00Z"
}
```

### PlaceSearchResult 객체
```json
{ "source": "GOOGLE", "sourceId": "ChIJ...", "name": "오사카성", "address": "...", "category": "관광명소", "latitude": 34.6873, "longitude": 135.5262 }
```

| 메서드 | 경로 | 설명 |
|---|---|---|
| GET | `/places/search` | 외부 장소 검색 (서버가 대신 호출) |
| POST | `/trips/{tripId}/places` | 장소 일괄 등록 |
| PATCH | `/places/{placeId}` | 방문 시각, 메모, 순서 수정 |
| DELETE | `/places/{placeId}` | 삭제 → `204` |

**GET `/places/search`** 쿼리: `q`(필수), `source`(`GOOGLE` \| `NAVER`, 생략 시 서버가 국가로 선택), `countryCode`, `latitude`, `longitude`(검색 중심)
```jsonc
// Response 200
{ "data": { "items": [ /* PlaceSearchResult */ ] } }
```
> 서버가 대신 호출하는 이유: API 키를 앱에 넣지 않기 위해서이고, 웹 브라우저는 CORS 때문에 외부 장소 API를 직접 호출할 수 없기 때문이다.
> 제공자는 아직 결정하지 않았다. Google Places는 결제 카드 등록이 필요하다.

**POST `/trips/{tripId}/places`**
```jsonc
// Request — 검색 결과를 그대로 넣거나, 직접 입력(MANUAL)
{ "items": [ { "source": "GOOGLE", "sourceId": "ChIJ...", "name": "오사카성", "address": "...", "category": "관광명소",
               "latitude": 34.6873, "longitude": 135.5262, "visitedAt": null, "memo": null } ] }
// Response 201
{ "data": { "items": [ /* Place */ ] } }
```

---

## 8. Map

지구본은 **여행 기록이 있는 나라를 마킹**하고, 나라를 누르면 **뱃지와 여행 목록**을 보여준다.

| 메서드 | 경로 | 설명 |
|---|---|---|
| GET | `/map/countries` | 기록이 있는 나라 목록 (마킹용) |
| GET | `/map/countries/{countryCode}` | 나라 상세: 뱃지 + 여행 목록 |

**GET `/map/countries`** → `200`
```jsonc
{ "data": { "items": [ { "countryCode": "JPN", "tripCnt": 3, "lastVisitedAt": "2024-03-15" } ] } }
```

**GET `/map/countries/{countryCode}`** → `200`
```jsonc
{
  "data": {
    "countryCode": "JPN",
    "badges": [ /* Badge — 이 나라 여행들에 등록된 뱃지 (중복 제거) */ ],
    "trips": [ /* TripSummary — 최신 시작일 순 */ ]
  }
}
```

---

## 9. Badges

여행 가서 기념 마그넷을 사듯 **여행마다 뱃지를 등록**한다.
- 같은 뱃지를 여러 여행에 등록할 수 있다.
- 여행 하나에 뱃지를 여러 개 등록할 수 있다.
- 지금은 무료 뱃지만 제공한다. 상점(유료 뱃지, 꾸미기)은 나중 단계.

### Badge 객체
```jsonc
{
  "id": "badge_01J...",
  "name": "후지산",
  "imageUrl": "https://cdn.travellog.app/badges/fuji.png",
  "countryCode": "JPN",       // 나라 전용 뱃지면 코드, 공용이면 null
  "isFree": true,
  "isOwned": true             // 내가 쓸 수 있는지 (무료 뱃지는 항상 true)
}
```

| 메서드 | 경로 | 설명 |
|---|---|---|
| GET | `/badges` | 뱃지 카탈로그 (쿼리: `countryCode`, `owned=true`) |
| PUT | `/trips/{tripId}/badges` | 여행의 뱃지 목록 교체 |

**PUT `/trips/{tripId}/badges`**
```jsonc
// Request — 보내는 목록으로 통째로 바꿈. 빈 배열이면 모두 해제
{ "badgeIds": ["badge_01J...", "badge_01K..."] }
// Response 200
{ "data": { "items": [ /* Badge */ ] } }
```

---

## 10. Schedules

예정된 여행 일정. 여행 기록과 **별개 리소스**다. 날짜가 지나도 자동으로 바뀌지 않고, 사용자가 "기록으로 저장"을 눌러야 여행 기록이 만들어진다.
여행 기록으로 옮길 수 있도록 **일정도 국가는 하나**로 한다.

### Schedule 객체
```jsonc
{
  "id": "sch_01J...",
  "title": "2025.02 일본",      // 필수. 사용자 미입력 시 앱이 날짜 + 국가로 채움
  "countryCode": "JPN",
  "cities": ["삿포로", "오타루"],
  "startDate": "2025-02-01",
  "endDate": "2025-02-05",
  "memo": "눈축제 일정 확인",   // 선택
  "tripId": null,               // 기록으로 저장했으면 생성된 여행 ID
  "createdAt": "2024-12-01T10:00:00Z",
  "updatedAt": "2024-12-01T10:00:00Z"
}
```

| 메서드 | 경로 | 설명 |
|---|---|---|
| GET | `/schedules` | 일정 목록 (시작일 순, 쿼리: `cursor`, `limit`) |
| POST | `/schedules` | 일정 생성 (`title`·`countryCode`·`startDate`·`endDate` 필수, `cities`·`memo` 선택) |
| GET | `/schedules/{scheduleId}` | 일정 상세 |
| PATCH | `/schedules/{scheduleId}` | 일정 수정 |
| DELETE | `/schedules/{scheduleId}` | 일정 삭제 → `204` (기록으로 만든 여행은 남음) |
| POST | `/schedules/{scheduleId}/trip` | **기록으로 저장**: 일정의 제목·국가·도시·날짜로 여행을 만들고 `Trip` 반환 → 이어서 사진·장소 입력 |

**POST `/schedules/{scheduleId}/trip`**
```jsonc
// Request — 바꿀 값만 덮어씀 (실제 다녀온 날짜가 다를 때 등). 바디 생략 가능
{ "startDate": "2025-02-02", "endDate": "2025-02-05" }
// Response 201
{ "data": { /* Trip (fromScheduleId = scheduleId) */ } }
// 이미 저장된 일정이면 409 SCHEDULE_ALREADY_CONVERTED
```

---

## 11. Friends

> **나중 단계.** 친구를 맺고 서로의 여행 기록을 볼 수 있게 한다. 세부 설계는 해당 단계에서 확정한다.

| 메서드 | 경로 | 설명 |
|---|---|---|
| GET | `/friends` | 친구 목록 |
| POST | `/friends/requests` | 친구 요청 (`handle`) |
| GET | `/friends/requests` | 받은 요청 목록 |
| PATCH | `/friends/requests/{requestId}` | 수락 / 거절 |
| DELETE | `/friends/{userId}` | 친구 삭제 |
| GET | `/users/{userId}/map/countries` | 친구의 지구본 (공개 범위 확인 후) |

---

## 12. 변경 이력 (v1 → v2)

| 영역 | v1 | v2 |
|---|---|---|
| 여행 국가·제목 | 국가명 + 깃발 이모지, 제목 필수 | `countryCode` (ISO alpha-3) 하나, 제목 필수 (미입력 시 앱이 날짜 + 국가로 채움) |
| 여행 상세 | 개수만 | 사진·장소·뱃지 포함 |
| 타임라인 | `GET /trips/{id}/timeline` | 삭제 (상세 응답에 포함, 시간순 정렬은 앱에서) |
| 사진 등록 | 한 장씩 | 일괄 등록, 영상 썸네일, EXIF 메타데이터 |
| presigned URL | `/photos/presigned-url` | `/uploads/presigned-urls` (여러 파일) |
| 장소 | 자체 검색 + 등록 | 외부 제공자(`source`, `sourceId`) 기반, 방문 시각 선택값, 일괄 등록 |
| 메모 | 독립 API (`/memos`) | **삭제** → 사진·장소의 `memo` 필드 (항목당 1개) |
| 지도 | 내 핀, 친구 핀 (사진 단위) | 나라 마킹 + 나라별 뱃지·여행 목록. **사진 핀 없음** |
| 뱃지 | 자동 획득, 디자인 구매·변경 | 여행마다 직접 등록 (무료 뱃지), 상점은 나중 |
| 일정 | 목적지 여러 개, 인기 장소 추천 | 국가 하나, **기록으로 저장** API 추가, 추천은 보류 |
| 사용자 | 이름, 칭호, 공개 범위, Pro, 걸음 수, 통계 API 별도 | 닉네임 + 통계(방문 국가·여행·보유 뱃지 수)를 User에 포함. 칭호·Pro·걸음 수 제거, 공개 범위는 친구 단계에서 |
| 친구 | 1차 범위 | 나중 단계로 이동 |
