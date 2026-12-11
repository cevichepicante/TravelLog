package com.travellog.feature.addrecord

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.travellog.core.model.MediaType

// TODO(iOS): PHPickerViewController(갤러리), UIImagePickerController(카메라)로 구현
@Composable
actual fun rememberMediaPicker(onPicked: (List<PickedMedia>) -> Unit): MediaPickerLauncher = remember {
    object : MediaPickerLauncher {
        override fun pickFromGallery() = println("MediaPicker: iOS 갤러리 미구현")
        override fun capture(mediaType: MediaType) = println("MediaPicker: iOS 카메라 미구현")
    }
}
