package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.ReadingHistory
import com.example.data.firebase.UserLibraryRepository
import com.example.data.model.ChapterItem
import com.example.data.model.MangaItem
import com.example.data.repository.MangaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MangaDetailData(
    val manga: MangaItem,
    val chapters: List<ChapterItem>,
    val sortDescending: Boolean = true
)

class MangaDetailViewModel(
    private val mangaId: String,
    private val mangaRepository: MangaRepository = MangaRepository(),
    private val userLibraryRepository: UserLibraryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<MangaDetailData>>(UiState.Loading)
    val uiState: StateFlow<UiState<MangaDetailData>> = _uiState.asStateFlow()

    private val _bookmarkMessage = MutableStateFlow<String?>(null)
    val bookmarkMessage: StateFlow<String?> = _bookmarkMessage.asStateFlow()

    private val _isSavingBookmark = MutableStateFlow(false)
    val isSavingBookmark: StateFlow<Boolean> = _isSavingBookmark.asStateFlow()

    init {
        loadDetail()
    }

    fun loadDetail() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val detail = coroutineScope {
                    val mangaDeferred = async { mangaRepository.getMangaDetail(mangaId) }
                    val chaptersDeferred = async {
                        mangaRepository.getIndonesianChapters(mangaId = mangaId, descending = true)
                    }
                    MangaDetailData(
                        manga = mangaDeferred.await(),
                        chapters = chaptersDeferred.await(),
                        sortDescending = true
                    )
                }
                _uiState.value = UiState.Success(detail)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = UiState.Error(
                    e.localizedMessage ?: "Gagal memuat detail manga."
                )
            }
        }
    }

    fun toggleChapterOrder() {
        val current = _uiState.value as? UiState.Success ?: return
        val nextDesc = !current.data.sortDescending
        _uiState.value = UiState.Success(
            current.data.copy(
                chapters = current.data.chapters.reversed(),
                sortDescending = nextDesc
            )
        )
    }

    fun toggleLibrary(manga: MangaItem, currentlyInLibrary: Boolean) {
        if (_isSavingBookmark.value) return
        viewModelScope.launch {
            _isSavingBookmark.value = true
            val result = if (currentlyInLibrary) {
                userLibraryRepository.removeFromLibrary(manga.id)
            } else {
                userLibraryRepository.addToLibrary(manga)
            }
            _isSavingBookmark.value = false
            _bookmarkMessage.value = if (result.isSuccess) {
                if (currentlyInLibrary) "Dihapus dari Pustaka" else "Disimpan ke Pustaka"
            } else {
                "Gagal memperbarui Pustaka. Coba lagi."
            }
        }
    }

    fun consumeMessage() {
        _bookmarkMessage.update { null }
    }

    fun resolveStartChapter(chapters: List<ChapterItem>, history: ReadingHistory?): ChapterItem? {
        if (chapters.isEmpty()) return null
        if (history != null) {
            chapters.firstOrNull { it.id == history.lastChapterId }?.let { return it }
        }
        return chapters.minByOrNull { it.chapterNumber.toDoubleOrNull() ?: Double.MAX_VALUE }
            ?: chapters.lastOrNull()
    }
}
