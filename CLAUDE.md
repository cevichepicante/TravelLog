# TravelLog — 프로젝트 가이드

## 서비스 개요
사진의 GPS 정보를 읽어 장소·지역을 자동 태깅하고, 지도 위에서 여행 기록을 되돌아보는 Android 앱.
지도(지구본/핀), 기록(여행 앨범), 일정, 프로필(뱃지·마그넷) 4개 탭 + 기록 추가 플로우로 구성된다.

## 기술 스택
화면별 사용처와 구현 현황은 `README.md` 참고.
- 언어: Kotlin / UI: Jetpack Compose + Material3
- DI: Koin / 네비게이션: Navigation Compose
- 네트워크: Ktor Client + Kotlin Serialization (자체 API, 임시로 Kakao Local API)
- 날짜·시각: kotlinx-datetime (도메인), 화면 모듈은 아직 java.time 사용
- 로컬 저장: DataStore Preferences (KMP) / 이미지: Coil
- 지구본: Mapbox Maps SDK v11 네이티브, 16KB 페이지 대응 `android-ndk27` 아티팩트 (`GlobeMapScreen`). 예전 Cesium WebView 버전은 삭제됨
- 백엔드: Hono + Cloudflare Workers (`travellog-api/`, 골격만 있음)
- 네이버맵·구글맵·Firebase·Health Connect는 의존성만 선언되어 있고 사용하지 않음
- 빌드: Gradle 9.8, AGP 9.5, Kotlin 2.5 / compileSdk 37.1 (KMP 모듈은 37), 최소 SDK 26, 타겟 SDK 35

## 아키텍처
목표 구조 (2026-12 결정): **Kotlin Multiplatform + Compose Multiplatform**으로 Android·iOS의 로직과 대부분의 UI를 공유한다.
지구본만 플랫폼별 네이티브로 그린다 (Android: Mapbox Android SDK, iOS: Mapbox iOS SDK를 SwiftUI로 구현해 Compose에 삽입). 웹은 KMP 대상이 아니며 Next.js + Mapbox GL JS로 따로 만든다.
`core:model`·`core:network`·`core:data`는 KMP 모듈(androidTarget, iosArm64, iosSimulatorArm64)이다. 소스는 `src/commonMain`, 플랫폼 코드는 `src/androidMain`·`src/iosMain`.
화면 모듈(`feature:*`, `core:ui`)과 `app`은 아직 Android 전용 Jetpack Compose이며, Compose Multiplatform 전환은 `ROADMAP.md` 1단계에서 진행한다.
DI 조립은 `app`의 `TravelLogApplication`에서 `startKoin`으로 한다 (networkModule, dataModule, 화면별 module).

Multi-module Clean Architecture (Presentation–Domain–Data 레이어 분리).
Presentation 레이어는 MVVM(View + ViewModel/StateFlow) 패턴을 따른다.
의존성 방향: `feature(Presentation) → core:model(Domain) ← core:data(Data)`.
Presentation은 Domain(`core:model`)에만 의존하며 Data(`core:data`)를 직접 의존하지 않는다 (Dependency Rule).
Repository 인터페이스는 `core:model`(Domain)에 정의하고, 구현체는 `core:data`(Data)에 둔다. 역방향 의존 금지.
`app` 모듈은 DI 조립을 담당하는 composition root로서 예외적으로 `core:data`를 직접 의존한다.

## 모듈 구조
| 모듈 | 역할 |
|---|---|
| `:app` | Application, MainActivity, NavHost |
| `:feature:map` `:records` `:schedule` `:profile` `:add-record` | 화면별 Presentation |
| `:core:model` | Domain — 공유 도메인 모델 + Repository 인터페이스 |
| `:core:data` | Data — Repository 구현체, Remote/Local Data Source |
| `:core:network` | API 클라이언트, 인증 인터셉터 |
| `:core:ui` | 공통 Compose 컴포넌트/테마 |
| `:core:platform` | EXIF 파싱, Health Connect, 권한 등 플랫폼 기능 |

## 컨벤션
- Gradle: Kotlin DSL, 의존성은 Version Catalog(`gradle/libs.versions.toml`) 필수 사용
- 모듈 간 의존성은 `api`/`implementation` 구분, 순환 의존 금지
- 새 기능 추가 시 Data → Domain → Presentation 순서로 구현
- 도메인 레이어(`core:model`)에는 `android.*` import 금지 (순수 Kotlin)
- AGP 9 규칙: Android 전용 모듈은 Kotlin이 내장되어 `org.jetbrains.kotlin.android` 플러그인을 쓰지 않는다. KMP 모듈은 `com.android.kotlin.multiplatform.library` 플러그인과 `kotlin { android { ... } }` 블록을 쓴다
- 시각 타입은 `kotlin.time.Instant`, 날짜는 `kotlinx.datetime.LocalDate`

## 현재 상태 참고
로컬 Room DB와 기존 Repository 계층이 제거 진행 중이며, 위 Domain/Data 분리 규칙에 맞춰 재구축이 필요한 과도기 상태다.
