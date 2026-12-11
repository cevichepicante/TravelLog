package com.travellog.feature.addrecord

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.travellog.core.model.CountryOption
import com.travellog.core.model.MediaType
import com.travellog.core.model.PlaceSearchResult
import com.travellog.core.model.TripInput
import com.travellog.core.model.repository.CountryRepository
import com.travellog.core.model.repository.PlaceRepository
import com.travellog.core.model.repository.TripRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import kotlinx.datetime.toKotlinLocalDate
import android.util.Log

class TripUploadViewModel(
    private val tripRepository: TripRepository,
    private val countryRepository: CountryRepository,
    private val placeRepository: PlaceRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TripUploadUiState())
    val uiState: StateFlow<TripUploadUiState> = _uiState.asStateFlow()

    private val _countryQuery = MutableStateFlow("")
    val countryQuery: StateFlow<String> = _countryQuery.asStateFlow()

    private val _countryResults = MutableStateFlow<List<CountryOption>>(emptyList())
    val countryResults: StateFlow<List<CountryOption>> = _countryResults.asStateFlow()

    private val _placeQuery = MutableStateFlow("")
    val placeQuery: StateFlow<String> = _placeQuery.asStateFlow()

    private val _placeResults = MutableStateFlow<List<PlaceSearchResult>>(emptyList())
    val placeResults: StateFlow<List<PlaceSearchResult>> = _placeResults.asStateFlow()

    fun onTitleChange(title: String) {
        _uiState.update { it.copy(title = title) }
    }

    fun onCountryQueryChange(query: String) {
        _countryQuery.value = query
        viewModelScope.launch {
            _countryResults.value = countryRepository.searchCountries(query)
        }
    }

    fun onCountrySelected(country: CountryOption) {
        _uiState.update { it.copy(country = country) }
        _countryQuery.value = ""
        _countryResults.value = emptyList()
    }

    fun onPlaceQueryChange(query: String) {
        _placeQuery.value = query
        viewModelScope.launch {
            _placeResults.value = try {
                placeRepository.searchPlaces(query)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                emptyList()
            }
        }
    }

    // 검색 결과를 선택하면 방문 장소 목록에 추가한다.
    fun onPlaceSelected(result: PlaceSearchResult) {
        _uiState.update { state ->
            state.copy(places = state.places + PlaceDraft(UUID.randomUUID().toString(), result))
        }
        _placeQuery.value = ""
        _placeResults.value = emptyList()
    }

    fun onPlaceRemoved(place: PlaceDraft) {
        _uiState.update { state ->
            state.copy(places = state.places.filterNot { it.id == place.id })
        }
    }

    // 첫 선택은 여행 시작일, 시작일 이후 날짜의 두 번째 선택은 종료일로 지정한다.
    // 시작일 이전 날짜를 선택하거나 두 날짜가 모두 정해진 상태에서 다시 선택하면 새로운 시작일로 초기화한다.
    fun onDateSelected(date: LocalDate) {
        _uiState.update { state ->
            val start = state.startDate
            when {
                start == null || state.endDate != null -> state.copy(startDate = date, endDate = null)
                date.isBefore(start) -> state.copy(startDate = date, endDate = null)
                else -> state.copy(endDate = date)
            }
        }
    }

    // 카메라 촬영 또는 갤러리에서 가져온 사진/영상을 목록 끝에 추가한다.
    fun onMediaPicked(items: List<Pair<Uri, MediaType>>) {
        _uiState.update { state ->
            val drafts = items.map { (uri, mediaType) -> MediaDraft(UUID.randomUUID().toString(), uri.toString(), mediaType) }
            state.copy(photos = state.photos + drafts)
        }
    }

    fun onMediaRemoved(photo: MediaDraft) {
        _uiState.update { state ->
            state.copy(photos = state.photos.filterNot { it.id == photo.id })
        }
    }

    // 여행 기록 서버 업로드.
    // TODO(2단계): 사진 업로드(presigned URL → R2 → addPhotos)와 장소 등록(addPlaces)을 이어서 처리
    fun uploadTrip() {
        val state = _uiState.value
        if (!state.isUploadEnabled) return
        val country = requireNotNull(state.country)
        val startDate = requireNotNull(state.startDate)
        val endDate = requireNotNull(state.endDate)
        val input = TripInput(
            title = state.title.ifBlank { defaultTitle(startDate, country.name) },
            countryCode = country.code,
            cities = emptyList(),
            startDate = startDate.toKotlinLocalDate(),
            endDate = endDate.toKotlinLocalDate(),
        )

        _uiState.update { it.copy(isUploading = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val trip = tripRepository.createTrip(input)
                _uiState.update { it.copy(tripId = trip.id, isUploading = false) }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w("TripUploadViewModel", "여행 업로드 실패", e)
                _uiState.update { it.copy(isUploading = false, errorMessage = e.message ?: "업로드에 실패했습니다.") }
            }
        }
    }

    // 사용자가 제목을 입력하지 않았을 때의 기본 제목. 형식은 추후 정의 (ROADMAP 0단계).
    private fun defaultTitle(startDate: LocalDate, countryName: String): String =
        "%d.%02d %s".format(startDate.year, startDate.monthValue, countryName)
}
