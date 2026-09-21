package com.travellog.core.model.repository

import com.travellog.core.model.CountryOption

interface CountryRepository {
    suspend fun searchCountries(query: String): List<CountryOption>
}
