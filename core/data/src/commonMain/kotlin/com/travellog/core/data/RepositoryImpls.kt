package com.travellog.core.data

import com.travellog.core.model.AuthProvider
import com.travellog.core.model.Badge
import com.travellog.core.model.CountryDetail
import com.travellog.core.model.NewPhoto
import com.travellog.core.model.NewPlace
import com.travellog.core.model.Page
import com.travellog.core.model.Photo
import com.travellog.core.model.PhotoUpdate
import com.travellog.core.model.Place
import com.travellog.core.model.PlaceSearchResult
import com.travellog.core.model.PlaceUpdate
import com.travellog.core.model.Schedule
import com.travellog.core.model.ScheduleUpdate
import com.travellog.core.model.Trip
import com.travellog.core.model.TripInput
import com.travellog.core.model.TripSummary
import com.travellog.core.model.TripUpdate
import com.travellog.core.model.UploadFile
import com.travellog.core.model.UploadTicket
import com.travellog.core.model.User
import com.travellog.core.model.VisitedCountry
import com.travellog.core.model.repository.AuthRepository
import com.travellog.core.model.repository.BadgeRepository
import com.travellog.core.model.repository.MapRepository
import com.travellog.core.model.repository.PhotoRepository
import com.travellog.core.model.repository.PlaceRepository
import com.travellog.core.model.repository.ScheduleRepository
import com.travellog.core.model.repository.TripRepository
import com.travellog.core.model.repository.UserRepository
import com.travellog.core.network.AddPhotosRequest
import com.travellog.core.network.AddPlacesRequest
import com.travellog.core.network.AuthResultDto
import com.travellog.core.network.AuthTokens
import com.travellog.core.network.KakaoLocalApi
import com.travellog.core.network.PresignRequest
import com.travellog.core.network.ScheduleInputDto
import com.travellog.core.network.SetTripBadgesRequest
import com.travellog.core.network.SignInRequest
import com.travellog.core.network.SignUpRequest
import com.travellog.core.network.TokenStore
import com.travellog.core.network.TravelLogApi
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

internal class AuthRepositoryImpl(
    private val api: TravelLogApi,
    private val tokenStore: DataStoreTokenStore,
) : AuthRepository {
    override val isSignedIn: Flow<Boolean> = tokenStore.isSignedIn

    override suspend fun signUp(provider: AuthProvider, idToken: String, nickname: String, handle: String): User =
        saveSession(api.signUp(SignUpRequest(provider.name, idToken, nickname, handle)))

    override suspend fun signIn(provider: AuthProvider, idToken: String): User =
        saveSession(api.signIn(SignInRequest(provider.name, idToken)))

    override suspend fun signOut() {
        runCatching { api.signOut() } // 서버 실패와 관계없이 로컬 세션은 지운다
        tokenStore.clear()
        api.resetAuthCache()
    }

    private suspend fun saveSession(result: AuthResultDto): User {
        tokenStore.save(AuthTokens(result.accessToken, result.refreshToken))
        api.resetAuthCache()
        return result.user.toDomain()
    }
}

internal class UserRepositoryImpl(private val api: TravelLogApi) : UserRepository {
    override suspend fun getMe(): User = api.getMe().toDomain()

    override suspend fun updateMe(nickname: String?, avatarEmoji: String?): User =
        api.updateMe(
            buildJsonObject {
                nickname?.let { put("nickname", JsonPrimitive(it)) }
                avatarEmoji?.let { put("avatarEmoji", JsonPrimitive(it)) }
            },
        ).toDomain()
}

internal class TripRepositoryImpl(private val api: TravelLogApi) : TripRepository {
    override suspend fun getTrips(query: String?, countryCode: String?, cursor: String?, limit: Int?): Page<TripSummary> =
        api.getTrips(query, countryCode, cursor, limit).toDomain { it.toDomain() }

    override suspend fun getTrip(tripId: String): Trip = api.getTrip(tripId).toDomain()

    override suspend fun createTrip(input: TripInput): Trip = api.createTrip(input.toDto()).toDomain()

    override suspend fun updateTrip(tripId: String, update: TripUpdate): Trip =
        api.updateTrip(tripId, update.toPatch()).toDomain()

    override suspend fun deleteTrip(tripId: String) = api.deleteTrip(tripId)
}

internal class PhotoRepositoryImpl(private val api: TravelLogApi) : PhotoRepository {
    override suspend fun requestUploads(files: List<UploadFile>): List<UploadTicket> =
        api.createPresignedUrls(PresignRequest(files.map { it.toDto() })).map { it.toDomain() }

    override suspend fun addPhotos(tripId: String, photos: List<NewPhoto>): List<Photo> =
        api.addPhotos(tripId, AddPhotosRequest(photos.map { it.toDto() })).map { it.toDomain() }

    override suspend fun updatePhoto(photoId: String, update: PhotoUpdate): Photo =
        api.updatePhoto(
            photoId,
            buildJsonObject {
                putChange("memo", update.memo)
                putChange("takenAt", update.takenAt)
                putChange("latitude", update.latitude)
                putChange("longitude", update.longitude)
                putChange("order", update.order)
            },
        ).toDomain()

    override suspend fun deletePhoto(photoId: String) = api.deletePhoto(photoId)
}

internal class PlaceRepositoryImpl(
    private val api: TravelLogApi,
    private val kakaoLocalApi: KakaoLocalApi,
) : PlaceRepository {
    // 임시: 서버 검색 구현 전까지 카카오 로컬 API로 검색 (국내 위주)
    override suspend fun searchPlaces(
        query: String,
        countryCode: String?,
        latitude: Double?,
        longitude: Double?,
    ): List<PlaceSearchResult> = kakaoLocalApi.searchKeyword(query, longitude, latitude).map { it.toDomain() }

    override suspend fun addPlaces(tripId: String, places: List<NewPlace>): List<Place> =
        api.addPlaces(tripId, AddPlacesRequest(places.map { it.toDto() })).map { it.toDomain() }

    override suspend fun updatePlace(placeId: String, update: PlaceUpdate): Place =
        api.updatePlace(
            placeId,
            buildJsonObject {
                putChange("visitedAt", update.visitedAt)
                putChange("memo", update.memo)
                putChange("order", update.order)
            },
        ).toDomain()

    override suspend fun deletePlace(placeId: String) = api.deletePlace(placeId)
}

internal class MapRepositoryImpl(private val api: TravelLogApi) : MapRepository {
    override suspend fun getVisitedCountries(): List<VisitedCountry> = api.getVisitedCountries().map { it.toDomain() }

    override suspend fun getCountryDetail(countryCode: String): CountryDetail =
        api.getCountryDetail(countryCode).toDomain()
}

internal class BadgeRepositoryImpl(private val api: TravelLogApi) : BadgeRepository {
    override suspend fun getBadges(countryCode: String?, ownedOnly: Boolean): List<Badge> =
        api.getBadges(countryCode, ownedOnly).map { it.toDomain() }

    override suspend fun setTripBadges(tripId: String, badgeIds: List<String>): List<Badge> =
        api.setTripBadges(tripId, SetTripBadgesRequest(badgeIds)).map { it.toDomain() }
}

internal class ScheduleRepositoryImpl(private val api: TravelLogApi) : ScheduleRepository {
    override suspend fun getSchedules(cursor: String?, limit: Int?): Page<Schedule> =
        api.getSchedules(cursor, limit).toDomain { it.toDomain() }

    override suspend fun getSchedule(scheduleId: String): Schedule = api.getSchedule(scheduleId).toDomain()

    override suspend fun createSchedule(input: TripInput, memo: String?): Schedule =
        api.createSchedule(
            ScheduleInputDto(input.title, input.countryCode, input.cities, input.startDate.toString(), input.endDate.toString(), memo),
        ).toDomain()

    override suspend fun updateSchedule(scheduleId: String, update: ScheduleUpdate): Schedule =
        api.updateSchedule(
            scheduleId,
            buildJsonObject {
                putTripUpdate(update.trip)
                putChange("memo", update.memo)
            },
        ).toDomain()

    override suspend fun deleteSchedule(scheduleId: String) = api.deleteSchedule(scheduleId)

    override suspend fun convertToTrip(scheduleId: String, override: TripUpdate): Trip =
        api.convertScheduleToTrip(scheduleId, override.toPatch()).toDomain()
}
