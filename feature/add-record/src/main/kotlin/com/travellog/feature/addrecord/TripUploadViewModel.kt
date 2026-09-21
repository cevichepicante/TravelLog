package com.travellog.feature.addrecord

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.travellog.core.model.CountryOption
import com.travellog.core.model.MediaType
import com.travellog.core.model.Photo
import com.travellog.core.model.Place
import com.travellog.core.model.PlaceSearchResult
import com.travellog.core.model.repository.CountryRepository
import com.travellog.core.model.repository.PlaceRepository
import com.travellog.core.model.repository.TripRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class TripUploadViewModel @Inject constructor(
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
        _uiState.update { it.copy(country = country.name) }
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
    // tripId는 아직 생성되지 않았으므로 비워두고, 업로드 이후 PlaceRepository 등록 단계에서 채워진다.
    fun onPlaceSelected(result: PlaceSearchResult) {
        _uiState.update { state ->
            val newPlace = Place(
                id = UUID.randomUUID().toString(),
                tripId = state.tripId.orEmpty(),
                order = state.places.size,
                name = result.name,
                latitude = result.latitude,
                longitude = result.longitude,
                category = result.category,
                address = result.address,
            )
            state.copy(places = state.places + newPlace)
        }
        _placeQuery.value = ""
        _placeResults.value = emptyList()
    }

    fun onPlaceRemoved(place: Place) {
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
    // tripId는 아직 생성되지 않았으므로 비워두고, 업로드 이후 PhotoRepository 등록 단계에서 채워진다.
    fun onMediaPicked(items: List<Pair<Uri, MediaType>>) {
        _uiState.update { state ->
            val nextOrder = state.photos.size
            val newPhotos = items.mapIndexed { index, (uri, mediaType) ->
                Photo(
                    id = UUID.randomUUID().toString(),
                    tripId = state.tripId.orEmpty(),
                    order = nextOrder + index,
                    mediaType = mediaType,
                    uri = uri.toString(),
                )
            }
            state.copy(photos = state.photos + newPhotos)
        }
    }

    fun onMediaRemoved(photo: Photo) {
        _uiState.update { state ->
            state.copy(photos = state.photos.filterNot { it.id == photo.id })
        }
    }

    // 여행 기록 서버 업로드. photos/places 개별 등록은 트립 생성 후 PhotoRepository/PlaceRepository로 별도 처리 필요.
    fun uploadTrip() {
        val state = _uiState.value
        val startDate = requireNotNull(state.startDate) { "startDate is required" }
        val endDate = requireNotNull(state.endDate) { "endDate is required" }

        viewModelScope.launch {
            val trip = tripRepository.createTrip(state.title, startDate, endDate)
            _uiState.update { it.copy(tripId = trip.id) }
        }
    }
}
