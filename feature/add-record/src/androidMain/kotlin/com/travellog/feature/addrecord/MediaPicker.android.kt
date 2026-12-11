package com.travellog.feature.addrecord

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.travellog.core.model.MediaType
import java.io.File

@Composable
actual fun rememberMediaPicker(onPicked: (List<PickedMedia>) -> Unit): MediaPickerLauncher {
    val context = LocalContext.current
    val currentOnPicked by rememberUpdatedState(onPicked)
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraMediaType by remember { mutableStateOf<MediaType?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) currentOnPicked(listOf(PickedMedia(uri.toString(), MediaType.PHOTO)))
    }
    val captureVideoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) currentOnPicked(listOf(PickedMedia(uri.toString(), MediaType.VIDEO)))
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        if (uris.isNotEmpty()) {
            currentOnPicked(uris.map { PickedMedia(it.toString(), resolveMediaType(context, it)) })
        }
    }

    fun startCameraCapture(mediaType: MediaType) {
        val uri = createCameraCaptureUri(context, mediaType)
        pendingCameraUri = uri
        when (mediaType) {
            MediaType.PHOTO -> takePictureLauncher.launch(uri)
            MediaType.VIDEO -> captureVideoLauncher.launch(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val mediaType = pendingCameraMediaType
        pendingCameraMediaType = null
        if (granted && mediaType != null) startCameraCapture(mediaType)
    }

    return object : MediaPickerLauncher {
        override fun pickFromGallery() {
            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
        }

        override fun capture(mediaType: MediaType) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
            if (granted) {
                startCameraCapture(mediaType)
            } else {
                pendingCameraMediaType = mediaType
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }
}

private fun resolveMediaType(context: Context, uri: Uri): MediaType {
    val mimeType = context.contentResolver.getType(uri).orEmpty()
    return if (mimeType.startsWith("video")) MediaType.VIDEO else MediaType.PHOTO
}

private fun createCameraCaptureUri(context: Context, mediaType: MediaType): Uri {
    val extension = if (mediaType == MediaType.VIDEO) "mp4" else "jpg"
    val capturesDir = File(context.cacheDir, "captures").apply { mkdirs() }
    val file = File(capturesDir, "capture_${System.currentTimeMillis()}.$extension")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
