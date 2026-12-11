package com.travellog.feature.addrecord

import com.travellog.core.model.CountryOption
import com.travellog.core.model.MediaType
import com.travellog.core.model.PlaceSearchResult
import kotlinx.datetime.LocalDate

/** 업로드 전, 기기에 있는 사진·영상 */
data class MediaDraft(
    val id: String,
    val uri: String,
    val mediaType: MediaType,
)

/** 업로드 전, 선택한 방문 장소 */
data class PlaceDraft(
    val id: String,
    val place: PlaceSearchResult,
)

data class TripUploadUiState(
    val tripId: String? = null,
    val title: String = "",
    val country: CountryOption? = null,
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val photos: List<MediaDraft> = emptyList(),
    val places: List<PlaceDraft> = emptyList(),
    val isUploading: Boolean = false,
    val errorMessage: String? = null,
) {
    // 업로드 버튼 활성화 조건: 국가·시작일·종료일은 필수. 제목은 비어 있으면 날짜 + 국가로 채운다.
    val isUploadEnabled: Boolean
        get() = !isUploading && country != null && startDate != null && endDate != null
}
