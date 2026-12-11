package com.travellog.core.model

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

// api-spec.md v2의 도메인 모델. 순수 Kotlin (Android·iOS 공용).

// ── 공통 ─────────────────────────────────────────────────────

data class Page<T>(
    val items: List<T>,
    val nextCursor: String?,
    val hasMore: Boolean,
)

/** 수정 요청에서 "바꾸지 않음"과 "null로 지움"을 구분하기 위한 값. */
sealed interface Change<out T> {
    data object Keep : Change<Nothing>
    data class To<T>(val value: T) : Change<T>
}

// ── 사용자 ───────────────────────────────────────────────────

enum class AuthProvider { GOOGLE, KAKAO, APPLE }

data class User(
    val id: String,
    val nickname: String,
    val handle: String,
    val avatarEmoji: String?,
    val stats: UserStats,
    val storageUsedBytes: Long,
    val storageTotalBytes: Long,
)

data class UserStats(
    val visitedCountryCnt: Int,
    val tripCnt: Int,
    val ownedBadgeCnt: Int,
    val scheduleCnt: Int,
    val photoCnt: Int,
    val placeCnt: Int,
)

// ── 국가 (앱 내장 geojson) ───────────────────────────────────

/** @property code ISO 3166-1 alpha-3 */
data class CountryOption(
    val code: String,
    val name: String,
)

// ── 뱃지 ─────────────────────────────────────────────────────

data class Badge(
    val id: String,
    val name: String,
    val imageUrl: String,
    val countryCode: String?,
    val isFree: Boolean,
    val isOwned: Boolean,
)

// ── 사진·영상 ────────────────────────────────────────────────

enum class MediaType { PHOTO, VIDEO }

data class Photo(
    val id: String,
    val tripId: String,
    val order: Int,
    val mediaType: MediaType,
    val url: String,
    val thumbnailUrl: String,
    val width: Int,
    val height: Int,
    val durationSec: Double?,
    val takenAt: Instant?,
    val latitude: Double?,
    val longitude: Double?,
    val memo: String?,
    val createdAt: Instant,
)

/** 업로드할 파일 정보 (presigned URL 발급 요청). */
data class UploadFile(
    val fileName: String,
    val contentType: String,
    val sizeBytes: Long,
)

/** R2 직접 업로드용 URL. */
data class UploadTicket(
    val uploadKey: String,
    val uploadUrl: String,
    val expiresAt: Instant,
)

/** 여행에 등록할 사진. 위치·시각은 EXIF에서 읽은 값이며 없으면 null. */
data class NewPhoto(
    val uploadKey: String,
    val thumbnailUploadKey: String?,
    val mediaType: MediaType,
    val width: Int,
    val height: Int,
    val durationSec: Double? = null,
    val takenAt: Instant? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val memo: String? = null,
)

data class PhotoUpdate(
    val memo: Change<String?> = Change.Keep,
    val takenAt: Change<Instant?> = Change.Keep,
    val latitude: Change<Double?> = Change.Keep,
    val longitude: Change<Double?> = Change.Keep,
    val order: Change<Int> = Change.Keep,
)

// ── 장소 ─────────────────────────────────────────────────────

enum class PlaceSource { GOOGLE, NAVER, MANUAL }

data class PlaceSearchResult(
    val source: PlaceSource,
    val sourceId: String?,
    val name: String,
    val address: String?,
    val category: String?,
    val latitude: Double,
    val longitude: Double,
)

data class Place(
    val id: String,
    val tripId: String,
    val order: Int,
    val source: PlaceSource,
    val sourceId: String?,
    val name: String,
    val address: String?,
    val category: String?,
    val latitude: Double,
    val longitude: Double,
    val visitedAt: Instant?,
    val memo: String?,
    val createdAt: Instant,
)

data class NewPlace(
    val place: PlaceSearchResult,
    val visitedAt: Instant? = null,
    val memo: String? = null,
)

data class PlaceUpdate(
    val visitedAt: Change<Instant?> = Change.Keep,
    val memo: Change<String?> = Change.Keep,
    val order: Change<Int> = Change.Keep,
)

// ── 여행 기록 ────────────────────────────────────────────────

data class CoverPhoto(val id: String, val thumbnailUrl: String)

data class TripSummary(
    val id: String,
    val title: String,
    val countryCode: String,
    val cities: List<String>,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val coverPhoto: CoverPhoto?,
    val badges: List<Badge>,
    val photoCnt: Int,
    val placeCnt: Int,
)

data class Trip(
    val id: String,
    val title: String,
    val countryCode: String,
    val cities: List<String>,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val coverPhoto: CoverPhoto?,
    val badges: List<Badge>,
    val photos: List<Photo>,
    val places: List<Place>,
    val fromScheduleId: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

/** 여행·일정 생성 입력. title은 필수 (사용자 미입력 시 앱이 날짜 + 국가로 채움). */
data class TripInput(
    val title: String,
    val countryCode: String,
    val cities: List<String>,
    val startDate: LocalDate,
    val endDate: LocalDate,
)

data class TripUpdate(
    val title: String? = null,
    val countryCode: String? = null,
    val cities: List<String>? = null,
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
)

// ── 일정 ─────────────────────────────────────────────────────

data class Schedule(
    val id: String,
    val title: String,
    val countryCode: String,
    val cities: List<String>,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val memo: String?,
    /** 기록으로 저장했으면 생성된 여행 ID */
    val tripId: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class ScheduleUpdate(
    val trip: TripUpdate = TripUpdate(),
    val memo: Change<String?> = Change.Keep,
)

// ── 지구본 ───────────────────────────────────────────────────

data class VisitedCountry(
    val countryCode: String,
    val tripCnt: Int,
    val lastVisitedAt: LocalDate,
)

data class CountryDetail(
    val countryCode: String,
    /** 이 나라 여행들에 등록된 뱃지 (중복 제거) */
    val badges: List<Badge>,
    val trips: List<TripSummary>,
)
