package com.travellog.feature.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.flow.Flow
import org.koin.core.module.Module
import org.koin.dsl.module

// TODO(iOS 지구본 시험 구현): SwiftUI Mapbox 지구본을 UIKitViewController로 삽입
@Composable
actual fun GlobeMapView(
    highlightGeoJson: String?,
    cameraTarget: Flow<GeoBounds>,
    onClick: (lon: Double, lat: Double) -> Unit,
    onLongClick: (lon: Double, lat: Double, x: Dp, y: Dp) -> Unit,
    modifier: Modifier,
) {
    Box(modifier = modifier.background(Color(0xFF1B2A41)), contentAlignment = Alignment.Center) {
        Text("iOS 지구본 준비 중", color = Color.White)
    }
}

// TODO(iOS): 앱 번들의 countries.geojson 읽기
internal actual val mapPlatformModule: Module = module {
    single<CountryGeoJsonLoader> { CountryGeoJsonLoader { """{"type":"FeatureCollection","features":[]}""" } }
}
