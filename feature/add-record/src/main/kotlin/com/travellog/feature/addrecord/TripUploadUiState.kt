package com.travellog.feature.addrecord

import com.travellog.core.model.Photo
import com.travellog.core.model.Place
import java.time.LocalDate

data class TripUploadUiState(
    val tripId: String? = null,
    val title: String = "",
    val country: String = "",
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val photos: List<Photo> = emptyList(),
    val places: List<Place> = emptyList(),
) {
    // 업로드 버튼 활성화 조건: 여행 제목·국가·시작일·종료일은 필수값이다.
    val isUploadEnabled: Boolean
        get() = title.isNotBlank() && country.isNotBlank() && startDate != null && endDate != null
}
