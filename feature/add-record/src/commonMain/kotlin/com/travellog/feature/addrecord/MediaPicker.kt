package com.travellog.feature.addrecord

import androidx.compose.runtime.Composable
import com.travellog.core.model.MediaType

/** 기기에서 고른 사진·영상. uri는 플랫폼 식별자 (Android content:// 등) */
data class PickedMedia(val uri: String, val mediaType: MediaType)

interface MediaPickerLauncher {
    fun pickFromGallery()
    /** 카메라 권한이 없으면 요청한 뒤 촬영한다. */
    fun capture(mediaType: MediaType)
}

/** 갤러리·카메라 실행기 (플랫폼별 구현). */
@Composable
expect fun rememberMediaPicker(onPicked: (List<PickedMedia>) -> Unit): MediaPickerLauncher
