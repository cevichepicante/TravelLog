package com.travellog.core.data.mapper

import com.travellog.core.model.PlaceSearchResult
import com.travellog.core.network.dto.kakao.KakaoLocalPlaceDto

fun KakaoLocalPlaceDto.toDomain(): PlaceSearchResult = PlaceSearchResult(
    name = placeName,
    category = categoryGroupName?.takeIf { it.isNotBlank() } ?: categoryName,
    address = roadAddressName?.takeIf { it.isNotBlank() } ?: addressName,
    latitude = y.toDouble(),
    longitude = x.toDouble(),
)
