package com.travellog.core.data

import com.travellog.core.model.Badge
import com.travellog.core.model.Change
import com.travellog.core.model.CountryDetail
import com.travellog.core.model.CoverPhoto
import com.travellog.core.model.MediaType
import com.travellog.core.model.NewPhoto
import com.travellog.core.model.NewPlace
import com.travellog.core.model.Page
import com.travellog.core.model.Photo
import com.travellog.core.model.Place
import com.travellog.core.model.PlaceSearchResult
import com.travellog.core.model.PlaceSource
import com.travellog.core.model.Schedule
import com.travellog.core.model.Trip
import com.travellog.core.model.TripInput
import com.travellog.core.model.TripSummary
import com.travellog.core.model.TripUpdate
import com.travellog.core.model.UploadFile
import com.travellog.core.model.UploadTicket
import com.travellog.core.model.User
import com.travellog.core.model.UserStats
import com.travellog.core.model.VisitedCountry
import com.travellog.core.network.BadgeDto
import com.travellog.core.network.CountryDetailDto
import com.travellog.core.network.CoverPhotoDto
import com.travellog.core.network.KakaoPlaceDto
import com.travellog.core.network.NewPhotoDto
import com.travellog.core.network.NewPlaceDto
import com.travellog.core.network.PageDto
import com.travellog.core.network.PhotoDto
import com.travellog.core.network.PlaceDto
import com.travellog.core.network.PlaceSearchResultDto
import com.travellog.core.network.ScheduleDto
import com.travellog.core.network.TripDto
import com.travellog.core.network.TripInputDto
import com.travellog.core.network.TripSummaryDto
import com.travellog.core.network.UploadFileDto
import com.travellog.core.network.UploadTicketDto
import com.travellog.core.network.UserDto
import com.travellog.core.network.VisitedCountryDto
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

// ── DTO → 도메인 ──────────────────────────────────────────────

internal fun <D, T> PageDto<D>.toDomain(map: (D) -> T) = Page(items.map(map), nextCursor, hasMore)

internal fun UserDto.toDomain() = User(
    id = id, nickname = nickname, handle = handle, avatarEmoji = avatarEmoji,
    stats = with(stats) { UserStats(visitedCountryCnt, tripCnt, ownedBadgeCnt, scheduleCnt, photoCnt, placeCnt) },
    storageUsedBytes = storageUsedBytes, storageTotalBytes = storageTotalBytes,
)

internal fun BadgeDto.toDomain() = Badge(id, name, imageUrl, countryCode, isFree, isOwned)

internal fun CoverPhotoDto.toDomain() = CoverPhoto(id, thumbnailUrl)

internal fun PhotoDto.toDomain() = Photo(
    id = id, tripId = tripId, order = order, mediaType = MediaType.valueOf(mediaType),
    url = url, thumbnailUrl = thumbnailUrl, width = width, height = height, durationSec = durationSec,
    takenAt = takenAt?.let(Instant::parse), latitude = latitude, longitude = longitude, memo = memo,
    createdAt = Instant.parse(createdAt),
)

internal fun PlaceSearchResultDto.toDomain() = PlaceSearchResult(
    PlaceSource.valueOf(source), sourceId, name, address, category, latitude, longitude,
)

internal fun PlaceDto.toDomain() = Place(
    id = id, tripId = tripId, order = order, source = PlaceSource.valueOf(source), sourceId = sourceId,
    name = name, address = address, category = category, latitude = latitude, longitude = longitude,
    visitedAt = visitedAt?.let(Instant::parse), memo = memo, createdAt = Instant.parse(createdAt),
)

internal fun TripSummaryDto.toDomain() = TripSummary(
    id = id, title = title, countryCode = countryCode, cities = cities,
    startDate = LocalDate.parse(startDate), endDate = LocalDate.parse(endDate),
    coverPhoto = coverPhoto?.toDomain(), badges = badges.map { it.toDomain() },
    photoCnt = photoCnt, placeCnt = placeCnt,
)

internal fun TripDto.toDomain() = Trip(
    id = id, title = title, countryCode = countryCode, cities = cities,
    startDate = LocalDate.parse(startDate), endDate = LocalDate.parse(endDate),
    coverPhoto = coverPhoto?.toDomain(), badges = badges.map { it.toDomain() },
    photos = photos.map { it.toDomain() }.sortedBy { it.order },
    places = places.map { it.toDomain() }.sortedBy { it.order },
    fromScheduleId = fromScheduleId,
    createdAt = Instant.parse(createdAt), updatedAt = Instant.parse(updatedAt),
)

internal fun ScheduleDto.toDomain() = Schedule(
    id = id, title = title, countryCode = countryCode, cities = cities,
    startDate = LocalDate.parse(startDate), endDate = LocalDate.parse(endDate),
    memo = memo, tripId = tripId,
    createdAt = Instant.parse(createdAt), updatedAt = Instant.parse(updatedAt),
)

internal fun VisitedCountryDto.toDomain() = VisitedCountry(countryCode, tripCnt, LocalDate.parse(lastVisitedAt))

internal fun CountryDetailDto.toDomain() = CountryDetail(
    countryCode, badges.map { it.toDomain() }, trips.map { it.toDomain() },
)

internal fun UploadTicketDto.toDomain() = UploadTicket(uploadKey, uploadUrl, Instant.parse(expiresAt))

/** 임시 카카오 검색 결과. 서버 스펙의 source에는 KAKAO가 없으므로 MANUAL로 등록된다. */
internal fun KakaoPlaceDto.toDomain() = PlaceSearchResult(
    source = PlaceSource.MANUAL,
    sourceId = null,
    name = placeName,
    address = roadAddressName.ifBlank { addressName }.ifBlank { null },
    category = categoryGroupName.ifBlank { null },
    latitude = y.toDouble(),
    longitude = x.toDouble(),
)

// ── 도메인 → 요청 DTO ─────────────────────────────────────────

internal fun TripInput.toDto() = TripInputDto(title, countryCode, cities, startDate.toString(), endDate.toString())

internal fun UploadFile.toDto() = UploadFileDto(fileName, contentType, sizeBytes)

internal fun NewPhoto.toDto() = NewPhotoDto(
    uploadKey, thumbnailUploadKey, mediaType.name, width, height, durationSec,
    takenAt?.toString(), latitude, longitude, memo,
)

internal fun NewPlace.toDto() = NewPlaceDto(
    place.source.name, place.sourceId, place.name, place.address, place.category,
    place.latitude, place.longitude, visitedAt?.toString(), memo,
)

// ── PATCH 본문: 바꾼 필드만 담고, Change.To(null)은 null로 보내 값을 지운다 ──

internal fun TripUpdate.toPatch(): JsonObject = buildJsonObject { putTripUpdate(this@toPatch) }

internal fun JsonObjectBuilder.putTripUpdate(update: TripUpdate) {
    update.title?.let { put("title", JsonPrimitive(it)) }
    update.countryCode?.let { put("countryCode", JsonPrimitive(it)) }
    update.cities?.let { cities -> put("cities", JsonArray(cities.map(::JsonPrimitive))) }
    update.startDate?.let { put("startDate", JsonPrimitive(it.toString())) }
    update.endDate?.let { put("endDate", JsonPrimitive(it.toString())) }
}

internal fun JsonObjectBuilder.putChange(key: String, change: Change<Any?>) {
    if (change is Change.To) {
        put(
            key,
            when (val v = change.value) {
                null -> JsonNull
                is Number -> JsonPrimitive(v)
                is Boolean -> JsonPrimitive(v)
                else -> JsonPrimitive(v.toString()) // String, Instant
            },
        )
    }
}
