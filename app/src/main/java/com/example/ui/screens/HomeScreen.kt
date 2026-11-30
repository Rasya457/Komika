package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.firebase.ReadingHistory
import com.example.data.model.MangaItem
import com.example.ui.components.ErrorRetryView
import com.example.ui.components.MangaCardSkeleton
import com.example.ui.components.MangaCoverImage
import com.example.ui.components.MangaPosterCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.viewmodel.HomeFeedData
import com.example.ui.viewmodel.UiState

@Composable
fun HomeScreen(
    homeState: UiState<HomeFeedData>,
    readingHistory: List<ReadingHistory>,
    libraryIds: Set<String>,
    onRetry: () -> Unit,
    onOpenManga: (String) -> Unit,
    onContinueReading: (mangaId: String, chapterId: String) -> Unit,
    onOpenSearch: () -> Unit,
    onSelectGenreShortcut: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val gridColumns = when {
            maxWidth >= 1000.dp -> 5
            maxWidth >= 720.dp -> 4
            maxWidth >= 500.dp -> 3
            else -> 2
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_feed_list"),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            item {
                HomeTopHeader(onOpenSearch = onOpenSearch)
            }

            when (homeState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(220.dp)
                                .clip(MaterialTheme.shapes.large)
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                        )
                    }
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            repeat(2) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    repeat(gridColumns) {
                                        MangaCardSkeleton(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        ErrorRetryView(
                            message = homeState.message,
                            onRetry = onRetry
                        )
                    }
                }

                is UiState.Success -> {
                    val feed = homeState.data

                    if (feed.featured != null) {
                        item {
                            FeaturedHeroBanner(
                                manga = feed.featured,
                                onOpenManga = { onOpenManga(feed.featured.id) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }

                    if (readingHistory.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeader(
                                    title = stringResource(R.string.home_continue_reading),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(readingHistory.take(10), key = { it.mangaId }) { entry ->
                                        ContinueReadingCard(
                                            entry = entry,
                                            onClick = { onContinueReading(entry.mangaId, entry.lastChapterId) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (feed.highlightGenres.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader(
                                    title = stringResource(R.string.home_explore_genres),
                                    actionLabel = stringResource(R.string.home_see_all),
                                    onActionClick = onOpenSearch,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(feed.highlightGenres, key = { it.id }) { genre ->
                                        SuggestionChip(
                                            onClick = { onSelectGenreShortcut(genre.id) },
                                            label = {
                                                Text(
                                                    text = genre.indonesianName,
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                            },
                                            colors = SuggestionChipDefaults.suggestionChipColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                                labelColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier.testTag("home_genre_${genre.id}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (feed.popular.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeader(
                                    title = stringResource(R.string.home_popular_title),
                                    actionLabel = stringResource(R.string.home_see_all),
                                    onActionClick = onOpenSearch,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(feed.popular.take(12), key = { it.id }) { manga ->
                                        MangaPosterCard(
                                            manga = manga,
                                            inLibrary = manga.id in libraryIds,
                                            onClick = { onOpenManga(manga.id) },
                                            modifier = Modifier.width(144.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (feed.latest.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = stringResource(R.string.home_latest_title),
                                actionLabel = stringResource(R.string.home_see_all),
                                onActionClick = onOpenSearch,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                        val chunked = feed.latest.chunked(gridColumns)
                        items(chunked) { rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { manga ->
                                    MangaPosterCard(
                                        manga = manga,
                                        inLibrary = manga.id in libraryIds,
                                        onClick = { onOpenManga(manga.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(gridColumns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTopHeader(onOpenSearch: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 12.dp, top = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "KomikNusa",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Katalog Manga Bahasa Indonesia",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.testTag("home_quick_search_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.nav_search),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun FeaturedHeroBanner(
    manga: MangaItem,
    onOpenManga: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(236.dp)
            .testTag("home_featured_card")
            .clickable(onClick = onOpenManga),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            MangaCoverImage(
                url = manga.coverFullUrl.ifBlank { manga.coverUrl },
                title = manga.title,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0xEE0B0C10),
                                0.62f to Color(0xCC0B0C10),
                                1.0f to Color(0x440B0C10)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = stringResource(R.string.home_featured_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        StatusBadge(status = manga.status)
                    }
                    Text(
                        text = manga.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (manga.genres.isNotEmpty()) {
                        Text(
                            text = manga.genres.take(3).joinToString(" • ") { it.indonesianName },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Button(
                        onClick = onOpenManga,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.home_read_now),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .width(106.dp)
                        .aspectRatio(0.70f)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    MangaCoverImage(
                        url = manga.coverUrl,
                        title = manga.title,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinueReadingCard(
    entry: ReadingHistory,
    onClick: () -> Unit
) {
    val progress = if (entry.totalPages > 0L) {
        ((entry.lastPageIndex + 1).toFloat() / entry.totalPages.toFloat()).coerceIn(0f, 1f)
    } else 0.1f

    Card(
        modifier = Modifier
            .width(240.dp)
            .testTag("continue_card_${entry.mangaId}")
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .aspectRatio(0.72f)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                MangaCoverImage(
                    url = entry.coverUrl,
                    title = entry.title,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Ch. ${entry.lastChapterNumber.ifBlank { "1" }} • Hal. ${entry.lastPageIndex + 1}/${entry.totalPages.coerceAtLeast(1)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }
        }
    }
}
