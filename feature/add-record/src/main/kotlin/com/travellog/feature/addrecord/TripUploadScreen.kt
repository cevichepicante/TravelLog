package com.travellog.feature.addrecord

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import org.koin.androidx.compose.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.travellog.core.model.CountryOption
import com.travellog.core.model.MediaType
import com.travellog.core.model.PlaceSearchResult
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun TripUploadScreen(
    viewModel: TripUploadViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val countryQuery by viewModel.countryQuery.collectAsStateWithLifecycle()
    val countryResults by viewModel.countryResults.collectAsStateWithLifecycle()
    val placeQuery by viewModel.placeQuery.collectAsStateWithLifecycle()
    val placeResults by viewModel.placeResults.collectAsStateWithLifecycle()

    Box {
        Column {
            TripUploadTitleField(
                title = uiState.title,
                onTitleChange = viewModel::onTitleChange,
            )
            TripUploadCountrySelection(
                country = uiState.country?.name.orEmpty(),
                query = countryQuery,
                results = countryResults,
                onQueryChange = viewModel::onCountryQueryChange,
                onCountrySelected = viewModel::onCountrySelected,
            )
            TripUploadDatePicker(
                startDate = uiState.startDate,
                endDate = uiState.endDate,
                onDateSelected = viewModel::onDateSelected,
            )
            TripUploadMediaPicker(
                media = uiState.photos,
                onMediaPicked = viewModel::onMediaPicked,
                onMediaRemoved = viewModel::onMediaRemoved,
            )
            TripUploadPlaceSelection(
                places = uiState.places,
                query = placeQuery,
                results = placeResults,
                onQueryChange = viewModel::onPlaceQueryChange,
                onPlaceSelected = viewModel::onPlaceSelected,
                onPlaceRemoved = viewModel::onPlaceRemoved,
            )
            TripUploadSubmitButton(
                onClick = { viewModel.uploadTrip() },
                enabled = uiState.isUploadEnabled,
            )
            uiState.errorMessage?.let { message ->
                Text(text = message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun TripUploadTitleField(
    title: String,
    onTitleChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = title,
        onValueChange = onTitleChange,
        label = { Text("여행 제목") },
        singleLine = true,
        modifier = modifier,
    )
}

@Composable
fun TripUploadCountrySelection(
    country: String,
    query: String,
    results: List<CountryOption>,
    onQueryChange: (String) -> Unit,
    onCountrySelected: (CountryOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isEditing by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(isEditing) {
        if (isEditing) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    Column(modifier = modifier) {
        OutlinedTextField(
            value = if (isEditing) query else country,
            onValueChange = onQueryChange,
            enabled = isEditing,
            label = { Text("나라") },
            placeholder = { Text("여행한 나라를 검색하세요") },
            trailingIcon = {
                IconButton(onClick = {
                    if (!isEditing) {
                        if (country.isNotBlank()) {
                            onQueryChange(country)
                        }
                        isEditing = true
                    }
                }) {
                    Icon(Icons.Default.Search, contentDescription = "나라 검색")
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
        )
        if (isEditing && results.isNotEmpty()) {
            LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                items(results) { result ->
                    Text(
                        text = result.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onCountrySelected(result)
                                isEditing = false
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }
}

private val DatePickerDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd")
private val CalendarWeekdayLabels = listOf("일", "월", "화", "수", "목", "금", "토")

@Composable
fun TripUploadDatePicker(
    startDate: LocalDate?,
    endDate: LocalDate?,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isCalendarVisible by remember { mutableStateOf(false) }
    var visibleMonth by remember(startDate) {
        mutableStateOf(startDate?.let { YearMonth.from(it) } ?: YearMonth.now())
    }

    val dateRangeText = when {
        startDate != null && endDate != null ->
            "${startDate.format(DatePickerDateFormatter)} - ${endDate.format(DatePickerDateFormatter)}"
        startDate != null -> startDate.format(DatePickerDateFormatter)
        else -> ""
    }
    val fieldHeightPx = with(LocalDensity.current) { 56.dp.roundToPx() }

    Box(modifier = modifier) {
        Column {
            OutlinedTextField(
                value = dateRangeText,
                onValueChange = {},
                readOnly = true,
                label = { Text("여행 기간") },
                placeholder = { Text("여행 시작일과 종료일을 선택하세요") },
                trailingIcon = {
                    IconButton(onClick = { isCalendarVisible = !isCalendarVisible }) {
                        Icon(Icons.Default.DateRange, contentDescription = "달력 열기")
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (isCalendarVisible) {
                Popup(
                    alignment = Alignment.TopEnd,
                    offset = IntOffset(0, fieldHeightPx),
                    onDismissRequest = { isCalendarVisible = false },
                ) {
                    Surface(
                        shadowElevation = 4.dp,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.width(280.dp),
                    ) {
                        CompactCalendar(
                            visibleMonth = visibleMonth,
                            startDate = startDate,
                            endDate = endDate,
                            onPreviousMonth = { visibleMonth = visibleMonth.minusMonths(1) },
                            onNextMonth = { visibleMonth = visibleMonth.plusMonths(1) },
                            onDateClick = { date ->
                                onDateSelected(date)
                                if (startDate != null && endDate == null && !date.isBefore(startDate)) {
                                    isCalendarVisible = false
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactCalendar(
    visibleMonth: YearMonth,
    startDate: LocalDate?,
    endDate: LocalDate?,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDateClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onPreviousMonth) {
                Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "이전 달")
            }
            Text(
                text = "${visibleMonth.year}년 ${visibleMonth.monthValue}월",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
            IconButton(onClick = onNextMonth) {
                Icon(Icons.Default.KeyboardArrowRight, contentDescription = "다음 달")
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            CalendarWeekdayLabels.forEach { label ->
                Text(
                    text = label,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        val firstDayOfMonth = visibleMonth.atDay(1)
        val leadingBlankDays = firstDayOfMonth.dayOfWeek.value % 7
        val totalDays = visibleMonth.lengthOfMonth()
        val calendarCells: List<LocalDate?> = List(leadingBlankDays) { null } +
            (1..totalDays).map { day -> visibleMonth.atDay(day) }

        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.heightIn(max = 240.dp),
            contentPadding = PaddingValues(top = 4.dp),
        ) {
            items(calendarCells) { date ->
                CalendarDayCell(
                    date = date,
                    startDate = startDate,
                    endDate = endDate,
                    onClick = onDateClick,
                )
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate?,
    startDate: LocalDate?,
    endDate: LocalDate?,
    onClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (date == null) {
        Box(modifier = modifier.aspectRatio(1f))
        return
    }

    val isSelectedEdge = date == startDate || date == endDate
    val isInRange = startDate != null && endDate != null &&
        date.isAfter(startDate) && date.isBefore(endDate)
    val backgroundColor = when {
        isSelectedEdge -> MaterialTheme.colorScheme.primary
        isInRange -> MaterialTheme.colorScheme.primaryContainer
        else -> Color.Transparent
    }
    val contentColor = if (isSelectedEdge) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .background(color = backgroundColor, shape = CircleShape)
            .clickable { onClick(date) },
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            color = contentColor,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

private val MediaThumbnailSize = 88.dp

@Composable
fun TripUploadMediaPicker(
    media: List<MediaDraft>,
    onMediaPicked: (List<Pair<Uri, MediaType>>) -> Unit,
    onMediaRemoved: (MediaDraft) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var isSourceMenuVisible by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraMediaType by remember { mutableStateOf<MediaType?>(null) }
    var longPressedMediaId by remember { mutableStateOf<String?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            onMediaPicked(listOf(uri to MediaType.PHOTO))
        }
    }
    val captureVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo(),
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            onMediaPicked(listOf(uri to MediaType.VIDEO))
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            onMediaPicked(uris.map { uri -> uri to resolveMediaType(context, uri) })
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

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val mediaType = pendingCameraMediaType
        pendingCameraMediaType = null
        if (granted && mediaType != null) {
            startCameraCapture(mediaType)
        }
    }

    fun requestCameraCapture(mediaType: MediaType) {
        val hasPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            startCameraCapture(mediaType)
        } else {
            pendingCameraMediaType = mediaType
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        item {
            AddMediaTile(
                isMenuExpanded = isSourceMenuVisible,
                onToggleMenu = { isSourceMenuVisible = true },
                onDismissMenu = { isSourceMenuVisible = false },
                onCameraPhotoClick = {
                    isSourceMenuVisible = false
                    requestCameraCapture(MediaType.PHOTO)
                },
                onCameraVideoClick = {
                    isSourceMenuVisible = false
                    requestCameraCapture(MediaType.VIDEO)
                },
                onGalleryClick = {
                    isSourceMenuVisible = false
                    galleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                    )
                },
            )
        }
        items(media, key = { it.id }) { photo ->
            MediaThumbnailItem(
                photo = photo,
                isDeleteOverlayVisible = longPressedMediaId == photo.id,
                onLongPress = { longPressedMediaId = photo.id },
                onDismissOverlay = { longPressedMediaId = null },
                onDeleteClick = {
                    onMediaRemoved(photo)
                    longPressedMediaId = null
                },
            )
        }
    }
}

@Composable
private fun AddMediaTile(
    isMenuExpanded: Boolean,
    onToggleMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onCameraPhotoClick: () -> Unit,
    onCameraVideoClick: () -> Unit,
    onGalleryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(MediaThumbnailSize)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(onClick = onToggleMenu),
        ) {
            Icon(Icons.Default.Add, contentDescription = "사진/영상 추가")
        }
        DropdownMenu(expanded = isMenuExpanded, onDismissRequest = onDismissMenu) {
            DropdownMenuItem(
                text = { Text("카메라로 사진 촬영") },
                leadingIcon = { Icon(Icons.Default.PhotoCamera, contentDescription = null) },
                onClick = onCameraPhotoClick,
            )
            DropdownMenuItem(
                text = { Text("카메라로 동영상 촬영") },
                leadingIcon = { Icon(Icons.Default.Videocam, contentDescription = null) },
                onClick = onCameraVideoClick,
            )
            DropdownMenuItem(
                text = { Text("갤러리에서 가져오기") },
                leadingIcon = { Icon(Icons.Default.PhotoLibrary, contentDescription = null) },
                onClick = onGalleryClick,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaThumbnailItem(
    photo: MediaDraft,
    isDeleteOverlayVisible: Boolean,
    onLongPress: () -> Unit,
    onDismissOverlay: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(MediaThumbnailSize)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .combinedClickable(
                onClick = { if (isDeleteOverlayVisible) onDismissOverlay() },
                onLongClick = onLongPress,
            ),
    ) {
        if (photo.mediaType == MediaType.VIDEO) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF424242)),
            ) {
                Icon(
                    imageVector = Icons.Default.PlayCircleFilled,
                    contentDescription = "동영상",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp),
                )
            }
        } else {
            AsyncImage(
                model = photo.uri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (isDeleteOverlayVisible) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(onClick = onDeleteClick),
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "삭제",
                    tint = Color.White,
                )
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

@Composable
fun TripUploadPlaceSelection(
    places: List<PlaceDraft>,
    query: String,
    results: List<PlaceSearchResult>,
    onQueryChange: (String) -> Unit,
    onPlaceSelected: (PlaceSearchResult) -> Unit,
    onPlaceRemoved: (PlaceDraft) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = { Text("방문한 장소") },
            placeholder = { Text("장소명을 검색하세요") },
            trailingIcon = {
                Icon(Icons.Default.Search, contentDescription = "장소 검색")
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (query.isNotBlank() && results.isNotEmpty()) {
            LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                items(results) { result ->
                    PlaceSearchResultRow(
                        result = result,
                        onClick = { onPlaceSelected(result) },
                    )
                }
            }
        }
        if (places.isNotEmpty()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            ) {
                places.forEach { place ->
                    SelectedPlaceRow(
                        place = place,
                        onRemove = { onPlaceRemoved(place) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaceSearchResultRow(
    result: PlaceSearchResult,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val subtitle = listOfNotNull(result.category, result.address).joinToString(" · ")
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(text = result.name, style = MaterialTheme.typography.bodyMedium)
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SelectedPlaceRow(
    place: PlaceDraft,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Place,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp),
        ) {
            Text(text = place.place.name, style = MaterialTheme.typography.bodyMedium)
            place.place.address?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(onClick = onRemove) {
            Icon(Icons.Default.Close, contentDescription = "장소 삭제")
        }
    }
}

@Composable
fun TripUploadSubmitButton(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier) {
        Text("업로드")
    }
}
