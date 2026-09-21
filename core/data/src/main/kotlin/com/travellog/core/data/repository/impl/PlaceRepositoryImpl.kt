package com.travellog.core.data.repository.impl

import com.travellog.core.data.mapper.toDomain
import com.travellog.core.model.Place
import com.travellog.core.model.PlaceSearchResult
import com.travellog.core.model.repository.PlaceRepository
import com.travellog.core.network.api.KakaoLocalApi
import com.travellog.core.network.api.PlaceApi
import com.travellog.core.network.dto.place.CreatePlaceRequest
import com.travellog.core.network.dto.place.UpdatePlaceRequest
import java.time.Instant
import javax.inject.Inject

// 국내 장소 검색은 카카오 로컬 API(dapi.kakao.com)로 직접 조회한다.
// 백엔드 places/search는 국내 커버리지가 없어 createPlace/updatePlace/deletePlace 등 저장 계열에만 사용한다.
class PlaceRepositoryImpl @Inject constructor(
    private val placeApi: PlaceApi,
    private val kakaoLocalApi: KakaoLocalApi,
) : PlaceRepository {

    override suspend fun searchPlaces(query: String, latitude: Double?, longitude: Double?): List<PlaceSearchResult> {
        if (query.isBlank()) return emptyList()
        return kakaoLocalApi.searchKeyword(query = query, x = longitude, y = latitude).documents.map { it.toDomain() }
    }

    override suspend fun createPlace(
        tripId: String,
        name: String,
        category: String?,
        address: String?,
        latitude: Double,
        longitude: Double,
        city: String?,
        country: String?,
        visitedAt: Instant,
        emoji: String?,
    ): Pair<Place, List<String>> {
        val response = placeApi.createPlace(
            CreatePlaceRequest(tripId, name, category, address, latitude, longitude, city, country, visitedAt.toString(), emoji)
        ).data
        return Pair(response.place.toDomain(), response.awardedBadgeIds)
    }

    override suspend fun updatePlace(placeId: String, emoji: String?, visitedAt: Instant?): Place =
        placeApi.updatePlace(placeId, UpdatePlaceRequest(emoji, visitedAt?.toString())).data.toDomain()

    override suspend fun deletePlace(placeId: String) {
        placeApi.deletePlace(placeId)
    }
}
