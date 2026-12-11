package com.travellog.core.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.auth.authProvider
import io.ktor.client.plugins.auth.providers.BearerAuthProvider
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import kotlinx.serialization.json.JsonObject

/** api-spec.md v2 엔드포인트. 경로는 baseUrl(`.../v1/`) 기준 상대 경로. */
class TravelLogApi(private val client: HttpClient) {

    /** 로그인·로그아웃 후 캐시된 토큰을 비워 다음 요청에서 다시 읽게 한다. */
    fun resetAuthCache() {
        client.authProvider<BearerAuthProvider>()?.clearToken()
    }

    // ── Auth ─────────────────────────────────────────────────
    suspend fun signUp(body: SignUpRequest): AuthResultDto =
        client.post("auth/sign-up") { setBody(body) }.body<DataDto<AuthResultDto>>().data

    suspend fun signIn(body: SignInRequest): AuthResultDto =
        client.post("auth/sign-in") { setBody(body) }.body<DataDto<AuthResultDto>>().data

    suspend fun signOut() {
        client.post("auth/sign-out")
    }

    // ── Users ────────────────────────────────────────────────
    suspend fun getMe(): UserDto = client.get("users/me").body<DataDto<UserDto>>().data

    suspend fun updateMe(patch: JsonObject): UserDto =
        client.patch("users/me") { setBody(patch) }.body<DataDto<UserDto>>().data

    // ── Trips ────────────────────────────────────────────────
    suspend fun getTrips(q: String?, countryCode: String?, cursor: String?, limit: Int?): PageDto<TripSummaryDto> =
        client.get("trips") {
            parameter("q", q)
            parameter("countryCode", countryCode)
            parameter("cursor", cursor)
            parameter("limit", limit)
        }.body<DataDto<PageDto<TripSummaryDto>>>().data

    suspend fun getTrip(tripId: String): TripDto = client.get("trips/$tripId").body<DataDto<TripDto>>().data

    suspend fun createTrip(body: TripInputDto): TripDto =
        client.post("trips") { setBody(body) }.body<DataDto<TripDto>>().data

    suspend fun updateTrip(tripId: String, patch: JsonObject): TripDto =
        client.patch("trips/$tripId") { setBody(patch) }.body<DataDto<TripDto>>().data

    suspend fun deleteTrip(tripId: String) {
        client.delete("trips/$tripId")
    }

    // ── Uploads · Photos ─────────────────────────────────────
    suspend fun createPresignedUrls(body: PresignRequest): List<UploadTicketDto> =
        client.post("uploads/presigned-urls") { setBody(body) }.body<DataDto<ItemsDto<UploadTicketDto>>>().data.items

    suspend fun addPhotos(tripId: String, body: AddPhotosRequest): List<PhotoDto> =
        client.post("trips/$tripId/photos") { setBody(body) }.body<DataDto<ItemsDto<PhotoDto>>>().data.items

    suspend fun updatePhoto(photoId: String, patch: JsonObject): PhotoDto =
        client.patch("photos/$photoId") { setBody(patch) }.body<DataDto<PhotoDto>>().data

    suspend fun deletePhoto(photoId: String) {
        client.delete("photos/$photoId")
    }

    // ── Places ───────────────────────────────────────────────
    suspend fun searchPlaces(q: String, countryCode: String?, latitude: Double?, longitude: Double?): List<PlaceSearchResultDto> =
        client.get("places/search") {
            parameter("q", q)
            parameter("countryCode", countryCode)
            parameter("latitude", latitude)
            parameter("longitude", longitude)
        }.body<DataDto<ItemsDto<PlaceSearchResultDto>>>().data.items

    suspend fun addPlaces(tripId: String, body: AddPlacesRequest): List<PlaceDto> =
        client.post("trips/$tripId/places") { setBody(body) }.body<DataDto<ItemsDto<PlaceDto>>>().data.items

    suspend fun updatePlace(placeId: String, patch: JsonObject): PlaceDto =
        client.patch("places/$placeId") { setBody(patch) }.body<DataDto<PlaceDto>>().data

    suspend fun deletePlace(placeId: String) {
        client.delete("places/$placeId")
    }

    // ── Map ──────────────────────────────────────────────────
    suspend fun getVisitedCountries(): List<VisitedCountryDto> =
        client.get("map/countries").body<DataDto<ItemsDto<VisitedCountryDto>>>().data.items

    suspend fun getCountryDetail(countryCode: String): CountryDetailDto =
        client.get("map/countries/$countryCode").body<DataDto<CountryDetailDto>>().data

    // ── Badges ───────────────────────────────────────────────
    suspend fun getBadges(countryCode: String?, ownedOnly: Boolean): List<BadgeDto> =
        client.get("badges") {
            parameter("countryCode", countryCode)
            if (ownedOnly) parameter("owned", "true")
        }.body<DataDto<ItemsDto<BadgeDto>>>().data.items

    suspend fun setTripBadges(tripId: String, body: SetTripBadgesRequest): List<BadgeDto> =
        client.put("trips/$tripId/badges") { setBody(body) }.body<DataDto<ItemsDto<BadgeDto>>>().data.items

    // ── Schedules ────────────────────────────────────────────
    suspend fun getSchedules(cursor: String?, limit: Int?): PageDto<ScheduleDto> =
        client.get("schedules") {
            parameter("cursor", cursor)
            parameter("limit", limit)
        }.body<DataDto<PageDto<ScheduleDto>>>().data

    suspend fun getSchedule(scheduleId: String): ScheduleDto =
        client.get("schedules/$scheduleId").body<DataDto<ScheduleDto>>().data

    suspend fun createSchedule(body: ScheduleInputDto): ScheduleDto =
        client.post("schedules") { setBody(body) }.body<DataDto<ScheduleDto>>().data

    suspend fun updateSchedule(scheduleId: String, patch: JsonObject): ScheduleDto =
        client.patch("schedules/$scheduleId") { setBody(patch) }.body<DataDto<ScheduleDto>>().data

    suspend fun deleteSchedule(scheduleId: String) {
        client.delete("schedules/$scheduleId")
    }

    suspend fun convertScheduleToTrip(scheduleId: String, override: JsonObject): TripDto =
        client.post("schedules/$scheduleId/trip") { setBody(override) }.body<DataDto<TripDto>>().data
}
