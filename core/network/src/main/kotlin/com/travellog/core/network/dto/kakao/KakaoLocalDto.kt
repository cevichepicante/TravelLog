package com.travellog.core.network.dto.kakao

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class KakaoLocalSearchResponse(
    val meta: KakaoLocalMetaDto,
    val documents: List<KakaoLocalPlaceDto>,
)

@Serializable
data class KakaoLocalMetaDto(
    @SerialName("total_count") val totalCount: Int,
    @SerialName("pageable_count") val pageableCount: Int,
    @SerialName("is_end") val isEnd: Boolean,
)

@Serializable
data class KakaoLocalPlaceDto(
    @SerialName("place_name") val placeName: String,
    @SerialName("category_name") val categoryName: String? = null,
    @SerialName("category_group_name") val categoryGroupName: String? = null,
    @SerialName("address_name") val addressName: String? = null,
    @SerialName("road_address_name") val roadAddressName: String? = null,
    val x: String,
    val y: String,
)
