package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.firebase.LibraryEntry
import com.example.data.firebase.ReadingHistory
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import java.util.Date

@Entity(tableName = "local_library")
data class LocalLibraryEntity(
    @PrimaryKey val mangaId: String,
    val title: String,
    val coverUrl: String,
    val status: String,
    val year: Long?,
    val genresCsv: String,
    val addedAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toLibraryEntry(): LibraryEntry = LibraryEntry(
        id = mangaId,
        userId = "local",
        mangaId = mangaId,
        title = title,
        coverUrl = coverUrl,
        status = status,
        year = year,
        genres = genresCsv.split("|").filter { it.isNotBlank() },
        addedAt = Timestamp(Date(addedAtMillis)),
        updatedAt = Timestamp(Date(updatedAtMillis))
    )
}

@Entity(tableName = "local_history")
data class LocalHistoryEntity(
    @PrimaryKey val mangaId: String,
    val title: String,
    val coverUrl: String,
    val lastChapterId: String,
    val lastChapterNumber: String,
    val lastChapterTitle: String,
    val lastPageIndex: Long,
    val totalPages: Long,
    val readChapterIdsCsv: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toReadingHistory(): ReadingHistory = ReadingHistory(
        id = mangaId,
        userId = "local",
        mangaId = mangaId,
        title = title,
        coverUrl = coverUrl,
        lastChapterId = lastChapterId,
        lastChapterNumber = lastChapterNumber,
        lastChapterTitle = lastChapterTitle,
        lastPageIndex = lastPageIndex,
        totalPages = totalPages,
        readChapterIds = readChapterIdsCsv.split("|").filter { it.isNotBlank() },
        createdAt = Timestamp(Date(createdAtMillis)),
        updatedAt = Timestamp(Date(updatedAtMillis))
    )
}

@Dao
interface LocalMangaDao {
    @Query("SELECT * FROM local_library ORDER BY addedAtMillis DESC")
    fun observeLibrary(): Flow<List<LocalLibraryEntity>>

    @Query("SELECT * FROM local_library WHERE mangaId = :mangaId LIMIT 1")
    suspend fun getLibraryItem(mangaId: String): LocalLibraryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLibrary(entry: LocalLibraryEntity)

    @Query("DELETE FROM local_library WHERE mangaId = :mangaId")
    suspend fun deleteLibrary(mangaId: String)

    @Query("SELECT * FROM local_history ORDER BY updatedAtMillis DESC")
    fun observeHistory(): Flow<List<LocalHistoryEntity>>

    @Query("SELECT * FROM local_history WHERE mangaId = :mangaId LIMIT 1")
    suspend fun getHistoryItem(mangaId: String): LocalHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(entry: LocalHistoryEntity)

    @Query("DELETE FROM local_history WHERE mangaId = :mangaId")
    suspend fun deleteHistory(mangaId: String)
}

@Database(
    entities = [LocalLibraryEntity::class, LocalHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class LocalMangaDatabase : RoomDatabase() {
    abstract fun localMangaDao(): LocalMangaDao

    companion object {
        @Volatile
        private var instance: LocalMangaDatabase? = null

        fun getInstance(context: Context): LocalMangaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LocalMangaDatabase::class.java,
                    "komiknusa_local.db"
                ).build().also { instance = it }
            }
        }
    }
}
