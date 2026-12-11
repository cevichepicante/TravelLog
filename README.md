# TravelLog

사진의 위치 정보로 여행 기록을 만들고, 지구본 위에서 다녀온 나라를 돌아보는 Android 앱.

> 현재 상태 (2026-12): 지도 탭과 기록 추가 화면만 구현됨. 기록, 일정, 프로필 탭은 placeholder이고 백엔드는 골격만 있음.

---

## 기술 스택

| 영역 | 기술 | 사용 위치 |
|---|---|---|
| 빌드 | Gradle 9.8, AGP 9.5 (Kotlin 내장), compileSdk 37.1 | 전체 |
| 언어 / UI | Kotlin 2.5, Jetpack Compose (BOM 2026.12), Material3 | 전 화면 |
| DI | Koin 4.2 | ViewModel, Repository, 네트워크 모듈 |
| 내비게이션 | Navigation Compose 2.10 | `AppNavHost`: 하단 탭 4개 + 기록 추가 |
| 지구본 | Mapbox Maps SDK 11.37 (NDK 27 빌드, globe projection, 커스텀 스타일) | 지도 탭 |
| 국가 데이터 | `assets/countries.geojson` (258개 피처, ISO3 코드) | 지도 탭 선택·검색, 기록 추가의 나라 선택 |
| 네트워크 | Ktor 3.6 (KMP), kotlinx.serialization | `core:network`: 자체 API, 카카오 API (임시) |
| 장소 검색 | Kakao Local API | 기록 추가: 장소 검색 |
| 미디어 | Activity Result API (포토 피커, 카메라), Coil 2.7 | 기록 추가: 사진·영상 선택과 썸네일 |
| 로컬 저장 | DataStore Preferences (KMP) | `DataStoreTokenStore`: 인증 토큰 |
| 백엔드 | Hono + Cloudflare Workers (`travellog-api/`) | 골격만 있음. 명세는 [`api-spec.md`](api-spec.md) |

**선언만 되어 있고 쓰지 않는 것:** 네이버맵, Google Maps Compose, Firebase, Health Connect, androidx.webkit (Version Catalog에만 있거나 의존성만 있음).

---

## 화면별 구현

| 화면 | 모듈 / 파일 | 상태 | 내용 |
|---|---|---|---|
| 지도 | `feature:map` / `GlobeMapScreen` | 구현 | 아래 참고 |
| 기록 추가 | `feature:add-record` / `TripUploadScreen` | 일부 구현 | 아래 참고 |
| 기록, 여행 상세 | `app` / `Placeholders.kt` | placeholder | — |
| 일정 | `app` / `Placeholders.kt` | placeholder | — |
| 프로필 | `app` / `Placeholders.kt` | placeholder | `feature:profile`에 마그넷 모델만 있음 |

### 지도 탭
| 기능 | 구현 방식 |
|---|---|
| 지구본 렌더링 | Mapbox `MapView` + globe projection. 국경과 지명은 Mapbox 벡터 타일 (디스크 캐시로 본 적 있는 영역은 오프라인에서도 표시) |
| 나라 탭 → 선택 | 탭 좌표를 geojson 폴리곤과 대조 (point-in-polygon) → 노란색 `FillLayer`로 하이라이트 → `flyTo`로 나라 bbox까지 이동 |
| 롱프레스 | 탭 위치 근처의 나라(중심점 거리 기준, 최대 3개)를 팝업으로 보여줌 |
| 나라 검색 | 이름 부분 일치 검색 → 선택 시 위와 같이 하이라이트하고 이동 |
| 방문 국가 | `MapRepository.getVisitedCountries()`로 불러오지만 **가짜 데이터(Fake)이고 화면에는 아직 표시하지 않음** |

### 기록 추가
| 단계 | 구현 방식 |
|---|---|
| 제목, 여행 기간 | 텍스트 입력, 직접 만든 캘린더 컴포넌트 |
| 나라 선택 | `CountryRepository`: geojson을 스트리밍으로 파싱해 검색 |
| 장소 추가 | `PlaceRepository` → Kakao Local 키워드 검색 |
| 사진·영상 추가 | 갤러리(포토 피커) 또는 카메라 촬영, Coil 썸네일 |
| 업로드 | `TripRepository.createTrip()`으로 여행만 생성. **사진·장소 등록과 사진 위치(EXIF) 읽기는 아직 구현되지 않음** |

---

## 핵심 도메인

```
 기록 추가                         저장                          지구본 표시
 ─────────                        ────                          ──────────
 사진·영상 ─ 위치(EXIF) ─┐
 장소 (카카오 검색) ─────┼──▶  Trip ─┬─ Photo  (위치, 촬영 시각)  ──▶ MapPin (사진 핀)
 메모 ───────────────────┘          ├─ Place  (좌표, 카테고리)
                                     └─ Memo                      ──▶ VisitedCountry (방문 국가)
                                                                        └─ Badge (나라·지역 뱃지)
```

| 도메인 | 모델 (`core:model`) | 역할 |
|---|---|---|
| 여행 기록 | `Trip` | 제목, 나라, 도시, 기간, 사진·장소·메모를 묶는 단위 |
| 기록 항목 | `Photo`, `Place`, `Memo` (`RecordItem`) | 여행 안의 개별 기록 |
| 사진 위치 | `Photo.latitude/longitude/city/country/takenAt` | 위치 자동 태깅의 근거. 업로드는 presigned URL(`PresignedUpload`) → 사진 등록 순서 |
| 지구본 표시 | `CountryOption`, `VisitedCountry`, `MapPin`, `FriendMapPin` | 나라 선택, 방문 국가 집계(여행 수), 사진·친구 핀 |
| 일정 | `Schedule`, `Destination`, `DestinationSuggestion` | 예정된 여행과 목적지별 장소·팁 추천 |
| 뱃지 | `Badge`, `BadgeType`(나라/지역), `BadgeDesign` | 방문으로 얻는 뱃지와 유료 디자인 |
| 사용자 | `User`, `Friend`, 인증 | 로그인, 친구, 친구 핀 공유 |

---

## 구조

```
app (NavHost, DI 조립)
 ├─ feature:map, add-record, records, schedule, profile   ← Presentation (MVVM)
 │        └─ core:model  (도메인 모델 + Repository 인터페이스)
 ├─ core:data     (Repository 구현, DTO ↔ 도메인 매핑, DataStore)
 │        └─ core:network (Ktor API 클라이언트, 토큰 갱신)
 └─ core:ui       (테마, 공통 컴포넌트)
```

아키텍처 규칙과 컨벤션은 [`CLAUDE.md`](CLAUDE.md)에 있습니다.

진행 순서와 남은 작업은 [`ROADMAP.md`](ROADMAP.md)에 있습니다.
