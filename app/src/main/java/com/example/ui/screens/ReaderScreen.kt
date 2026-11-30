package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ReaderMode
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorRetryView
import com.example.ui.components.MangaReaderComponent
import com.example.ui.viewmodel.ReaderBackdrop
import com.example.ui.viewmodel.ReaderUiState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReaderScreen(
    uiState: ReaderUiState,
    onBack: () -> Unit,
    onPageChanged: (Int) -> Unit,
    onSelectReaderMode: (ReaderMode) -> Unit,
    onToggleQuickMode: () -> Unit,
    onSelectBackdrop: (ReaderBackdrop) -> Unit,
    onZoomScaleChanged: (Float) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onResetZoom: () -> Unit,
    onToggleDataSaver: (Boolean) -> Unit,
    onOpenChapterByIndex: (Int) -> Unit,
    onRetry: () -> Unit
) {
    var showHud by remember { mutableStateOf(true) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    val pageUrls = uiState.activePageUrls
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val backdropColor = Color(uiState.backdrop.colorHex)
    val zoomPercent = (uiState.zoomScale * 100f).roundToInt()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backdropColor)
            .testTag("reader_root")
    ) {
        when {
            uiState.isLoading -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = stringResource(R.string.reader_loading_pages),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (uiState.backdrop == ReaderBackdrop.WARM_SEPIA) {
                            Color(0xFF2B241B)
                        } else {
                            Color.White.copy(alpha = 0.85f)
                        }
                    )
                }
            }

            uiState.errorMessage != null -> {
                ErrorRetryView(
                    message = uiState.errorMessage,
                    onRetry = onRetry,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            pageUrls.isEmpty() -> {
                EmptyStateView(
                    icon = Icons.Rounded.AutoStories,
                    title = "Halaman Kosong",
                    subtitle = stringResource(R.string.reader_empty_pages),
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            else -> {
                MangaReaderComponent(
                    pageUrls = pageUrls,
                    currentPageIndex = uiState.currentPageIndex,
                    readerMode = uiState.readerMode,
                    zoomScale = uiState.zoomScale,
                    listState = listState,
                    backdropColor = backdropColor,
                    hasPreviousChapter = uiState.hasPreviousChapter,
                    hasNextChapter = uiState.hasNextChapter,
                    onPageChanged = onPageChanged,
                    onZoomScaleChanged = onZoomScaleChanged,
                    onToggleHud = { showHud = !showHud },
                    onPreviousChapter = { onOpenChapterByIndex(uiState.currentChapterIndex - 1) },
                    onNextChapter = { onOpenChapterByIndex(uiState.currentChapterIndex + 1) }
                )
            }
        }

        // Subtle floating zoom badge when zoomed in while HUD is hidden
        AnimatedVisibility(
            visible = !showHud && uiState.zoomScale > 1.02f,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            Surface(
                onClick = onResetZoom,
                shape = RoundedCornerShape(20.dp),
                color = Color(0xCC0B0C10),
                modifier = Modifier.testTag("reader_floating_zoom_reset")
            ) {
                Text(
                    text = "$zoomPercent% • Reset",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // Top HUD Overlay with Quick Vertical/Horizontal Mode Toggle
        AnimatedVisibility(
            visible = showHud,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = Color(0xE60B0C10),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("reader_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.detail_back),
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.mangaTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val chapterSubtitle = uiState.currentChapter?.displayLabel ?: "Memuat..."
                        Text(
                            text = chapterSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Quick 1-Tap Mode Switcher (Vertical Scroll <-> Horizontal Page-Turn)
                    Surface(
                        onClick = onToggleQuickMode,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        modifier = Modifier.testTag("reader_quick_mode_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            val isVertical = uiState.readerMode == ReaderMode.VERTICAL_WEBTOON
                            Icon(
                                imageVector = if (isVertical) {
                                    Icons.Rounded.SwapVert
                                } else {
                                    Icons.AutoMirrored.Rounded.MenuBook
                                },
                                contentDescription = stringResource(R.string.reader_mode_label),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isVertical) {
                                    stringResource(R.string.reader_quick_vertical)
                                } else {
                                    stringResource(R.string.reader_quick_paged)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(Modifier.width(2.dp))

                    IconButton(
                        onClick = { showSettingsSheet = true },
                        modifier = Modifier.testTag("reader_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.reader_settings),
                            tint = Color.White
                        )
                    }
                }
            }
        }

        // Bottom HUD Overlay with Zoom Controls, Scrubber & Chapter Navigation
        AnimatedVisibility(
            visible = showHud && pageUrls.isNotEmpty(),
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                color = Color(0xE60B0C10),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Accessible Zoom In / Zoom Out / Reset Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                R.string.reader_page_indicator,
                                uiState.currentPageIndex + 1,
                                pageUrls.size
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.08f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                IconButton(
                                    onClick = onZoomOut,
                                    enabled = uiState.zoomScale > 1.01f,
                                    modifier = Modifier.testTag("reader_zoom_out_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ZoomOut,
                                        contentDescription = stringResource(R.string.reader_zoom_out),
                                        tint = if (uiState.zoomScale > 1.01f) Color.White else Color.White.copy(alpha = 0.35f)
                                    )
                                }
                                TextButton(
                                    onClick = onResetZoom,
                                    modifier = Modifier.testTag("reader_zoom_reset_button")
                                ) {
                                    Text(
                                        text = "$zoomPercent%",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (uiState.zoomScale > 1.01f) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            Color.White
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                IconButton(
                                    onClick = onZoomIn,
                                    enabled = uiState.zoomScale < 3.99f,
                                    modifier = Modifier.testTag("reader_zoom_in_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ZoomIn,
                                        contentDescription = stringResource(R.string.reader_zoom_in),
                                        tint = if (uiState.zoomScale < 3.99f) Color.White else Color.White.copy(alpha = 0.35f)
                                    )
                                }
                            }
                        }
                    }

                    if (pageUrls.size > 1) {
                        Slider(
                            value = uiState.currentPageIndex.toFloat(),
                            onValueChange = { value ->
                                val idx = value.toInt().coerceIn(0, pageUrls.lastIndex)
                                onPageChanged(idx)
                                if (uiState.readerMode == ReaderMode.VERTICAL_WEBTOON) {
                                    coroutineScope.launch { listState.scrollToItem(idx) }
                                }
                            },
                            valueRange = 0f..(pageUrls.lastIndex.toFloat()),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("reader_page_slider")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                onResetZoom()
                                onOpenChapterByIndex(uiState.currentChapterIndex - 1)
                            },
                            enabled = uiState.hasPreviousChapter,
                            modifier = Modifier.testTag("reader_prev_chapter_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = null)
                            Text(stringResource(R.string.reader_prev_chapter), maxLines = 1)
                        }

                        TextButton(
                            onClick = {
                                onResetZoom()
                                onOpenChapterByIndex(uiState.currentChapterIndex + 1)
                            },
                            enabled = uiState.hasNextChapter,
                            modifier = Modifier.testTag("reader_next_chapter_button")
                        ) {
                            Text(stringResource(R.string.reader_next_chapter), maxLines = 1)
                            Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = null)
                        }
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.reader_settings),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.reader_mode_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    ReaderMode.entries.forEach { mode ->
                        val selected = uiState.readerMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectReaderMode(mode) },
                            label = { Text(mode.labelId) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reader_mode_${mode.name.lowercase()}")
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.reader_backdrop_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReaderBackdrop.entries.forEach { backdrop ->
                            val selected = uiState.backdrop == backdrop
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectBackdrop(backdrop) },
                                label = { Text(backdrop.labelId) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.reader_quality_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (uiState.dataSaverEnabled) {
                                stringResource(R.string.reader_quality_saver)
                            } else {
                                stringResource(R.string.reader_quality_hd)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.dataSaverEnabled,
                        onCheckedChange = onToggleDataSaver
                    )
                }
            }
        }
    }
}
