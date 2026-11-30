package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.MangaGenre
import com.example.data.model.MangaItem
import com.example.data.repository.MangaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HomeFeedData(
    val featured: MangaItem?,
    val popular: List<MangaItem>,
    val latest: List<MangaItem>,
    val highlightGenres: List<MangaGenre>
)

class HomeViewModel(
    private val mangaRepository: MangaRepository = MangaRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<HomeFeedData>>(UiState.Loading)
    val uiState: StateFlow<UiState<HomeFeedData>> = _uiState.asStateFlow()

    init {
        loadHomeFeed()
    }

    fun loadHomeFeed() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val feed = coroutineScope {
                    val popularDeferred = async { mangaRepository.getPopularIndonesianManga(limit = 16) }
                    val latestDeferred = async { mangaRepository.getLatestIndonesianManga(limit = 18) }
                    val genresDeferred = async {
                        runCatching { mangaRepository.getGenres() }.getOrDefault(emptyList())
                    }

                    val popularList = popularDeferred.await()
                    val latestList = latestDeferred.await()
                    val genres = genresDeferred.await()
                        .filter { it.group == "genre" }
                        .take(12)

                    HomeFeedData(
                        featured = popularList.firstOrNull { it.coverUrl.isNotBlank() } ?: popularList.firstOrNull(),
                        popular = popularList,
                        latest = latestList,
                        highlightGenres = genres
                    )
                }
                _uiState.value = UiState.Success(feed)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = UiState.Error(
                    e.localizedMessage ?: "Gagal memuat katalog manga bahasa Indonesia."
                )
            }
        }
    }
}
