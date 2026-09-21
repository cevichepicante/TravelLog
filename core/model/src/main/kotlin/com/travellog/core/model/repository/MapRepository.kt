package com.travellog.core.model.repository

import com.travellog.core.model.FriendMapPin
import com.travellog.core.model.MapPin
import com.travellog.core.model.VisitedCountry

interface MapRepository {
    suspend fun getMyPins(): List<MapPin>
    suspend fun getFriendPins(): List<FriendMapPin>
    suspend fun getVisitedCountries(): List<VisitedCountry>
}
