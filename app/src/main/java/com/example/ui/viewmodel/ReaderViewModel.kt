package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.UserLibraryRepository
import com.example.data.model.ChapterItem
import com.example.data.model.ChapterPages
import com.example.data.model.ReaderMode
import com.example.data.repository.MangaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ReaderBackdrop(val labelId: String, val colorHex: Long) {
    PURE_BLACK("Hitam Pekat", 0xFF000000),
    CHARCOAL("Arang Gelap", 0xFF14161F),
    WARM_SEPIA("Sepia Hangat", 0xFFF3EBDD)
}

data class ReaderUiState(
    val mangaTitle: String = "",
    val mangaCoverUrl: String = "",
    val chaptersAsc: List<ChapterItem> = emptyList(),
    val currentChapterIndex: Int = -1,
    val pages: ChapterPages? = null,
    val currentPageIndex: Int = 0,
    val readerMode: ReaderMode = ReaderMode.VERTICAL_WEBTOON,
    val backdrop: ReaderBackdrop = ReaderBackdrop.PURE_BLACK,
    val zoomScale: Float = 1f,
    val dataSaverEnabled: Boolean = true,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
) {
    val currentChapter: ChapterItem?
        get() = chaptersAsc.getOrNull(currentChapterIndex)

    val activePageUrls: List<String>
        get() = pages?.let { if (dataSaverEnabled) it.dataSaverUrls else it.hdUrls }.orEmpty()

    val hasPreviousChapter: Boolean get() = currentChapterIndex > 0
    val hasNextChapter: Boolean get() = currentChapterIndex in 0 until (chaptersAsc.size - 1)
}

class ReaderViewModel(
    private val mangaId: String,
    initialChapterId: String,
    private val mangaRepository: MangaRepository = MangaRepository(),
    private val userLibraryRepository: UserLibraryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    init {
        loadInitialChapter(initialChapterId)
    }

    private fun loadInitialChapter(chapterId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                coroutineScope {
                    val mangaDeferred = async { runCatching { mangaRepository.getMangaDetail(mangaId) }.getOrNull() }
                    val chaptersDeferred = async {
                        runCatching { mangaRepository.getIndonesianChapters(mangaId, descending = false) }
                            .getOrDefault(emptyList())
                    }
                    val pagesDeferred = async { mangaRepository.getChapterPages(chapterId) }

                    val manga = mangaDeferred.await()
                    val chapters = chaptersDeferred.await()
                    val pages = pagesDeferred.await()
                    val index = chapters.indexOfFirst { it.id == chapterId }

                    _uiState.update {
                        it.copy(
                            mangaTitle = manga?.title ?: "Pembaca Manga",
                            mangaCoverUrl = manga?.coverUrl ?: "",
                            chaptersAsc = chapters,
                            currentChapterIndex = index,
                            pages = pages,
                            currentPageIndex = 0,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                    persistProgress(pageIndex = 0)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Gagal memuat halaman chapter."
                    )
                }
            }
        }
    }

    fun openChapterByIndex(targetIndex: Int) {
        val chapter = _uiState.value.chaptersAsc.getOrNull(targetIndex) ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    currentChapterIndex = targetIndex,
                    isLoading = true,
                    errorMessage = null,
                    currentPageIndex = 0,
                    zoomScale = MIN_ZOOM
                )
            }
            try {
                val pages = mangaRepository.getChapterPages(chapter.id)
                _uiState.update {
                    it.copy(
                        pages = pages,
                        currentPageIndex = 0,
                        isLoading = false,
                        errorMessage = null
                    )
                }
                persistProgress(pageIndex = 0)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Gagal memuat halaman chapter."
                    )
                }
            }
        }
    }

    fun retryCurrentChapter() {
        val state = _uiState.value
        val chapter = state.currentChapter
        if (chapter != null) {
            openChapterByIndex(state.currentChapterIndex)
        } else {
            val fallbackId = state.pages?.chapterId
            if (!fallbackId.isNullOrBlank()) {
                loadInitialChapter(fallbackId)
            }
        }
    }

    fun onPageChanged(newPageIndex: Int) {
        val total = _uiState.value.activePageUrls.size
        if (total == 0) return
        val clamped = newPageIndex.coerceIn(0, total - 1)
        if (_uiState.value.currentPageIndex == clamped) return
        _uiState.update { it.copy(currentPageIndex = clamped) }
        persistProgress(pageIndex = clamped)
    }

    fun setReaderMode(mode: ReaderMode) {
        _uiState.update { it.copy(readerMode = mode) }
    }

    fun toggleQuickReaderMode() {
        _uiState.update { state ->
            val next = if (state.readerMode == ReaderMode.VERTICAL_WEBTOON) {
                ReaderMode.PAGED_RTL
            } else {
                ReaderMode.VERTICAL_WEBTOON
            }
            state.copy(readerMode = next)
        }
    }

    fun setBackdrop(backdrop: ReaderBackdrop) {
        _uiState.update { it.copy(backdrop = backdrop) }
    }

    fun setZoomScale(scale: Float) {
        _uiState.update { it.copy(zoomScale = scale.coerceIn(MIN_ZOOM, MAX_ZOOM)) }
    }

    fun zoomIn() {
        _uiState.update { it.copy(zoomScale = (it.zoomScale + ZOOM_STEP).coerceIn(MIN_ZOOM, MAX_ZOOM)) }
    }

    fun zoomOut() {
        _uiState.update { it.copy(zoomScale = (it.zoomScale - ZOOM_STEP).coerceIn(MIN_ZOOM, MAX_ZOOM)) }
    }

    fun resetZoom() {
        _uiState.update { it.copy(zoomScale = MIN_ZOOM) }
    }

    fun setDataSaverEnabled(enabled: Boolean) {
        _uiState.update { it.copy(dataSaverEnabled = enabled) }
    }

    private companion object {
        const val MIN_ZOOM = 1f
        const val MAX_ZOOM = 4f
        const val ZOOM_STEP = 0.5f
    }

    private fun persistProgress(pageIndex: Int) {
        val state = _uiState.value
        val chapter = state.currentChapter ?: return
        val totalPages = state.activePageUrls.size
        viewModelScope.launch {
            userLibraryRepository.saveReadingProgress(
                mangaId = mangaId,
                title = state.mangaTitle,
                coverUrl = state.mangaCoverUrl,
                chapter = chapter,
                pageIndex = pageIndex,
                totalPages = totalPages
            )
        }
    }
}
