package com.travellog.feature.map

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.flow.Flow

/**
 * 지구본 그리기 (플랫폼별 구현).
 * 공통 화면은 하이라이트할 나라, 카메라 이동, 탭 이벤트만 주고받는다.
 * - Android: Mapbox Maps SDK
 * - iOS: Mapbox iOS SDK를 SwiftUI로 구현해 삽입 예정
 *
 * @param highlightGeoJson 선택한 나라의 FeatureCollection. null이면 하이라이트 없음
 * @param cameraTarget 이 영역이 화면에 꽉 차도록 카메라를 이동
 * @param onLongClick 경위도와 화면 좌표(dp)
 */
@Composable
expect fun GlobeMapView(
    highlightGeoJson: String?,
    cameraTarget: Flow<GeoBounds>,
    onClick: (lon: Double, lat: Double) -> Unit,
    onLongClick: (lon: Double, lat: Double, x: Dp, y: Dp) -> Unit,
    modifier: Modifier = Modifier,
)
