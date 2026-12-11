package com.travellog.core.network

import kotlinx.serialization.Serializable

// api-spec.md v2의 JSON 형식. 날짜·시각은 문자열로 받고 core:data에서 변환한다.

// ── 공통 래퍼 ────────────────────────────────────────────────

@Serializable data class DataDto<T>(val data: T)
@Serializable data class ItemsDto<T>(val items: List<T>)
@Serializable data class PageDto<T>(val items: List<T>, val nextCursor: String? = null, val hasMore: Boolean = false)
@Serializable data class ErrorBodyDto(val error: ErrorDto)
@Serializable data class ErrorDto(val code: String, val message: String)

// ── Auth · Users ─────────────────────────────────────────────

@Serializable data class SignUpRequest(val provider: String, val idToken: String, val nickname: String, val handle: String)
@Serializable data class SignInRequest(val provider: String, val idToken: String)
@Serializable data class RefreshRequest(val refreshToken: String)
@Serializable data class TokensDto(val accessToken: String, val refreshToken: String)
@Serializable data class AuthResultDto(val accessToken: String, val refreshToken: String, val user: UserDto)

@Serializable
data class UserDto(
    val id: String,
    val nickname: String,
    val handle: String,
    val avatarEmoji: String? = null,
    val stats: UserStatsDto,
    val storageUsedBytes: Long,
    val storageTotalBytes: Long,
)

@Serializable
data class UserStatsDto(
    val visitedCountryCnt: Int,
    val tripCnt: Int,
    val ownedBadgeCnt: Int,
    val scheduleCnt: Int,
    val photoCnt: Int,
    val placeCnt: Int,
)

// ── Badges ───────────────────────────────────────────────────

@Serializable
data class BadgeDto(
    val id: String,
    val name: String,
    val imageUrl: String,
    val countryCode: String? = null,
    val isFree: Boolean,
    val isOwned: Boolean,
)

@Serializable data class SetTripBadgesRequest(val badgeIds: List<String>)

// ── Photos ───────────────────────────────────────────────────

@Serializable
data class PhotoDto(
    val id: String,
    val tripId: String,
    val order: Int,
    val mediaType: String,
    val url: String,
    val thumbnailUrl: String,
    val width: Int,
    val height: Int,
    val durationSec: Double? = null,
    val takenAt: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val memo: String? = null,
    val createdAt: String,
)

@Serializable data class UploadFileDto(val fileName: String, val contentType: String, val sizeBytes: Long)
@Serializable data class PresignRequest(val files: List<UploadFileDto>)
@Serializable data class UploadTicketDto(val uploadKey: String, val uploadUrl: String, val expiresAt: String)

@Serializable
data class NewPhotoDto(
    val uploadKey: String,
    val thumbnailUploadKey: String?,
    val mediaType: String,
    val width: Int,
    val height: Int,
    val durationSec: Double?,
    val takenAt: String?,
    val latitude: Double?,
    val longitude: Double?,
    val memo: String?,
)

@Serializable data class AddPhotosRequest(val items: List<NewPhotoDto>)

// ── Places ───────────────────────────────────────────────────

@Serializable
data class PlaceSearchResultDto(
    val source: String,
    val sourceId: String? = null,
    val name: String,
    val address: String? = null,
    val category: String? = null,
    val latitude: Double,
    val longitude: Double,
)

@Serializable
data class PlaceDto(
    val id: String,
    val tripId: String,
    val order: Int,
    val source: String,
    val sourceId: String? = null,
    val name: String,
    val address: String? = null,
    val category: String? = null,
    val latitude: Double,
    val longitude: Double,
    val visitedAt: String? = null,
    val memo: String? = null,
    val createdAt: String,
)

@Serializable
data class NewPlaceDto(
    val source: String,
    val sourceId: String?,
    val name: String,
    val address: String?,
    val category: String?,
    val latitude: Double,
    val longitude: Double,
    val visitedAt: String?,
    val memo: String?,
)

@Serializable data class AddPlacesRequest(val items: List<NewPlaceDto>)

// ── Trips ────────────────────────────────────────────────────

@Serializable data class CoverPhotoDto(val id: String, val thumbnailUrl: String)

@Serializable
data class TripSummaryDto(
    val id: String,
    val title: String,
    val countryCode: String,
    val cities: List<String> = emptyList(),
    val startDate: String,
    val endDate: String,
    val coverPhoto: CoverPhotoDto? = null,
    val badges: List<BadgeDto> = emptyList(),
    val photoCnt: Int = 0,
    val placeCnt: Int = 0,
)

@Serializable
data class TripDto(
    val id: String,
    val title: String,
    val countryCode: String,
    val cities: List<String> = emptyList(),
    val startDate: String,
    val endDate: String,
    val coverPhoto: CoverPhotoDto? = null,
    val badges: List<BadgeDto> = emptyList(),
    val photos: List<PhotoDto> = emptyList(),
    val places: List<PlaceDto> = emptyList(),
    val fromScheduleId: String? = null,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class TripInputDto(
    val title: String,
    val countryCode: String,
    val cities: List<String>,
    val startDate: String,
    val endDate: String,
)

// ── Schedules ────────────────────────────────────────────────

@Serializable
data class ScheduleDto(
    val id: String,
    val title: String,
    val countryCode: String,
    val cities: List<String> = emptyList(),
    val startDate: String,
    val endDate: String,
    val memo: String? = null,
    val tripId: String? = null,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class ScheduleInputDto(
    val title: String,
    val countryCode: String,
    val cities: List<String>,
    val startDate: String,
    val endDate: String,
    val memo: String?,
)

// ── Map ──────────────────────────────────────────────────────

@Serializable data class VisitedCountryDto(val countryCode: String, val tripCnt: Int, val lastVisitedAt: String)

@Serializable
data class CountryDetailDto(
    val countryCode: String,
    val badges: List<BadgeDto> = emptyList(),
    val trips: List<TripSummaryDto> = emptyList(),
)
