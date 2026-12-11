package com.travellog.feature.map

import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.mapbox.bindgen.Value
import com.mapbox.geojson.FeatureCollection
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.CoordinateBounds
import com.mapbox.maps.EdgeInsets
import com.mapbox.maps.MapView
import com.mapbox.maps.extension.style.layers.generated.FillLayer
import com.mapbox.maps.extension.style.sources.generated.GeoJsonSource
import com.mapbox.maps.plugin.animation.MapAnimationOptions
import com.mapbox.maps.plugin.animation.camera
import com.mapbox.maps.plugin.compass.compass
import com.mapbox.maps.plugin.gestures.gestures
import kotlinx.coroutines.flow.Flow

private const val HIGHLIGHT_SOURCE_ID = "highlight-source"
private const val HIGHLIGHT_LAYER_ID = "highlight-layer"
private const val MAPBOX_STYLE = "mapbox://styles/kate558299/cmt2gswt6000401sx7j287ceg"

@Composable
actual fun GlobeMapView(
    highlightGeoJson: String?,
    cameraTarget: Flow<GeoBounds>,
    onClick: (lon: Double, lat: Double) -> Unit,
    onLongClick: (lon: Double, lat: Double, x: Dp, y: Dp) -> Unit,
    modifier: Modifier,
) {
    val mapViewRef = remember { mutableStateOf<MapView?>(null) }
    val highlightSourceRef = remember { mutableStateOf<GeoJsonSource?>(null) }
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)

    // 하이라이트 GeoJSON 변경 시 소스 업데이트 (스타일 로드가 늦게 끝나도 반영되도록 소스도 키로 둠)
    LaunchedEffect(highlightGeoJson, highlightSourceRef.value) {
        val source = highlightSourceRef.value ?: return@LaunchedEffect
        if (highlightGeoJson != null) source.data(highlightGeoJson)
        else source.featureCollection(FeatureCollection.fromFeatures(emptyList()))
    }

    // 나라 선택 시 카메라 이동 — bounds로 줌 자동 계산
    LaunchedEffect(cameraTarget) {
        cameraTarget.collect { target ->
            val mapView = mapViewRef.value ?: return@collect
            val bounds = CoordinateBounds(
                Point.fromLngLat(target.west, target.south),
                Point.fromLngLat(target.east, target.north),
                false,
            )
            @Suppress("DEPRECATION")
            val cameraOptions = mapView.mapboxMap.cameraForCoordinateBounds(bounds, EdgeInsets(80.0, 80.0, 80.0, 80.0))
            mapView.camera.flyTo(cameraOptions, MapAnimationOptions.Builder().duration(1500).build())
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            MapView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                mapViewRef.value = this

                mapboxMap.setCamera(CameraOptions.Builder().center(Point.fromLngLat(128.0, 35.9)).zoom(2.0).build())

                mapboxMap.loadStyle(MAPBOX_STYLE) { style ->
                    style.setStyleProjectionProperty("name", Value.valueOf("globe"))

                    val source = GeoJsonSource.Builder(HIGHLIGHT_SOURCE_ID)
                        .featureCollection(FeatureCollection.fromFeatures(emptyList()))
                        .build()
                    source.bindTo(style)
                    FillLayer(HIGHLIGHT_LAYER_ID, HIGHLIGHT_SOURCE_ID).apply {
                        fillColor("#FFFF00")
                        fillOpacity(0.35)
                        fillOutlineColor("#FFFF00")
                    }.bindTo(style)
                    highlightSourceRef.value = source
                }

                compass.updateSettings { enabled = false }

                gestures.addOnMapClickListener { point ->
                    currentOnClick(point.longitude(), point.latitude())
                    true
                }
                gestures.addOnMapLongClickListener { point ->
                    val screen = mapboxMap.pixelForCoordinate(point)
                    val density = ctx.resources.displayMetrics.density
                    currentOnLongClick(
                        point.longitude(),
                        point.latitude(),
                        (screen.x.toFloat() / density).dp,
                        (screen.y.toFloat() / density).dp,
                    )
                    true
                }
            }
        },
    )
}
