package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.ReaderMode
import com.example.data.remote.MangaDexNetwork
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private const val MIN_READER_ZOOM = 1f
private const val MAX_READER_ZOOM = 4f
private const val DOUBLE_TAP_ZOOM = 2.3f

/**
 * Reusable manga reader surface supporting:
 * - Vertical continuous scrolling (Webtoon / Long-Strip mode) via LazyColumn with pinch-to-zoom, double-tap zoom, and zoomed pan
 * - Horizontal page-turn mode (RTL Japanese manga & LTR) via HorizontalPager with pinch-to-zoom, double-tap zoom, zoomed pan, and 3-zone tap navigation
 * - Coil lazy image loading with memory/disk caching, automatic lookahead prefetching, and per-page retry
 */
@Composable
fun MangaReaderComponent(
    pageUrls: List<String>,
    currentPageIndex: Int,
    readerMode: ReaderMode,
    zoomScale: Float,
    listState: LazyListState,
    backdropColor: Color,
    hasPreviousChapter: Boolean,
    hasNextChapter: Boolean,
    onPageChanged: (Int) -> Unit,
    onZoomScaleChanged: (Float) -> Unit,
    onToggleHud: () -> Unit,
    onPreviousChapter: () -> Unit,
    onNextChapter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val readerImageLoader = remember(context) {
        ImageLoader.Builder(context)
            .okHttpClient(MangaDexNetwork.okHttpClient)
            .crossfade(200)
            .respectCacheHeaders(false)
            .build()
    }

    // Proactively prefetch upcoming pages (i+1..i+3) and previous page (i-1) into Coil cache
    LaunchedEffect(currentPageIndex, pageUrls) {
        if (pageUrls.isEmpty()) return@LaunchedEffect
        val prefetchIndices = buildList {
            for (delta in 1..3) add(currentPageIndex + delta)
            add(currentPageIndex - 1)
        }.filter { it in pageUrls.indices }

        prefetchIndices.forEach { idx ->
            val request = ImageRequest.Builder(context)
                .data(pageUrls[idx])
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .build()
            readerImageLoader.enqueue(request)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backdropColor)
            .testTag("manga_reader_component")
    ) {
        if (readerMode == ReaderMode.VERTICAL_WEBTOON) {
            VerticalScrollReader(
                pageUrls = pageUrls,
                initialPageIndex = currentPageIndex,
                zoomScale = zoomScale,
                listState = listState,
                imageLoader = readerImageLoader,
                backdropColor = backdropColor,
                hasPreviousChapter = hasPreviousChapter,
                hasNextChapter = hasNextChapter,
                onPageChanged = onPageChanged,
                onZoomScaleChanged = onZoomScaleChanged,
                onToggleHud = onToggleHud,
                onPreviousChapter = onPreviousChapter,
                onNextChapter = onNextChapter
            )
        } else {
            HorizontalPageTurnReader(
                pageUrls = pageUrls,
                currentPageIndex = currentPageIndex,
                reverseLayout = readerMode == ReaderMode.PAGED_RTL,
                zoomScale = zoomScale,
                imageLoader = readerImageLoader,
                backdropColor = backdropColor,
                onPageChanged = onPageChanged,
                onZoomScaleChanged = onZoomScaleChanged,
                onToggleHud = onToggleHud
            )
        }
    }
}

private fun clampOffset(offset: Offset, scale: Float, size: IntSize): Offset {
    if (scale <= 1.01f || size.width <= 0 || size.height <= 0) return Offset.Zero
    val maxX = (size.width * (scale - 1f)) / 2f
    val maxY = (size.height * (scale - 1f)) / 2f
    return Offset(
        x = offset.x.coerceIn(-maxX, maxX),
        y = offset.y.coerceIn(-maxY, maxY)
    )
}

@Composable
private fun VerticalScrollReader(
    pageUrls: List<String>,
    initialPageIndex: Int,
    zoomScale: Float,
    listState: LazyListState,
    imageLoader: ImageLoader,
    backdropColor: Color,
    hasPreviousChapter: Boolean,
    hasNextChapter: Boolean,
    onPageChanged: (Int) -> Unit,
    onZoomScaleChanged: (Float) -> Unit,
    onToggleHud: () -> Unit,
    onPreviousChapter: () -> Unit,
    onNextChapter: () -> Unit
) {
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val latestZoom by rememberUpdatedState(zoomScale)
    val latestOnZoomChanged by rememberUpdatedState(onZoomScaleChanged)

    // Keep panOffset clamped whenever zoom changes (e.g., via +/- HUD buttons or reset)
    LaunchedEffect(zoomScale, containerSize) {
        panOffset = clampOffset(panOffset, zoomScale, containerSize)
    }

    // Preserve reading position when switching into Vertical Scroll mode
    LaunchedEffect(pageUrls) {
        val target = initialPageIndex.coerceIn(0, (pageUrls.size - 1).coerceAtLeast(0))
        if (listState.firstVisibleItemIndex != target) {
            listState.scrollToItem(target)
        }
    }

    val visiblePage by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex.coerceIn(0, (pageUrls.size - 1).coerceAtLeast(0))
        }
    }
    LaunchedEffect(visiblePage) {
        onPageChanged(visiblePage)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { containerSize = it }
            // Two-finger pinch-to-zoom + zoomed pan (1-finger at 1x passes straight to LazyColumn!)
            .pointerInput(listState) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val centroid = event.calculateCentroid(useCurrent = false)
                            if (zoomChange != 1f || panChange != Offset.Zero) {
                                val oldScale = latestZoom
                                val newScale = (oldScale * zoomChange).coerceIn(MIN_READER_ZOOM, MAX_READER_ZOOM)
                                val scaleRatio = newScale / oldScale
                                val center = Offset(containerSize.width / 2f, containerSize.height / 2f)
                                val focusShift = if (centroid != Offset.Unspecified) {
                                    (centroid - center) * (1f - scaleRatio)
                                } else Offset.Zero
                                val updatedOffset = (panOffset * scaleRatio) + panChange + focusShift
                                panOffset = clampOffset(updatedOffset, newScale, containerSize)
                                latestOnZoomChanged(newScale)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        } else if (pressedCount == 1 && latestZoom > 1.02f) {
                            val panChange = event.calculatePan()
                            if (panChange != Offset.Zero) {
                                val maxX = (containerSize.width * (latestZoom - 1f)) / 2f
                                val newX = (panOffset.x + panChange.x).coerceIn(-maxX, maxX)
                                // Pan horizontally while zoomed, and scroll LazyColumn smoothly vertically
                                panOffset = panOffset.copy(x = newX)
                                if (panChange.y != 0f) {
                                    listState.dispatchRawDelta(-panChange.y / latestZoom)
                                }
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onToggleHud() },
                    onDoubleTap = { tapOffset ->
                        if (latestZoom > 1.15f) {
                            panOffset = Offset.Zero
                            latestOnZoomChanged(MIN_READER_ZOOM)
                        } else {
                            val targetScale = DOUBLE_TAP_ZOOM
                            val center = Offset(containerSize.width / 2f, containerSize.height / 2f)
                            val focalOffset = (center - tapOffset) * (targetScale - 1f)
                            panOffset = clampOffset(focalOffset, targetScale, containerSize)
                            latestOnZoomChanged(targetScale)
                        }
                    }
                )
            }
    ) {
        LazyColumn(
            state = listState,
            userScrollEnabled = zoomScale <= 1.02f,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    translationX = panOffset.x
                    translationY = panOffset.y
                }
                .testTag("reader_vertical_list")
        ) {
            itemsIndexed(
                items = pageUrls,
                key = { index, url -> "v_${index}_$url" }
            ) { index, url ->
                LazyCoilMangaPage(
                    url = url,
                    pageNumber = index + 1,
                    imageLoader = imageLoader,
                    fillViewport = false,
                    backdropColor = backdropColor
                )
            }
            item(key = "chapter_end_footer") {
                ChapterEndNavigationBar(
                    hasPreviousChapter = hasPreviousChapter,
                    hasNextChapter = hasNextChapter,
                    onPreviousChapter = onPreviousChapter,
                    onNextChapter = onNextChapter
                )
            }
        }
    }
}

@Composable
private fun HorizontalPageTurnReader(
    pageUrls: List<String>,
    currentPageIndex: Int,
    reverseLayout: Boolean,
    zoomScale: Float,
    imageLoader: ImageLoader,
    backdropColor: Color,
    onPageChanged: (Int) -> Unit,
    onZoomScaleChanged: (Float) -> Unit,
    onToggleHud: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val safeInitial = currentPageIndex.coerceIn(0, (pageUrls.size - 1).coerceAtLeast(0))
    val pagerState: PagerState = rememberPagerState(
        initialPage = safeInitial,
        pageCount = { pageUrls.size }
    )

    LaunchedEffect(pagerState.currentPage) {
        onPageChanged(pagerState.currentPage)
        // Reset zoom cleanly when turning to a different page
        if (zoomScale > 1.01f) {
            onZoomScaleChanged(MIN_READER_ZOOM)
        }
    }

    LaunchedEffect(currentPageIndex) {
        val target = currentPageIndex.coerceIn(0, (pageUrls.size - 1).coerceAtLeast(0))
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }

    fun stepPage(delta: Int) {
        val target = (pagerState.currentPage + delta).coerceIn(0, pageUrls.lastIndex)
        if (target != pagerState.currentPage) {
            scope.launch { pagerState.animateScrollToPage(target) }
        }
    }

    HorizontalPager(
        state = pagerState,
        reverseLayout = reverseLayout,
        userScrollEnabled = zoomScale <= 1.02f,
        beyondViewportPageCount = 1,
        key = { index -> "h_${index}_${pageUrls[index]}" },
        modifier = Modifier
            .fillMaxSize()
            .testTag("reader_horizontal_pager")
    ) { page ->
        val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
            .absoluteValue
            .coerceIn(0f, 1f)

        val isCurrentPage = page == pagerState.currentPage
        ZoomableHorizontalPage(
            url = pageUrls[page],
            pageNumber = page + 1,
            zoomScale = if (isCurrentPage) zoomScale else MIN_READER_ZOOM,
            onZoomScaleChanged = onZoomScaleChanged,
            imageLoader = imageLoader,
            backdropColor = backdropColor,
            pageTransitionFraction = pageOffset,
            onTapLeftZone = { stepPage(if (reverseLayout) +1 else -1) },
            onTapCenterZone = onToggleHud,
            onTapRightZone = { stepPage(if (reverseLayout) -1 else +1) }
        )
    }
}

@Composable
private fun ZoomableHorizontalPage(
    url: String,
    pageNumber: Int,
    zoomScale: Float,
    onZoomScaleChanged: (Float) -> Unit,
    imageLoader: ImageLoader,
    backdropColor: Color,
    pageTransitionFraction: Float,
    onTapLeftZone: () -> Unit,
    onTapCenterZone: () -> Unit,
    onTapRightZone: () -> Unit
) {
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var panOffset by remember(url) { mutableStateOf(Offset.Zero) }

    val latestZoom by rememberUpdatedState(zoomScale)
    val latestOnZoomChanged by rememberUpdatedState(onZoomScaleChanged)

    LaunchedEffect(zoomScale, containerSize) {
        panOffset = clampOffset(panOffset, zoomScale, containerSize)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { containerSize = it }
            .graphicsLayer {
                val pageScale = 1f - (pageTransitionFraction * 0.04f)
                scaleX = pageScale
                scaleY = pageScale
                alpha = 1f - (pageTransitionFraction * 0.25f)
            }
            // Pinch-to-zoom from 1x..4x + 1-finger pan when zoomed (leaves 1x swipes untouched for HorizontalPager)
            .pointerInput(url) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val centroid = event.calculateCentroid(useCurrent = false)
                            if (zoomChange != 1f || panChange != Offset.Zero) {
                                val oldScale = latestZoom
                                val newScale = (oldScale * zoomChange).coerceIn(MIN_READER_ZOOM, MAX_READER_ZOOM)
                                val scaleRatio = newScale / oldScale
                                val center = Offset(containerSize.width / 2f, containerSize.height / 2f)
                                val focusShift = if (centroid != Offset.Unspecified) {
                                    (centroid - center) * (1f - scaleRatio)
                                } else Offset.Zero
                                val updatedOffset = (panOffset * scaleRatio) + panChange + focusShift
                                panOffset = clampOffset(updatedOffset, newScale, containerSize)
                                latestOnZoomChanged(newScale)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        } else if (pressedCount == 1 && latestZoom > 1.02f) {
                            val panChange = event.calculatePan()
                            if (panChange != Offset.Zero) {
                                panOffset = clampOffset(panOffset + panChange, latestZoom, containerSize)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .pointerInput(url) {
                detectTapGestures(
                    onTap = { tapOffset ->
                        if (latestZoom > 1.05f) {
                            onTapCenterZone()
                        } else {
                            val width = size.width.toFloat().coerceAtLeast(1f)
                            val ratio = tapOffset.x / width
                            when {
                                ratio < 0.25f -> onTapLeftZone()
                                ratio > 0.75f -> onTapRightZone()
                                else -> onTapCenterZone()
                            }
                        }
                    },
                    onDoubleTap = { tapOffset ->
                        if (latestZoom > 1.15f) {
                            panOffset = Offset.Zero
                            latestOnZoomChanged(MIN_READER_ZOOM)
                        } else {
                            val targetScale = DOUBLE_TAP_ZOOM
                            val center = Offset(containerSize.width / 2f, containerSize.height / 2f)
                            val focalOffset = (center - tapOffset) * (targetScale - 1f)
                            panOffset = clampOffset(focalOffset, targetScale, containerSize)
                            latestOnZoomChanged(targetScale)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        LazyCoilMangaPage(
            url = url,
            pageNumber = pageNumber,
            imageLoader = imageLoader,
            fillViewport = true,
            backdropColor = backdropColor,
            modifier = Modifier.graphicsLayer {
                scaleX = zoomScale
                scaleY = zoomScale
                translationX = panOffset.x
                translationY = panOffset.y
            }
        )
    }
}

@Composable
private fun LazyCoilMangaPage(
    url: String,
    pageNumber: Int,
    imageLoader: ImageLoader,
    fillViewport: Boolean,
    backdropColor: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var retryNonce by remember(url) { mutableIntStateOf(0) }
    val onBackdropColor = if (backdropColor == Color(0xFFF3EBDD)) {
        Color(0xFF2B241B)
    } else {
        Color.White
    }

    val imageRequest = remember(url, retryNonce) {
        ImageRequest.Builder(context)
            .data(url)
            .setParameter("retry_nonce", retryNonce, memoryCacheKey = null)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(true)
            .build()
    }

    SubcomposeAsyncImage(
        model = imageRequest,
        imageLoader = imageLoader,
        contentDescription = stringResource(R.string.content_desc_reader_page, pageNumber),
        contentScale = if (fillViewport) ContentScale.Fit else ContentScale.FillWidth,
        loading = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (fillViewport) 480.dp else 440.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(30.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.5.dp
                    )
                    Text(
                        text = "Halaman $pageNumber",
                        style = MaterialTheme.typography.labelMedium,
                        color = onBackdropColor.copy(alpha = 0.7f)
                    )
                }
            }
        },
        error = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (fillViewport) 480.dp else 360.dp)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BrokenImage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = stringResource(R.string.reader_page_failed, pageNumber),
                        style = MaterialTheme.typography.bodyMedium,
                        color = onBackdropColor.copy(alpha = 0.85f)
                    )
                    OutlinedButton(
                        onClick = { retryNonce++ },
                        modifier = Modifier.testTag("reader_retry_page_$pageNumber")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.reader_page_retry))
                    }
                }
            }
        },
        modifier = modifier.then(
            if (fillViewport) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
        )
    )
}

@Composable
private fun ChapterEndNavigationBar(
    hasPreviousChapter: Boolean,
    hasNextChapter: Boolean,
    onPreviousChapter: () -> Unit,
    onNextChapter: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 32.dp)
            .navigationBarsPadding(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(
            onClick = onPreviousChapter,
            enabled = hasPreviousChapter,
            modifier = Modifier.testTag("reader_end_prev_chapter")
        ) {
            Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.reader_prev_chapter), fontWeight = FontWeight.SemiBold)
        }
        TextButton(
            onClick = onNextChapter,
            enabled = hasNextChapter,
            modifier = Modifier.testTag("reader_end_next_chapter")
        ) {
            Text(stringResource(R.string.reader_next_chapter), fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = null)
        }
    }
}
