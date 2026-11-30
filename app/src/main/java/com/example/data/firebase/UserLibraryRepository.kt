package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.local.LocalHistoryEntity
import com.example.data.local.LocalLibraryEntity
import com.example.data.local.LocalMangaDao
import com.example.data.local.LocalMangaDatabase
import com.example.data.model.ChapterItem
import com.example.data.model.MangaItem
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UserLibraryRepository(
    private val db: FirebaseFirestore,
    private val localDao: LocalMangaDao,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localDao = LocalMangaDatabase.getInstance(context.applicationContext).localMangaDao()
    )

    private fun currentSignedInUid(): String? = auth.currentUser?.uid?.takeIf { it.isNotBlank() }

    fun observeLibrary(userId: String?): Flow<List<LibraryEntry>> {
        if (userId.isNullOrBlank()) {
            return localDao.observeLibrary().map { list -> list.map { it.toLibraryEntry() } }
        }
        return flow {
            val path = "users/$userId/library"
            emitAll(
                db.collection("users").document(userId).collection("library")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            LibraryEntry::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedByDescending { it.addedAt ?: Timestamp(0, 0) }
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        throw error
                    }
            )
        }
    }

    fun observeHistory(userId: String?): Flow<List<ReadingHistory>> {
        if (userId.isNullOrBlank()) {
            return localDao.observeHistory().map { list -> list.map { it.toReadingHistory() } }
        }
        return flow {
            val path = "users/$userId/history"
            emitAll(
                db.collection("users").document(userId).collection("history")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            ReadingHistory::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        throw error
                    }
            )
        }
    }

    suspend fun addToLibrary(manga: MangaItem): Result<Unit> {
        val uid = currentSignedInUid()
        val safeTitle = manga.title.trim().take(300).ifBlank { "Tanpa Judul" }
        val safeCover = manga.coverUrl.take(600)
        val safeGenres = manga.genres.map { it.indonesianName }.distinct().take(15)
        val validYear = manga.year?.takeIf { it in 0..2100 }

        if (uid == null) {
            return try {
                require(manga.id.isNotBlank()) { "ID manga tidak valid" }
                val now = System.currentTimeMillis()
                val existing = localDao.getLibraryItem(manga.id)
                localDao.upsertLibrary(
                    LocalLibraryEntity(
                        mangaId = manga.id,
                        title = safeTitle,
                        coverUrl = safeCover,
                        status = manga.status.apiValue,
                        year = validYear?.toLong(),
                        genresCsv = safeGenres.joinToString("|"),
                        addedAtMillis = existing?.addedAtMillis ?: now,
                        updatedAtMillis = now
                    )
                )
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        var docPath = "users/$uid/library/${manga.id}"
        return try {
            require(manga.id.isNotBlank()) { "ID manga tidak valid" }
            val docRef = db.collection("users").document(uid)
                .collection("library").document(manga.id)
            docPath = docRef.path

            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val updatePayload = mutableMapOf<String, Any>(
                    "title" to safeTitle,
                    "coverUrl" to safeCover,
                    "status" to manga.status.apiValue,
                    "genres" to safeGenres,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (validYear != null) {
                    updatePayload["year"] = validYear
                }
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "userId" to uid,
                    "mangaId" to manga.id,
                    "title" to safeTitle,
                    "coverUrl" to safeCover,
                    "status" to manga.status.apiValue,
                    "year" to validYear,
                    "genres" to safeGenres,
                    "addedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeFromLibrary(mangaId: String): Result<Unit> {
        val uid = currentSignedInUid()
        if (uid == null) {
            return try {
                require(mangaId.isNotBlank()) { "ID manga tidak valid" }
                localDao.deleteLibrary(mangaId)
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        var docPath = "users/$uid/library/$mangaId"
        return try {
            require(mangaId.isNotBlank()) { "ID manga tidak valid" }
            val docRef = db.collection("users").document(uid)
                .collection("library").document(mangaId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveReadingProgress(
        mangaId: String,
        title: String,
        coverUrl: String,
        chapter: ChapterItem,
        pageIndex: Int,
        totalPages: Int
    ): Result<Unit> {
        val uid = currentSignedInUid()
        val safeTitle = title.trim().take(300).ifBlank { "Tanpa Judul" }
        val safeCover = coverUrl.take(600)
        val safeChapterNumber = chapter.chapterNumber.take(32)
        val safeChapterTitle = chapter.title.take(200)
        val safePage = pageIndex.coerceIn(0, 5000)
        val safeTotal = totalPages.coerceIn(0, 5000)

        if (uid == null) {
            return try {
                require(mangaId.isNotBlank() && chapter.id.isNotBlank()) { "ID manga atau chapter kosong" }
                val now = System.currentTimeMillis()
                val existing = localDao.getHistoryItem(mangaId)
                val existingChapters = existing?.readChapterIdsCsv?.split("|")?.filter { it.isNotBlank() }.orEmpty()
                val mergedChapters = (existingChapters + chapter.id).distinct().takeLast(500)
                localDao.upsertHistory(
                    LocalHistoryEntity(
                        mangaId = mangaId,
                        title = safeTitle,
                        coverUrl = safeCover,
                        lastChapterId = chapter.id,
                        lastChapterNumber = safeChapterNumber,
                        lastChapterTitle = safeChapterTitle,
                        lastPageIndex = safePage.toLong(),
                        totalPages = safeTotal.toLong(),
                        readChapterIdsCsv = mergedChapters.joinToString("|"),
                        createdAtMillis = existing?.createdAtMillis ?: now,
                        updatedAtMillis = now
                    )
                )
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        var docPath = "users/$uid/history/$mangaId"
        return try {
            require(mangaId.isNotBlank() && chapter.id.isNotBlank()) { "ID manga atau chapter kosong" }
            val docRef = db.collection("users").document(uid)
                .collection("history").document(mangaId)
            docPath = docRef.path

            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val existingHistory = existingSnap.toObject(
                    ReadingHistory::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                val mergedChapters = ((existingHistory?.readChapterIds.orEmpty()) + chapter.id)
                    .distinct()
                    .takeLast(500)
                val updatePayload = mapOf(
                    "title" to safeTitle,
                    "coverUrl" to safeCover,
                    "lastChapterId" to chapter.id,
                    "lastChapterNumber" to safeChapterNumber,
                    "lastChapterTitle" to safeChapterTitle,
                    "lastPageIndex" to safePage,
                    "totalPages" to safeTotal,
                    "readChapterIds" to mergedChapters,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "userId" to uid,
                    "mangaId" to mangaId,
                    "title" to safeTitle,
                    "coverUrl" to safeCover,
                    "lastChapterId" to chapter.id,
                    "lastChapterNumber" to safeChapterNumber,
                    "lastChapterTitle" to safeChapterTitle,
                    "lastPageIndex" to safePage,
                    "totalPages" to safeTotal,
                    "readChapterIds" to listOf(chapter.id),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeHistory(mangaId: String): Result<Unit> {
        val uid = currentSignedInUid()
        if (uid == null) {
            return try {
                require(mangaId.isNotBlank()) { "ID manga tidak valid" }
                localDao.deleteHistory(mangaId)
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        var docPath = "users/$uid/history/$mangaId"
        return try {
            require(mangaId.isNotBlank()) { "ID manga tidak valid" }
            val docRef = db.collection("users").document(uid)
                .collection("history").document(mangaId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
