package com.travellog.core.model

data class VisitedCountry(
    val countryCode: String,
    val country: String,
    val flag: String,
    val tripCount: Int,
)