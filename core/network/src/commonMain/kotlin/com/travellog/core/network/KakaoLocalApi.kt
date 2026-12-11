package com.travellog.core.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// 임시: 서버의 장소 검색(GET /places/search)이 구현되기 전까지 카카오 로컬 API를 앱에서 직접 호출한다.
// 서버 구현 후 삭제하고 TravelLogApi.searchPlaces로 바꾼다. (웹에서는 CORS 때문에 쓸 수 없음)

@Serializable
data class KakaoKeywordResponse(val documents: List<KakaoPlaceDto>)

@Serializable
data class KakaoPlaceDto(
    val id: String,
    @SerialName("place_name") val placeName: String,
    @SerialName("category_group_name") val categoryGroupName: String = "",
    @SerialName("address_name") val addressName: String = "",
    @SerialName("road_address_name") val roadAddressName: String = "",
    val x: String,
    val y: String,
)

class KakaoLocalApi(restApiKey: String) {
    private val client = HttpClient {
        install(ContentNegotiation) { json(TravelLogJson) }
        install(HttpTimeout) { requestTimeoutMillis = 10_000 }
        defaultRequest {
            url("https://dapi.kakao.com/")
            header("Authorization", "KakaoAK $restApiKey")
        }
    }

    suspend fun searchKeyword(query: String, longitude: Double?, latitude: Double?): List<KakaoPlaceDto> =
        client.get("v2/local/search/keyword.json") {
            parameter("query", query)
            parameter("x", longitude)
            parameter("y", latitude)
        }.body<KakaoKeywordResponse>().documents
}
