package com.travellog.core.data.mapper

import com.travellog.core.model.CoverTile
import com.travellog.core.model.Trip
import com.travellog.core.network.dto.trip.TripDto
import java.time.Instant
import java.time.LocalDate

// TODO: 현재 API 명세에는 여행의 photos/places/memos를 조회하는 엔드포인트가 없어 빈 리스트로 채운다.
// 조회 방식이 정해지면(예: 여행 상세 응답에 포함) 이 매핑을 교체해야 한다.
fun TripDto.toDomain(): Trip = Trip(
    id = id,
    title = title,
    flag = flag,
    country = country,
    cities = cities,
    startDate = LocalDate.parse(startDate),
    endDate = LocalDate.parse(endDate),
    accentColor = accentColor.hexToColorLong(),
    coverTiles = coverTiles.map { CoverTile(it.uri) },
    photos = emptyList(),
    places = emptyList(),
    memos = emptyList(),
    createdAt = Instant.parse(createdAt),
    updatedAt = Instant.parse(updatedAt),
)
