package com.travellog.feature.map

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.travellog.feature.map.model.Country

@Composable
fun GlobeMapScreen(
    modifier: Modifier = Modifier,
    viewModel: GlobeViewModel = koinViewModel(),
) {
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val highlightGeoJson by viewModel.highlightGeoJson.collectAsStateWithLifecycle()
    val nearbyCountries by viewModel.nearbyCountries.collectAsStateWithLifecycle()

    var isSearchVisible by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val longClickPosState = remember { mutableStateOf<Pair<Dp, Dp>?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        GlobeMapView(
            highlightGeoJson = highlightGeoJson,
            cameraTarget = viewModel.cameraTarget,
            onClick = { lon, lat ->
                viewModel.clearNearbyCountries()
                viewModel.onMapClick(lon, lat)
            },
            onLongClick = { lon, lat, x, y ->
                longClickPosState.value = x to y
                viewModel.onMapLongClick(lon, lat)
            },
            modifier = Modifier.fillMaxSize(),
        )

        // 롱클릭 근방 나라 팝업
        val nearbyPos = longClickPosState.value
        if (nearbyCountries.isNotEmpty() && nearbyPos != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { viewModel.clearNearbyCountries() },
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .offset(nearbyPos.first, nearbyPos.second)
                        .widthIn(min = 160.dp, max = 220.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { },
                ) {
                    Column {
                        nearbyCountries.forEachIndexed { idx, country ->
                            Text(
                                text = country.name,
                                fontSize = 14.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.selectCountryByCode(country.code)
                                        viewModel.clearNearbyCountries()
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                            )
                            if (idx < nearbyCountries.lastIndex) {
                                HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(12.dp)
                .widthIn(max = 320.dp),
        ) {
            AnimatedVisibility(
                visible = isSearchVisible,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    shadowElevation = 6.dp,
                ) {
                    Column {
                        TextField(
                            value = searchQuery,
                            onValueChange = { viewModel.onSearchQueryChange(it) },
                            placeholder = { Text("나라 검색", fontSize = 14.sp) },
                            singleLine = true,
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                        Icon(Icons.Default.Close, contentDescription = null)
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                        )

                        if (searchResults.isNotEmpty()) {
                            HorizontalDivider(color = Color.LightGray)
                            LazyColumn {
                                items(searchResults) { country ->
                                    CountryResultItem(
                                        country = country,
                                        onClick = {
                                            viewModel.selectCountryByCode(country.code)
                                            isSearchVisible = false
                                            viewModel.onSearchQueryChange("")
                                            keyboardController?.hide()
                                        },
                                    )
                                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }
            }

            IconButton(
                onClick = {
                    if (isSearchVisible) {
                        isSearchVisible = false
                        viewModel.onSearchQueryChange("")
                        keyboardController?.hide()
                    } else {
                        isSearchVisible = true
                    }
                },
                modifier = Modifier
                    .align(Alignment.End)
                    .background(Color.White.copy(alpha = 0.9f), RoundedCornerShape(50)),
            ) {
                Icon(
                    imageVector = if (isSearchVisible) Icons.Default.Close else Icons.Default.Search,
                    contentDescription = if (isSearchVisible) "닫기" else "검색",
                )
            }
        }
    }
}

@Composable
private fun CountryResultItem(
    country: Country,
    onClick: () -> Unit,
) {
    Text(
        text = country.name,
        fontSize = 14.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    )
}
