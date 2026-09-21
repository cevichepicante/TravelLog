package com.travellog.core.data.mapper

import com.travellog.core.model.CoverTile
import com.travellog.core.model.TimelineItem
import com.travellog.core.model.Trip
import com.travellog.core.network.dto.trip.TimelineItemDto
import com.travellog.core.network.dto.trip.TripDto
import java.time.Instant
import java.time.LocalDate

// TODO: photos/places/memos는 TripDto에 없고 별도 getTimeline() 응답에만 있음.
// 현재는 임시로 빈 리스트를 채워 컴파일만 통과시킨 상태 — getTrip()에서 getTimeline()과 합쳐 채우는 방식으로 교체 필요.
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

fun TimelineItemDto.toDomain(order: Int = 0): TimelineItem {
    val timestamp = Instant.parse(timestamp)
    return when (type) {
        "PHOTO" -> TimelineItem.PhotoItem(timestamp, requireNotNull(photo) { "timeline PHOTO item missing photo" }.toDomain(order))
        "PLACE" -> TimelineItem.PlaceItem(timestamp, requireNotNull(place) { "timeline PLACE item missing place" }.toDomain(order))
        "MEMO" -> TimelineItem.MemoItem(timestamp, requireNotNull(memo) { "timeline MEMO item missing memo" }.toDomain(order))
        else -> error("Unknown timeline item type: $type")
    }
}
