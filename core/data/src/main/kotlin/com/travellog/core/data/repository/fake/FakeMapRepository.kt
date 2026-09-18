package com.travellog.core.data.repository.fake

import com.travellog.core.model.FriendMapPin
import com.travellog.core.model.MapPin
import com.travellog.core.model.VisitedCountry
import com.travellog.core.model.repository.MapRepository
import java.time.Instant
import javax.inject.Inject

// 화면 프로토타이핑용 임시 구현체. 실제 백엔드 연동 전까지 RepositoryModule에서 이 클래스를 바인딩한다.
class FakeMapRepository @Inject constructor() : MapRepository {

    override suspend fun getMyPins(): List<MapPin> = listOf(
        MapPin(
            photoId = "photo-1",
            thumbnailUrl = "https://picsum.photos/seed/photo1/200",
            latitude = 37.5665,
            longitude = 126.9780,
            takenAt = Instant.parse("2025-03-15T10:00:00Z"),
        ),
        MapPin(
            photoId = "photo-2",
            thumbnailUrl = "https://picsum.photos/seed/photo2/200",
            latitude = 35.6762,
            longitude = 139.6503,
            takenAt = Instant.parse("2025-06-01T10:00:00Z"),
        ),
    )

    override suspend fun getFriendPins(): List<FriendMapPin> = emptyList()

    override suspend fun getVisitedCountries(): List<VisitedCountry> = listOf(
        VisitedCountry(countryCode = "KOR", country = "대한민국", flag = "🇰🇷", tripCount = 5),
        VisitedCountry(countryCode = "JPN", country = "일본", flag = "🇯🇵", tripCount = 3),
        VisitedCountry(countryCode = "FRA", country = "프랑스", flag = "🇫🇷", tripCount = 1),
    )
}