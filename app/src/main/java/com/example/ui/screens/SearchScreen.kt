package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GenreMatchMode
import com.example.data.model.MangaGenre
import com.example.data.model.MangaSortOption
import com.example.data.model.SearchViewMode
import com.example.data.model.StatusFilter
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorRetryView
import com.example.ui.components.MangaCardSkeleton
import com.example.ui.components.MangaListRowCard
import com.example.ui.components.MangaPosterCard
import com.example.ui.viewmodel.SearchUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    uiState: SearchUiState,
    libraryIds: Set<String>,
    onQueryChanged: (String) -> Unit,
    onSearchSubmitted: () -> Unit,
    onRecentQuerySelected: (String) -> Unit,
    onClearQuery: () -> Unit,
    onStatusSelected: (StatusFilter) -> Unit,
    onToggleGenre: (String) -> Unit,
    onApplyFilterSheet: (StatusFilter, Set<String>, GenreMatchMode, MangaSortOption) -> Unit,
    onSortSelected: (MangaSortOption) -> Unit,
    onGenreMatchModeChanged: (GenreMatchMode) -> Unit,
    onToggleViewMode: () -> Unit,
    onResetFilters: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenManga: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showFilterSheet by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isExpandedLayout = maxWidth >= 840.dp

        if (isExpandedLayout) {
            Row(modifier = Modifier.fillMaxSize()) {
                DesktopFilterSidePane(
                    uiState = uiState,
                    onStatusSelected = onStatusSelected,
                    onToggleGenre = onToggleGenre,
                    onSortSelected = onSortSelected,
                    onGenreMatchModeChanged = onGenreMatchModeChanged,
                    onResetFilters = onResetFilters,
                    modifier = Modifier
                        .width(308.dp)
                        .fillMaxHeight()
                )
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SearchResultsColumn(
                    uiState = uiState,
                    libraryIds = libraryIds,
                    showCompactFilterControls = false,
                    onQueryChanged = onQueryChanged,
                    onSearchSubmitted = onSearchSubmitted,
                    onRecentQuerySelected = onRecentQuerySelected,
                    onClearQuery = onClearQuery,
                    onStatusSelected = onStatusSelected,
                    onToggleGenre = onToggleGenre,
                    onOpenFilterSheet = { showFilterSheet = true },
                    onToggleViewMode = onToggleViewMode,
                    onResetFilters = onResetFilters,
                    onRetry = onRetry,
                    onLoadMore = onLoadMore,
                    onOpenManga = onOpenManga,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            SearchResultsColumn(
                uiState = uiState,
                libraryIds = libraryIds,
                showCompactFilterControls = true,
                onQueryChanged = onQueryChanged,
                onSearchSubmitted = onSearchSubmitted,
                onRecentQuerySelected = onRecentQuerySelected,
                onClearQuery = onClearQuery,
                onStatusSelected = onStatusSelected,
                onToggleGenre = onToggleGenre,
                onOpenFilterSheet = { showFilterSheet = true },
                onToggleViewMode = onToggleViewMode,
                onResetFilters = onResetFilters,
                onRetry = onRetry,
                onLoadMore = onLoadMore,
                onOpenManga = onOpenManga,
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            FilterBottomSheetContent(
                initialStatus = uiState.selectedStatus,
                initialGenres = uiState.selectedGenreIds,
                initialMatchMode = uiState.genreMatchMode,
                initialSort = uiState.sortOption,
                availableGenres = uiState.availableGenres,
                onApply = { status, genres, mode, sort ->
                    onApplyFilterSheet(status, genres, mode, sort)
                    showFilterSheet = false
                },
                onReset = {
                    onResetFilters()
                    showFilterSheet = false
                }
            )
        }
    }
}

@Composable
private fun SearchResultsColumn(
    uiState: SearchUiState,
    libraryIds: Set<String>,
    showCompactFilterControls: Boolean,
    onQueryChanged: (String) -> Unit,
    onSearchSubmitted: () -> Unit,
    onRecentQuerySelected: (String) -> Unit,
    onClearQuery: () -> Unit,
    onStatusSelected: (StatusFilter) -> Unit,
    onToggleGenre: (String) -> Unit,
    onOpenFilterSheet: () -> Unit,
    onToggleViewMode: () -> Unit,
    onResetFilters: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenManga: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val genreLookup = remember(uiState.availableGenres) {
        uiState.availableGenres.associateBy { it.id }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Sticky Search Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = uiState.query,
                    onValueChange = onQueryChanged,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (uiState.query.isNotEmpty()) {
                            IconButton(
                                onClick = onClearQuery,
                                modifier = Modifier.testTag("search_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.search_clear)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboardController?.hide()
                            onSearchSubmitted()
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("search_keyword_input")
                )

                if (showCompactFilterControls) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (uiState.activeFilterCount > 0) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            if (uiState.activeFilterCount > 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                    ) {
                        IconButton(
                            onClick = onOpenFilterSheet,
                            modifier = Modifier
                                .size(54.dp)
                                .testTag("search_filter_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (uiState.activeFilterCount > 0) {
                                        Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                            Text(uiState.activeFilterCount.toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FilterList,
                                    contentDescription = stringResource(R.string.search_filter_button),
                                    tint = if (uiState.activeFilterCount > 0) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (showCompactFilterControls) {
                // Quick Status Filter Bar
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("search_status_chips_row")
                ) {
                    items(StatusFilter.entries) { status ->
                        val selected = uiState.selectedStatus == status
                        FilterChip(
                            selected = selected,
                            onClick = { onStatusSelected(status) },
                            label = { Text(status.labelId) },
                            leadingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("status_chip_${status.name.lowercase()}")
                        )
                    }
                }

                // Quick Genre Filter Row
                if (uiState.availableGenres.isNotEmpty()) {
                    val quickGenres = remember(uiState.availableGenres) {
                        uiState.availableGenres.filter { it.group == "genre" }.take(14)
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("search_quick_genres_row")
                    ) {
                        items(quickGenres, key = { it.id }) { genre ->
                            val selected = genre.id in uiState.selectedGenreIds
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleGenre(genre.id) },
                                label = { Text(genre.indonesianName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("quick_genre_${genre.id}")
                            )
                        }
                    }
                }
            }

            // Recent Search Keywords
            AnimatedVisibility(visible = uiState.query.isBlank() && uiState.recentQueries.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = stringResource(R.string.search_recent_title),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    items(uiState.recentQueries) { recent ->
                        SuggestionChip(
                            onClick = { onRecentQuerySelected(recent) },
                            label = { Text(recent, maxLines = 1) }
                        )
                    }
                }
            }

            // Active Filter Chips Summary + Reset
            AnimatedVisibility(visible = uiState.selectedStatus != StatusFilter.ALL || uiState.selectedGenreIds.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (uiState.selectedStatus != StatusFilter.ALL) {
                        item {
                            InputChip(
                                selected = true,
                                onClick = { onStatusSelected(StatusFilter.ALL) },
                                label = { Text("Status: ${uiState.selectedStatus.labelId}") },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                colors = InputChipDefaults.inputChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            )
                        }
                    }
                    items(uiState.selectedGenreIds.toList(), key = { it }) { genreId ->
                        val label = genreLookup[genreId]?.indonesianName ?: "Genre"
                        InputChip(
                            selected = true,
                            onClick = { onToggleGenre(genreId) },
                            label = { Text(label) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            colors = InputChipDefaults.inputChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                    item {
                        TextButton(
                            onClick = onResetFilters,
                            modifier = Modifier.testTag("search_reset_filters_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.search_reset_filters))
                        }
                    }
                }
            }

            // Results Count & View Mode Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val countText = when {
                    uiState.isLoading -> "Mencari katalog manga..."
                    uiState.totalResults > 0 -> stringResource(
                        R.string.search_results_count,
                        uiState.results.size,
                        uiState.totalResults
                    )
                    else -> "0 manga ditemukan"
                }
                Text(
                    text = countText,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = uiState.sortOption.labelId,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        onClick = onToggleViewMode,
                        modifier = Modifier.testTag("search_toggle_view_mode")
                    ) {
                        Icon(
                            imageVector = if (uiState.viewMode == SearchViewMode.GRID) {
                                Icons.AutoMirrored.Rounded.ViewList
                            } else {
                                Icons.Rounded.GridView
                            },
                            contentDescription = if (uiState.viewMode == SearchViewMode.GRID) {
                                stringResource(R.string.search_view_list)
                            } else {
                                stringResource(R.string.search_view_grid)
                            },
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        // Responsive Results Body
        when {
            uiState.isLoading -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 148.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(8) {
                        MangaCardSkeleton()
                    }
                }
            }

            uiState.errorMessage != null -> {
                ErrorRetryView(
                    message = uiState.errorMessage,
                    onRetry = onRetry,
                    modifier = Modifier.fillMaxSize()
                )
            }

            uiState.results.isEmpty() -> {
                EmptyStateView(
                    icon = Icons.Rounded.SearchOff,
                    title = stringResource(R.string.search_empty_title),
                    subtitle = stringResource(R.string.search_empty_subtitle),
                    actionLabel = if (uiState.hasActiveCriteria) {
                        stringResource(R.string.search_reset_filters)
                    } else null,
                    onActionClick = if (uiState.hasActiveCriteria) onResetFilters else null
                )
            }

            uiState.viewMode == SearchViewMode.GRID -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 148.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("search_results_grid")
                ) {
                    items(uiState.results, key = { it.id }) { manga ->
                        MangaPosterCard(
                            manga = manga,
                            inLibrary = manga.id in libraryIds,
                            onClick = { onOpenManga(manga.id) }
                        )
                    }
                    if (uiState.canLoadMore || uiState.isLoadingMore) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            PaginationFooter(
                                isLoadingMore = uiState.isLoadingMore,
                                onLoadMore = onLoadMore
                            )
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("search_results_list")
                ) {
                    items(uiState.results, key = { it.id }) { manga ->
                        MangaListRowCard(
                            manga = manga,
                            inLibrary = manga.id in libraryIds,
                            onClick = { onOpenManga(manga.id) }
                        )
                    }
                    if (uiState.canLoadMore || uiState.isLoadingMore) {
                        item {
                            PaginationFooter(
                                isLoadingMore = uiState.isLoadingMore,
                                onLoadMore = onLoadMore
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaginationFooter(
    isLoadingMore: Boolean,
    onLoadMore: () -> Unit
) {
    LaunchedEffect(isLoadingMore) {
        if (!isLoadingMore) {
            onLoadMore()
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isLoadingMore) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2.5.dp
            )
        } else {
            OutlinedButton(
                onClick = onLoadMore,
                modifier = Modifier.testTag("search_load_more_button")
            ) {
                Text(stringResource(R.string.search_load_more))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun DesktopFilterSidePane(
    uiState: SearchUiState,
    onStatusSelected: (StatusFilter) -> Unit,
    onToggleGenre: (String) -> Unit,
    onSortSelected: (MangaSortOption) -> Unit,
    onGenreMatchModeChanged: (GenreMatchMode) -> Unit,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    var genreSearch by remember { mutableStateOf("") }
    val filteredGenres = remember(uiState.availableGenres, genreSearch) {
        if (genreSearch.isBlank()) uiState.availableGenres
        else uiState.availableGenres.filter {
            it.indonesianName.contains(genreSearch, ignoreCase = true) ||
                it.englishName.contains(genreSearch, ignoreCase = true)
        }
    }

    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.search_filter_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (uiState.hasActiveCriteria) {
                TextButton(onClick = onResetFilters) {
                    Text(stringResource(R.string.search_reset_filters))
                }
            }
        }

        FilterSectionContent(
            selectedStatus = uiState.selectedStatus,
            onStatusSelected = onStatusSelected,
            selectedSort = uiState.sortOption,
            onSortSelected = onSortSelected,
            genreMatchMode = uiState.genreMatchMode,
            onGenreMatchModeChanged = onGenreMatchModeChanged,
            genreSearch = genreSearch,
            onGenreSearchChanged = { genreSearch = it },
            filteredGenres = filteredGenres,
            selectedGenreIds = uiState.selectedGenreIds,
            onToggleGenre = onToggleGenre
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterBottomSheetContent(
    initialStatus: StatusFilter,
    initialGenres: Set<String>,
    initialMatchMode: GenreMatchMode,
    initialSort: MangaSortOption,
    availableGenres: List<MangaGenre>,
    onApply: (StatusFilter, Set<String>, GenreMatchMode, MangaSortOption) -> Unit,
    onReset: () -> Unit
) {
    var draftStatus by remember { mutableStateOf(initialStatus) }
    var draftGenres by remember { mutableStateOf(initialGenres) }
    var draftMatchMode by remember { mutableStateOf(initialMatchMode) }
    var draftSort by remember { mutableStateOf(initialSort) }
    var genreSearch by remember { mutableStateOf("") }

    val filteredGenres = remember(availableGenres, genreSearch) {
        if (genreSearch.isBlank()) availableGenres
        else availableGenres.filter {
            it.indonesianName.contains(genreSearch, ignoreCase = true) ||
                it.englishName.contains(genreSearch, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.search_filter_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            TextButton(onClick = onReset) {
                Text(stringResource(R.string.search_reset_filters))
            }
        }

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FilterSectionContent(
                selectedStatus = draftStatus,
                onStatusSelected = { draftStatus = it },
                selectedSort = draftSort,
                onSortSelected = { draftSort = it },
                genreMatchMode = draftMatchMode,
                onGenreMatchModeChanged = { draftMatchMode = it },
                genreSearch = genreSearch,
                onGenreSearchChanged = { genreSearch = it },
                filteredGenres = filteredGenres,
                selectedGenreIds = draftGenres,
                onToggleGenre = { id ->
                    draftGenres = if (id in draftGenres) draftGenres - id else draftGenres + id
                }
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onReset,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Text(stringResource(R.string.search_reset_filters))
            }
            Button(
                onClick = { onApply(draftStatus, draftGenres, draftMatchMode, draftSort) },
                modifier = Modifier
                    .weight(1.4f)
                    .height(50.dp)
                    .testTag("filter_apply_button")
            ) {
                val countSuffix = if (draftGenres.isNotEmpty()) " (${draftGenres.size})" else ""
                Text(
                    text = stringResource(R.string.search_apply_filters) + countSuffix,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun FilterSectionContent(
    selectedStatus: StatusFilter,
    onStatusSelected: (StatusFilter) -> Unit,
    selectedSort: MangaSortOption,
    onSortSelected: (MangaSortOption) -> Unit,
    genreMatchMode: GenreMatchMode,
    onGenreMatchModeChanged: (GenreMatchMode) -> Unit,
    genreSearch: String,
    onGenreSearchChanged: (String) -> Unit,
    filteredGenres: List<MangaGenre>,
    selectedGenreIds: Set<String>,
    onToggleGenre: (String) -> Unit
) {
    // Status Section
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.search_status_label),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusFilter.entries.forEach { status ->
                val selected = selectedStatus == status
                FilterChip(
                    selected = selected,
                    onClick = { onStatusSelected(status) },
                    label = { Text(status.labelId) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }
    }

    // Sort Section
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.search_sort_label),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MangaSortOption.entries.forEach { option ->
                val selected = selectedSort == option
                FilterChip(
                    selected = selected,
                    onClick = { onSortSelected(option) },
                    label = { Text(option.labelId) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                )
            }
        }
    }

    // Genre Match Mode Section
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.search_genre_mode_label),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            GenreMatchMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = genreMatchMode == mode,
                    onClick = { onGenreMatchModeChanged(mode) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = GenreMatchMode.entries.size
                    ),
                    label = {
                        Text(
                            text = mode.labelId,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                )
            }
        }
    }

    // Multi-Genre Picker Section
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "${stringResource(R.string.search_genre_label)} (${selectedGenreIds.size} dipilih)",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        OutlinedTextField(
            value = genreSearch,
            onValueChange = onGenreSearchChanged,
            placeholder = { Text(stringResource(R.string.search_genre_hint)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("filter_genre_search_input")
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            filteredGenres.forEach { genre ->
                val selected = genre.id in selectedGenreIds
                FilterChip(
                    selected = selected,
                    onClick = { onToggleGenre(genre.id) },
                    label = { Text(genre.indonesianName) },
                    leadingIcon = if (selected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }
    }
}
