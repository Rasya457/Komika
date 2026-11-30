package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.GenreMatchMode
import com.example.data.model.MangaGenre
import com.example.data.model.MangaItem
import com.example.data.model.MangaSortOption
import com.example.data.model.SearchViewMode
import com.example.data.model.StatusFilter
import com.example.data.repository.MangaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val selectedStatus: StatusFilter = StatusFilter.ALL,
    val selectedGenreIds: Set<String> = emptySet(),
    val genreMatchMode: GenreMatchMode = GenreMatchMode.AND,
    val sortOption: MangaSortOption = MangaSortOption.POPULAR,
    val viewMode: SearchViewMode = SearchViewMode.GRID,
    val availableGenres: List<MangaGenre> = emptyList(),
    val genresLoading: Boolean = true,
    val results: List<MangaItem> = emptyList(),
    val totalResults: Int = 0,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val canLoadMore: Boolean = false,
    val errorMessage: String? = null,
    val recentQueries: List<String> = emptyList()
) {
    val activeFilterCount: Int
        get() = selectedGenreIds.size +
            (if (selectedStatus != StatusFilter.ALL) 1 else 0) +
            (if (sortOption != MangaSortOption.POPULAR) 1 else 0)

    val hasActiveCriteria: Boolean
        get() = query.isNotBlank() || selectedGenreIds.isNotEmpty() || selectedStatus != StatusFilter.ALL
}

class SearchViewModel(
    private val mangaRepository: MangaRepository = MangaRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var loadMoreJob: Job? = null
    private var currentOffset: Int = 0

    init {
        loadGenres()
        executeSearch(debounceMs = 0L)
    }

    private fun loadGenres() {
        viewModelScope.launch {
            try {
                val genres = mangaRepository.getGenres()
                _uiState.update { it.copy(availableGenres = genres, genresLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(genresLoading = false) }
            }
        }
    }

    fun onQueryChanged(newQuery: String) {
        _uiState.update { it.copy(query = newQuery) }
        executeSearch(debounceMs = 400L)
    }

    fun onSearchSubmitted() {
        val trimmed = _uiState.value.query.trim()
        if (trimmed.length >= 2) {
            _uiState.update { state ->
                val updatedRecent = (listOf(trimmed) + state.recentQueries.filterNot { it.equals(trimmed, ignoreCase = true) })
                    .take(6)
                state.copy(recentQueries = updatedRecent)
            }
        }
        executeSearch(debounceMs = 0L)
    }

    fun onRecentQuerySelected(keyword: String) {
        _uiState.update { it.copy(query = keyword) }
        executeSearch(debounceMs = 0L)
    }

    fun clearQuery() {
        _uiState.update { it.copy(query = "") }
        executeSearch(debounceMs = 0L)
    }

    fun onStatusSelected(status: StatusFilter) {
        if (_uiState.value.selectedStatus == status) return
        _uiState.update { it.copy(selectedStatus = status) }
        executeSearch(debounceMs = 0L)
    }

    fun toggleGenre(genreId: String) {
        _uiState.update { state ->
            val updated = if (genreId in state.selectedGenreIds) {
                state.selectedGenreIds - genreId
            } else {
                state.selectedGenreIds + genreId
            }
            state.copy(selectedGenreIds = updated)
        }
        executeSearch(debounceMs = 150L)
    }

    fun applyFilterSheet(
        status: StatusFilter,
        genreIds: Set<String>,
        genreMatchMode: GenreMatchMode,
        sortOption: MangaSortOption
    ) {
        _uiState.update {
            it.copy(
                selectedStatus = status,
                selectedGenreIds = genreIds,
                genreMatchMode = genreMatchMode,
                sortOption = sortOption
            )
        }
        executeSearch(debounceMs = 0L)
    }

    fun applyGenreShortcut(genreId: String) {
        _uiState.update {
            it.copy(
                query = "",
                selectedStatus = StatusFilter.ALL,
                selectedGenreIds = setOf(genreId),
                sortOption = MangaSortOption.POPULAR
            )
        }
        executeSearch(debounceMs = 0L)
    }

    fun onSortSelected(sortOption: MangaSortOption) {
        if (_uiState.value.sortOption == sortOption) return
        _uiState.update { it.copy(sortOption = sortOption) }
        executeSearch(debounceMs = 0L)
    }

    fun onGenreMatchModeChanged(mode: GenreMatchMode) {
        if (_uiState.value.genreMatchMode == mode) return
        _uiState.update { it.copy(genreMatchMode = mode) }
        if (_uiState.value.selectedGenreIds.size > 1) {
            executeSearch(debounceMs = 0L)
        }
    }

    fun toggleViewMode() {
        _uiState.update { state ->
            val next = if (state.viewMode == SearchViewMode.GRID) SearchViewMode.LIST else SearchViewMode.GRID
            state.copy(viewMode = next)
        }
    }

    fun resetFilters() {
        _uiState.update {
            it.copy(
                query = "",
                selectedStatus = StatusFilter.ALL,
                selectedGenreIds = emptySet(),
                genreMatchMode = GenreMatchMode.AND,
                sortOption = MangaSortOption.POPULAR
            )
        }
        executeSearch(debounceMs = 0L)
    }

    fun retry() {
        if (_uiState.value.availableGenres.isEmpty()) {
            loadGenres()
        }
        executeSearch(debounceMs = 0L)
    }

    fun loadNextPage() {
        val state = _uiState.value
        if (state.isLoading || state.isLoadingMore || !state.canLoadMore) return
        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            try {
                val page = mangaRepository.searchManga(
                    query = state.query,
                    statusFilter = state.selectedStatus,
                    genreIds = state.selectedGenreIds,
                    genreMatchMode = state.genreMatchMode,
                    sortOption = state.sortOption,
                    offset = currentOffset,
                    limit = PAGE_SIZE
                )
                currentOffset += page.items.size
                _uiState.update { current ->
                    val merged = (current.results + page.items).distinctBy { it.id }
                    current.copy(
                        results = merged,
                        totalResults = page.total,
                        isLoadingMore = false,
                        canLoadMore = page.hasMore && page.items.isNotEmpty()
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoadingMore = false) }
            }
        }
    }

    private fun executeSearch(debounceMs: Long) {
        searchJob?.cancel()
        loadMoreJob?.cancel()
        searchJob = viewModelScope.launch {
            if (debounceMs > 0L) {
                delay(debounceMs)
            }
            val state = _uiState.value
            currentOffset = 0
            _uiState.update { it.copy(isLoading = true, errorMessage = null, isLoadingMore = false) }
            try {
                val page = mangaRepository.searchManga(
                    query = state.query,
                    statusFilter = state.selectedStatus,
                    genreIds = state.selectedGenreIds,
                    genreMatchMode = state.genreMatchMode,
                    sortOption = state.sortOption,
                    offset = 0,
                    limit = PAGE_SIZE
                )
                currentOffset = page.items.size
                _uiState.update { current ->
                    current.copy(
                        results = page.items,
                        totalResults = page.total,
                        isLoading = false,
                        canLoadMore = page.hasMore && page.items.isNotEmpty(),
                        errorMessage = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { current ->
                    current.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Gagal memuat hasil pencarian."
                    )
                }
            }
        }
    }

    private companion object {
        const val PAGE_SIZE = 24
    }
}
