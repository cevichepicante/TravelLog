package com.travellog.core.model.repository

import com.travellog.core.model.AuthProvider
import com.travellog.core.model.Badge
import com.travellog.core.model.CountryDetail
import com.travellog.core.model.CountryOption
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
import kotlinx.coroutines.flow.Flow

// Repository 인터페이스 (Domain). 구현은 core:data.
// 서버 오류는 ApiException(core:network)으로 전달된다.

interface AuthRepository {
    val isSignedIn: Flow<Boolean>
    suspend fun signUp(provider: AuthProvider, idToken: String, nickname: String, handle: String): User
    suspend fun signIn(provider: AuthProvider, idToken: String): User
    suspend fun signOut()
}

interface UserRepository {
    suspend fun getMe(): User
    suspend fun updateMe(nickname: String? = null, avatarEmoji: String? = null): User
}

interface TripRepository {
    suspend fun getTrips(
        query: String? = null,
        countryCode: String? = null,
        cursor: String? = null,
        limit: Int? = null,
    ): Page<TripSummary>
    suspend fun getTrip(tripId: String): Trip
    suspend fun createTrip(input: TripInput): Trip
    suspend fun updateTrip(tripId: String, update: TripUpdate): Trip
    suspend fun deleteTrip(tripId: String)
}

interface PhotoRepository {
    suspend fun requestUploads(files: List<UploadFile>): List<UploadTicket>
    suspend fun addPhotos(tripId: String, photos: List<NewPhoto>): List<Photo>
    suspend fun updatePhoto(photoId: String, update: PhotoUpdate): Photo
    suspend fun deletePhoto(photoId: String)
}

interface PlaceRepository {
    suspend fun searchPlaces(
        query: String,
        countryCode: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
    ): List<PlaceSearchResult>
    suspend fun addPlaces(tripId: String, places: List<NewPlace>): List<Place>
    suspend fun updatePlace(placeId: String, update: PlaceUpdate): Place
    suspend fun deletePlace(placeId: String)
}

interface MapRepository {
    /** 여행 기록이 있는 나라 (지구본 마킹) */
    suspend fun getVisitedCountries(): List<VisitedCountry>
    /** 나라 탭: 뱃지 + 여행 목록 */
    suspend fun getCountryDetail(countryCode: String): CountryDetail
}

interface BadgeRepository {
    suspend fun getBadges(countryCode: String? = null, ownedOnly: Boolean = false): List<Badge>
    /** 여행의 뱃지 목록을 통째로 교체한다. 빈 목록이면 모두 해제. */
    suspend fun setTripBadges(tripId: String, badgeIds: List<String>): List<Badge>
}

interface ScheduleRepository {
    suspend fun getSchedules(cursor: String? = null, limit: Int? = null): Page<Schedule>
    suspend fun getSchedule(scheduleId: String): Schedule
    suspend fun createSchedule(input: TripInput, memo: String? = null): Schedule
    suspend fun updateSchedule(scheduleId: String, update: ScheduleUpdate): Schedule
    suspend fun deleteSchedule(scheduleId: String)
    /** "기록으로 저장": 일정 내용으로 여행을 만든다. override로 실제 다녀온 날짜 등을 덮어쓸 수 있다. */
    suspend fun convertToTrip(scheduleId: String, override: TripUpdate = TripUpdate()): Trip
}

/** 앱에 내장된 국가 데이터 (countries.geojson) */
interface CountryRepository {
    suspend fun searchCountries(query: String): List<CountryOption>
}
