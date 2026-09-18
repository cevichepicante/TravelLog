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
)
