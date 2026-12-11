package com.travellog.feature.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.travellog.core.model.VisitedCountry
import com.travellog.core.model.repository.MapRepository
import com.travellog.feature.map.model.Country
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.hypot

/** 앱에 내장된 countries.geojson 원문을 읽는다. 구현은 플랫폼별. */
fun interface CountryGeoJsonLoader {
    suspend fun load(): String
}

/** 지도에서 이동할 영역 (남서·북동 경위도) */
data class GeoBounds(val west: Double, val south: Double, val east: Double, val north: Double)

/** 나라 하나의 판정용 형상. 바깥 고리만 [lon0, lat0, lon1, lat1, ...]로 보관한다. */
private class CountryShape(
    val country: Country,
    val rings: List<DoubleArray>,
    val bounds: GeoBounds,
    val centroidLon: Double,
    val centroidLat: Double,
    val featureJson: String,
)

class GlobeViewModel(
    private val geoJsonLoader: CountryGeoJsonLoader,
    private val mapRepository: MapRepository,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _countries = MutableStateFlow<List<Country>>(emptyList())
    private var shapes: List<CountryShape> = emptyList()
    private var shapesByCode: Map<String, CountryShape> = emptyMap()

    val searchResults: StateFlow<List<Country>> = combine(_searchQuery, _countries) { query, countries ->
        if (query.isBlank()) emptyList()
        else countries.filter { it.name.contains(query, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _highlightGeoJson = MutableStateFlow<String?>(null)
    val highlightGeoJson: StateFlow<String?> = _highlightGeoJson

    private val _nearbyCountries = MutableStateFlow<List<Country>>(emptyList())
    val nearbyCountries: StateFlow<List<Country>> = _nearbyCountries

    private val _visitedCountries = MutableStateFlow<List<VisitedCountry>>(emptyList())
    val visitedCountries: StateFlow<List<VisitedCountry>> = _visitedCountries

    private val _cameraTarget = MutableSharedFlow<GeoBounds>(extraBufferCapacity = 1)
    val cameraTarget: SharedFlow<GeoBounds> = _cameraTarget

    init {
        loadCountries()
        loadVisitedCountries()
    }

    private fun loadVisitedCountries() {
        viewModelScope.launch {
            // 서버 미구현·네트워크 오류여도 지구본은 계속 동작해야 한다
            try {
                _visitedCountries.value = mapRepository.getVisitedCountries()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                println("GlobeViewModel: 방문 국가 로드 실패 - ${e.message}")
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    // 지구본에서 국가 마크 클릭 시 호출 — 바텀시트 표시 및 기록 탭 필터 이동(countryCode)에 필요한 정보를 바로 반환
    fun onCountryPinClick(countryCode: String): VisitedCountry? =
        _visitedCountries.value.find { it.countryCode == countryCode }

    fun clearNearbyCountries() {
        _nearbyCountries.value = emptyList()
    }

    fun onMapLongClick(lon: Double, lat: Double) {
        viewModelScope.launch(Dispatchers.Default) {
            _nearbyCountries.value = shapes
                .map { it to hypot(lon - it.centroidLon, lat - it.centroidLat) }
                .filter { (_, dist) -> dist <= 1.0 }
                .sortedBy { (_, dist) -> dist }
                .take(3)
                .map { (shape, _) -> shape.country }
        }
    }

    fun onMapClick(lon: Double, lat: Double) {
        viewModelScope.launch(Dispatchers.Default) {
            val shape = shapes.firstOrNull { it.contains(lon, lat) }
            if (shape != null) select(shape) else _highlightGeoJson.value = null
        }
    }

    fun selectCountryByCode(code: String) {
        shapesByCode[code]?.let(::select)
    }

    private fun select(shape: CountryShape) {
        _highlightGeoJson.value = """{"type":"FeatureCollection","features":[${shape.featureJson}]}"""
        _cameraTarget.tryEmit(shape.bounds)
    }

    private fun loadCountries() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val root = Json.parseToJsonElement(geoJsonLoader.load()).jsonObject
                val parsed = root["features"]?.jsonArray.orEmpty().mapNotNull { parseShape(it.jsonObject) }
                shapes = parsed
                shapesByCode = parsed.associateBy { it.country.code }
                _countries.value = parsed.map { it.country }.sortedBy { it.name }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                println("GlobeViewModel: 나라 목록 로드 실패 - ${e.message}")
            }
        }
    }
}

private fun parseShape(feature: JsonObject): CountryShape? {
    val props = feature["properties"]?.jsonObject ?: return null
    val name = props["name"]?.jsonPrimitive?.content?.takeIf { it.isNotEmpty() } ?: return null
    val rawCode = props["ISO3166-1-Alpha-3"]?.jsonPrimitive?.content.orEmpty()
    val code = if (rawCode.isNotEmpty() && rawCode != "-99") rawCode else name

    val geometry = feature["geometry"]?.jsonObject ?: return null
    val coordinates = geometry["coordinates"]?.jsonArray ?: return null
    val outerRings: List<JsonArray> = when (geometry["type"]?.jsonPrimitive?.content) {
        "Polygon" -> listOf(coordinates[0].jsonArray)
        "MultiPolygon" -> coordinates.map { it.jsonArray[0].jsonArray }
        else -> return null
    }
    val rings = outerRings.map { ring ->
        DoubleArray(ring.size * 2).also { out ->
            ring.forEachIndexed { i, point ->
                val p = point.jsonArray
                out[i * 2] = p[0].jsonPrimitive.double
                out[i * 2 + 1] = p[1].jsonPrimitive.double
            }
        }
    }

    var west = Double.MAX_VALUE; var east = -Double.MAX_VALUE
    var south = Double.MAX_VALUE; var north = -Double.MAX_VALUE
    var sumLon = 0.0; var sumLat = 0.0; var count = 0
    for (ring in rings) {
        for (i in ring.indices step 2) {
            val lon = ring[i]; val lat = ring[i + 1]
            if (lon < west) west = lon; if (lon > east) east = lon
            if (lat < south) south = lat; if (lat > north) north = lat
            sumLon += lon; sumLat += lat; count++
        }
    }
    if (count == 0) return null
    return CountryShape(
        country = Country(name, code),
        rings = rings,
        bounds = GeoBounds(west, south, east, north),
        centroidLon = sumLon / count,
        centroidLat = sumLat / count,
        featureJson = feature.toString(),
    )
}

private fun CountryShape.contains(lon: Double, lat: Double): Boolean {
    if (lon < bounds.west || lon > bounds.east || lat < bounds.south || lat > bounds.north) return false
    return rings.any { pointInRing(lon, lat, it) }
}

private fun pointInRing(lon: Double, lat: Double, ring: DoubleArray): Boolean {
    var inside = false
    val n = ring.size / 2
    var j = n - 1
    for (i in 0 until n) {
        val xi = ring[i * 2]; val yi = ring[i * 2 + 1]
        val xj = ring[j * 2]; val yj = ring[j * 2 + 1]
        if ((yi > lat) != (yj > lat) && lon < (xj - xi) * (lat - yi) / (yj - yi) + xi) inside = !inside
        j = i
    }
    return inside
}
