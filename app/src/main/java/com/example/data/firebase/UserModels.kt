package com.example.data.firebase

import androidx.annotation.Keep
import com.example.data.model.MangaStatus
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class LibraryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mangaId: String = "",
    val title: String = "",
    val coverUrl: String = "",
    val status: String = "unknown",
    val year: Long? = null,
    val genres: List<String> = emptyList(),
    @ServerTimestamp val addedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: MangaStatus
        get() = MangaStatus.fromApiValue(status)
}

@Keep
@IgnoreExtraProperties
data class ReadingHistory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mangaId: String = "",
    val title: String = "",
    val coverUrl: String = "",
    val lastChapterId: String = "",
    val lastChapterNumber: String = "",
    val lastChapterTitle: String = "",
    val lastPageIndex: Long = 0L,
    val totalPages: Long = 0L,
    val readChapterIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
