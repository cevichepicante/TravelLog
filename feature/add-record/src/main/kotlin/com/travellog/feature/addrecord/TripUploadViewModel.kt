package com.travellog.feature.addrecord

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.travellog.core.model.repository.TripRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TripUploadViewModel @Inject constructor(
    private val tripRepository: TripRepository,
) : ViewModel() {

    val uiState = MutableStateFlow(TripUploadUiState())

    // 여행 기록 서버 업로드. photos/places 개별 등록은 트립 생성 후 PhotoRepository/PlaceRepository로 별도 처리 필요.
    fun uploadTrip() {
        val state = uiState.value
        val startDate = requireNotNull(state.startDate) { "startDate is required" }
        val endDate = requireNotNull(state.endDate) { "endDate is required" }

        viewModelScope.launch {
            val trip = tripRepository.createTrip(state.title, startDate, endDate)
            uiState.value = state.copy(tripId = trip.id)
        }
    }
}
