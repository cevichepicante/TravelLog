# TravelLog 실행표

작업은 **앱 구조**, **서버 API**, **UI** 세 트랙으로 나누고, 아래 단계 순서대로 진행한다.
완료한 항목은 `[x]`와 ~~취소선~~으로 표시한다. (기준일 2026-12-11)

---

## 진행 순서 요약

| 단계 | 목표 | 앱 구조 | 서버 API | UI |
|---|---|---|---|---|
| 0 | 계약 확정 | — | OpenAPI 명세, DB·인증 결정 | — |
| 1 | 공통 기반 | KMP 전환 (shared 모듈) | 서버 골격, 인증 | 디자인 시스템 정리 |
| 2 | 핵심 흐름 | 사진 EXIF, 업로드 | 여행·사진·지도 API | 기록 추가 완성 → 지구본에 방문 국가 표시 |
| 3 | 화면 확장 | — | 장소·메모·일정·뱃지·친구 API | 기록, 여행 상세, 일정, 프로필 탭 |
| 4 | 멀티 플랫폼 | iOS 앱, 웹 앱 | 공유 페이지 API | iOS·웹 화면 |

### 이 순서인 이유
| 결정 | 이유 |
|---|---|
| 0단계: API 계약을 맨 먼저 | 서버와 앱이 같은 명세를 보고 동시에 작업할 수 있음. 작업량은 작은데 막고 있는 일이 가장 많음 |
| 1단계: UI를 늘리기 전에 구조 전환 | 지금은 구현된 화면이 2개뿐이라 전환 비용이 가장 낮음. Hilt·Retrofit은 KMP를 지원하지 않아서, 화면이 늘어날수록 다시 짤 코드가 많아짐 |
| 2단계: 핵심 흐름을 끝까지 먼저 | "사진 추가 → 위치 태깅 → 저장 → 지구본 표시"가 서비스의 본질. 나머지 탭은 이 데이터를 보여주는 화면이라 그 뒤에 만듦 |
| 4단계: iOS·웹은 마지막 | 1단계에서 shared 모듈이 생기면 플랫폼별 화면만 추가하면 됨 |

---

## 0단계: 계약 확정

### 서버 API
- [x] ~~API 명세 초안 작성 (`api-spec.md`: Auth, Users, Trips, Photos, Places, Memos, Map, Badges, Schedules, Friends)~~
- [x] ~~API 명세 v2: 서비스 흐름 재정의 (여행·일정 분리, 국가 1개, 항목당 메모 1개, 여행별 뱃지, 나라 마킹 지구본)~~
- [ ] 여행·일정 기본 제목 형식 정의 (사용자 미입력 시 앱이 날짜 + 국가로 채움)
- [ ] 국가별 도시 목록 데이터 출처 정하기 (Mapbox 데이터 검토)
- [ ] 장소 검색 제공자 정하기 (Google Places는 카드 등록 필요, 네이버는 국내 위주)
- [x] ~~`api-spec.md` v2를 OpenAPI로 옮기기 (Hono + Zod 스키마 → `travellog-api/openapi.json` 자동 생성, 엔드포인트 29개)~~
- [ ] 클라이언트 코드 자동 생성 파이프라인 (Kotlin, TypeScript)
- [x] ~~DB 결정: Cloudflare D1~~
- [x] ~~사진 저장소 결정: Cloudflare R2 (presigned URL 업로드, 2단계에서 활성화)~~
- [x] ~~인증 방식 결정: 자체 JWT로 시작 (카카오 로그인은 이후, Apple 로그인은 유료 계정이 필요해 4단계)~~
- [x] ~~타임라인 API(`GET /trips/{tripId}/timeline`) 제거~~
- [x] ~~여행의 사진·장소·메모 조회 방식: 여행 상세 응답에 포함 (API v2)~~

---

## 1단계: 공통 기반

### 앱 구조
- [x] ~~멀티 모듈 클린 아키텍처 (feature / core:model / core:data / core:network / core:ui)~~
- [x] ~~Version Catalog로 의존성 관리~~
- [x] ~~도메인 모델과 Repository 인터페이스 (`core:model`)~~
- [x] ~~Repository 구현, DTO ↔ 도메인 매퍼 (`core:data`)~~
- [x] ~~Retrofit API 클라이언트, 인증 인터셉터, 토큰 저장(DataStore)~~
- [x] ~~Room 제거~~
- [x] ~~지구본을 Cesium WebView에서 Mapbox 네이티브로 교체하고 Cesium 자산 삭제~~
- [x] ~~구조 결정: KMP + Compose Multiplatform, 지구본은 플랫폼별 네이티브 (Android: Mapbox Android SDK, iOS: Mapbox iOS SDK + SwiftUI를 Compose에 삽입)~~
- [x] ~~Compose Multiplatform 골격: `:shared`(App, 내비게이션, DI 조립, iOS 진입점 `MainViewController`) + Android 앱은 `App()`만 호출~~
- [ ] iOS 앱 셸 (Xcode 프로젝트에서 `Shared` 프레임워크와 `MainViewController` 연결, Xcode 필요)
- [ ] **iOS 지구본 시험 구현**: SwiftUI Mapbox 지구본을 Compose 화면에 삽입하고, 나라 탭 이벤트를 `shared`로 전달하는지 확인 (구조 검증용, 가장 먼저)
- [x] ~~`core:model`을 KMP 모듈로 전환하고 API v2 도메인으로 재작성 (kotlinx-datetime)~~
- [x] ~~`core:network`: Retrofit → Ktor Client (Bearer 토큰 자동 갱신, 공통 오류 `ApiException`)~~
- [x] ~~`core:data`: KMP 전환 (DataStore KMP, 플랫폼별 모듈은 `expect/actual`)~~
- [x] ~~DI: Hilt → Koin (Hilt는 KMP 미지원)~~
- [x] ~~`core:ui`, `feature:map`, `feature:add-record`를 Compose Multiplatform으로 전환 (Coil 3, JetBrains Lifecycle·Navigation, Koin Compose)~~
- [ ] `feature:records`·`schedule`·`profile`은 화면을 만들 때 KMP 모듈로 전환 (현재 코드 없음)
- [x] ~~툴체인 업그레이드: Kotlin 2.5, AGP 9.5 (Android KMP 플러그인, 내장 Kotlin), Gradle 9.8, compileSdk 37.1, 라이브러리 최신화~~
- [ ] iOS에서 countries.geojson 읽기 (`CountryRepository`, `CountryGeoJsonLoader` 모두 현재 빈 결과)
- [x] ~~16KB 페이지 크기 대응: Mapbox `android-ndk27` 11.37, 모든 네이티브 라이브러리 16KB 정렬 확인~~
- [ ] targetSdk 36 이상으로 올리기 (Play 출시 요건, 동작 변경 검토 필요)
- [x] ~~사진 선택·카메라를 `expect/actual`로 분리 (`rememberMediaPicker`, iOS는 빈 구현)~~
- [ ] 남은 플랫폼 기능 분리: EXIF, 영상 썸네일
- [x] ~~지구본 인터페이스 `GlobeMapView` (expect): 하이라이트, 카메라 이동, 탭·롱탭 이벤트. Android는 Mapbox, iOS는 자리표시자~~
- [ ] `GlobeMapView`에 방문 국가 표시(핀·색칠) 추가
- [ ] Swift 전용 SDK 래퍼 방침 (Mapbox iOS, 카카오 iOS 로그인): Swift로 감싸 Kotlin에서 호출
- [ ] 국가 데이터 단일화: `GlobeViewModel`이 assets를 직접 읽지 않고 `CountryRepository`만 쓰도록 변경
- [ ] `countries.geojson` 단순화 (14.6MB → 약 1MB)

### 서버 API
- [x] ~~Hono + Cloudflare Workers 프로젝트 생성 (`travellog-api/`)~~
- [x] ~~라우팅 구조, 공통 응답 형식, 검증 오류 처리 (모든 엔드포인트는 501로 연결된 상태)~~
- [x] ~~`@hono/zod-openapi`로 요청 검증, Swagger UI (`/docs`)~~
- [ ] DB 스키마와 마이그레이션
- [ ] Auth API: 회원가입, 로그인, 토큰 갱신, 로그아웃
- [ ] 로컬 개발 환경과 배포 (wrangler dev / deploy)

### UI
- [x] ~~테마 (`TravelLogTheme`, 타이포그래피, Shape)~~
- [x] ~~공통 컴포넌트 (`BottomTabBar`, `SearchBar`, `TripCard`, `CityChip`)~~
- [x] ~~하단 탭 내비게이션 (지도, 기록, +, 일정, 프로필)~~
- [ ] 디자인 시스템 정리: 색상 토큰, 간격, 빈 화면·로딩·에러 상태 컴포넌트
- [ ] 로그인 / 회원가입 화면

---

## 2단계: 핵심 흐름 (기록 추가 → 지구본 표시)

### 앱 구조
- [ ] 사진 EXIF에서 위치·촬영 시각 읽기 (`ACCESS_MEDIA_LOCATION` 권한 포함)
- [ ] 위치 → 나라·도시 변환 (역지오코딩)
- [ ] 사진 업로드: presigned URL 발급 → R2 업로드 → 사진 등록
- [ ] 위치가 없는 사진은 직접 위치를 지정하는 흐름

### 서버 API
- [ ] Trips API: 목록, 생성, 상세, 수정, 삭제
- [ ] Photos API: presigned URL 발급, 등록, 수정, 삭제
- [ ] 서버에서 EXIF 보완 파싱 (클라이언트에서 위치가 빠진 경우)
- [ ] Map API: 내 핀 목록, 방문 국가 집계
- [ ] Users API: 내 프로필, 내 통계

### UI: 기록 추가
- [x] ~~제목 입력~~
- [x] ~~나라 선택 (geojson 검색)~~
- [x] ~~여행 기간 선택 (커스텀 캘린더)~~
- [x] ~~장소 검색과 추가 (Kakao Local API)~~
- [x] ~~사진·영상 추가 (갤러리, 카메라 촬영, 썸네일)~~
- [x] ~~여행 생성 API 호출 (`createTrip`)~~
- [ ] 사진·장소를 여행에 등록 (현재는 여행만 생성됨)
- [ ] 사진 위치로 나라·도시 자동 채우기
- [ ] 업로드 진행률, 실패 시 재시도, 완료 후 이동

### UI: 지도 탭
- [x] ~~지구본 렌더링 (Mapbox globe, 커스텀 스타일)~~
- [x] ~~나라 탭 → 하이라이트 → 이동~~
- [x] ~~롱프레스로 주변 나라 목록~~
- [x] ~~나라 검색~~
- [ ] 방문 국가 색칠 (`FakeMapRepository` → 실제 API)
- [ ] 방문 국가 탭 → 바텀시트 (여행 수, 기록 탭으로 이동)
- [ ] 사진 핀 표시와 클러스터링
- [ ] 성능: FPS 상한, 지구본용 경량 스타일

---

## 3단계: 화면 확장

### 서버 API
- [ ] Places, Memos API
- [ ] Schedules API (목적지 인기 장소 추천 포함)
- [ ] Badges API (방문 시 뱃지 발급 규칙, 디자인 변경)
- [ ] Friends API, 친구 핀

### UI
- [ ] 기록 탭: 여행 앨범 목록, 검색, 나라 필터
- [ ] 여행 상세: 사진, 장소, 메모 보기, 수정, 삭제
- [ ] 일정 탭: 일정 목록, 생성, 목적지 추천
- [ ] 프로필 탭: 통계, 뱃지, 마그넷, 친구
- [ ] 국내 핀 지도 (네이버맵) / 해외 핀 지도 (Google Maps) 필요 여부 결정

---

## 4단계: 멀티 플랫폼

### 앱 구조
- [ ] iOS 앱 완성 (1단계 골격 위에 화면 검증)
- [ ] iOS 지구본 완성: Mapbox Maps SDK for iOS (같은 스타일 ID, SwiftUI)
- [ ] 대용량 영상 백그라운드 업로드 (Android: WorkManager, iOS: URLSession 백그라운드 세션)
- [ ] 웹 앱 (Next.js + 생성된 TS 클라이언트)
- [ ] 웹 지구본: Mapbox GL JS globe (같은 스타일 ID)
- [ ] 모노레포 정리 (`apps/android`, `apps/ios`, `apps/web`, `shared/`, `api/`)

### 서버 API
- [ ] 여행 공유 링크 (공개 조회 API)
- [ ] 웹 인증 (쿠키 또는 토큰)

### UI
- [ ] iOS 화면 검증과 플랫폼별 차이 대응 (사진 권한, 위치 메타데이터)
- [ ] 웹: 지구본, 기록 조회, 여행 공유 페이지
