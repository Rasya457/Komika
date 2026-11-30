package com.example.data.repository

import com.example.data.model.ChapterItem
import com.example.data.model.ChapterPages
import com.example.data.model.GenreMatchMode
import com.example.data.model.GenreTranslations
import com.example.data.model.MangaGenre
import com.example.data.model.MangaItem
import com.example.data.model.MangaPageResult
import com.example.data.model.MangaSortOption
import com.example.data.model.MangaStatus
import com.example.data.model.StatusFilter
import com.example.data.remote.ChapterDataDto
import com.example.data.remote.MangaDataDto
import com.example.data.remote.MangaDexApi
import com.example.data.remote.MangaDexNetwork
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class MangaRepository(
    private val api: MangaDexApi = MangaDexNetwork.api
) {
    private val genreMutex = Mutex()
    private var cachedGenres: List<MangaGenre>? = null

    suspend fun getGenres(): List<MangaGenre> {
        cachedGenres?.let { return it }
        return genreMutex.withLock {
            cachedGenres?.let { return@withLock it }
            val response = api.getTags()
            val mapped = response.data.mapNotNull { dto ->
                val englishName = dto.attributes?.name?.get("en") ?: return@mapNotNull null
                val group = dto.attributes.group ?: "genre"
                if (group != "genre" && group != "theme" && group != "format") return@mapNotNull null
                MangaGenre(
                    id = dto.id,
                    englishName = englishName,
                    indonesianName = GenreTranslations.toIndonesian(englishName),
                    group = group
                )
            }.sortedWith(
                compareBy<MangaGenre> {
                    when (it.group) {
                        "genre" -> 0
                        "theme" -> 1
                        else -> 2
                    }
                }.thenBy { it.indonesianName }
            )
            cachedGenres = mapped
            mapped
        }
    }

    suspend fun getPopularIndonesianManga(limit: Int = 16): List<MangaItem> {
        val response = api.searchManga(
            limit = limit,
            offset = 0,
            order = MangaSortOption.POPULAR.queryOrder
        )
        return response.data.map { it.toDomain() }
    }

    suspend fun getLatestIndonesianManga(limit: Int = 18): List<MangaItem> {
        val response = api.searchManga(
            limit = limit,
            offset = 0,
            order = MangaSortOption.LATEST.queryOrder
        )
        return response.data.map { it.toDomain() }
    }

    suspend fun searchManga(
        query: String,
        statusFilter: StatusFilter,
        genreIds: Set<String>,
        genreMatchMode: GenreMatchMode,
        sortOption: MangaSortOption,
        offset: Int = 0,
        limit: Int = 24
    ): MangaPageResult {
        val trimmedQuery = query.trim().takeIf { it.isNotEmpty() }
        val statuses = statusFilter.apiValue?.let { listOf(it) }
        val tags = genreIds.toList().takeIf { it.isNotEmpty() }
        val mode = if (tags != null && tags.size > 1) genreMatchMode.apiValue else null

        val response = api.searchManga(
            limit = limit,
            offset = offset,
            title = trimmedQuery,
            status = statuses,
            includedTags = tags,
            includedTagsMode = mode,
            order = sortOption.queryOrder
        )
        return MangaPageResult(
            items = response.data.map { it.toDomain() },
            total = response.total,
            offset = response.offset,
            limit = response.limit
        )
    }

    suspend fun getMangaDetail(mangaId: String): MangaItem {
        val response = api.getMangaDetail(mangaId)
        val data = response.data ?: error("Data manga tidak ditemukan.")
        return data.toDomain()
    }

    suspend fun getIndonesianChapters(
        mangaId: String,
        descending: Boolean = true
    ): List<ChapterItem> {
        val order = if (descending) "desc" else "asc"
        val response = api.getMangaChapters(
            mangaId = mangaId,
            translatedLanguage = listOf("id"),
            orderChapter = order,
            limit = 100,
            offset = 0
        )
        return response.data
            .filter { dto ->
                val attrs = dto.attributes
                attrs != null && attrs.externalUrl.isNullOrBlank() && attrs.pages > 0
            }
            .map { it.toDomain() }
    }

    suspend fun getChapterPages(chapterId: String): ChapterPages {
        val response = api.getAtHomeServer(chapterId)
        val chapter = response.chapter ?: error("Halaman chapter tidak tersedia.")
        val baseUrl = response.baseUrl.trimEnd('/')
        val hash = chapter.hash
        val hdUrls = chapter.data.map { file -> "$baseUrl/data/$hash/$file" }
        val dataSaverUrls = chapter.dataSaver.map { file -> "$baseUrl/data-saver/$hash/$file" }
        return ChapterPages(
            chapterId = chapterId,
            hdUrls = hdUrls,
            dataSaverUrls = dataSaverUrls.ifEmpty { hdUrls }
        )
    }

    private fun MangaDataDto.toDomain(): MangaItem {
        val attrs = attributes
        val titleMap = attrs?.title.orEmpty()
        val altTitles = attrs?.altTitles.orEmpty()

        val indonesianAlt = altTitles.firstNotNullOfOrNull { it["id"] }
        val primaryTitle = titleMap["id"]
            ?: titleMap["en"]
            ?: titleMap["ja-ro"]
            ?: titleMap.values.firstOrNull()
            ?: indonesianAlt
            ?: "Tanpa Judul"

        val secondaryTitle = indonesianAlt?.takeIf { it != primaryTitle }
            ?: altTitles.firstNotNullOfOrNull { it["en"] ?: it["ja-ro"] }?.takeIf { it != primaryTitle }

        val descMap = attrs?.description.orEmpty()
        val description = descMap["id"]?.takeIf { it.isNotBlank() }
            ?: descMap["en"]?.takeIf { it.isNotBlank() }
            ?: descMap.values.firstOrNull { it.isNotBlank() }
            ?: ""

        val coverFileName = relationships
            .firstOrNull { it.type == "cover_art" }
            ?.attributes?.get("fileName") as? String

        val coverThumbUrl = if (!coverFileName.isNullOrBlank()) {
            "https://uploads.mangadex.org/covers/$id/$coverFileName.512.jpg"
        } else ""

        val coverFullUrl = if (!coverFileName.isNullOrBlank()) {
            "https://uploads.mangadex.org/covers/$id/$coverFileName"
        } else ""

        val authorName = relationships
            .firstOrNull { it.type == "author" }
            ?.attributes?.get("name") as? String ?: ""

        val artistName = relationships
            .firstOrNull { it.type == "artist" }
            ?.attributes?.get("name") as? String ?: authorName

        val genres = attrs?.tags.orEmpty().mapNotNull { tag ->
            val en = tag.attributes?.name?.get("en") ?: return@mapNotNull null
            MangaGenre(
                id = tag.id,
                englishName = en,
                indonesianName = GenreTranslations.toIndonesian(en),
                group = tag.attributes.group ?: "genre"
            )
        }

        return MangaItem(
            id = id,
            title = primaryTitle,
            altTitle = secondaryTitle,
            description = description,
            coverUrl = coverThumbUrl,
            coverFullUrl = coverFullUrl,
            status = MangaStatus.fromApiValue(attrs?.status),
            year = attrs?.year,
            authorName = authorName,
            artistName = artistName,
            genres = genres,
            contentRating = attrs?.contentRating ?: "safe",
            lastChapter = attrs?.lastChapter?.takeIf { it.isNotBlank() }
        )
    }

    private fun ChapterDataDto.toDomain(): ChapterItem {
        val attrs = attributes
        val groupName = relationships
            .firstOrNull { it.type == "scanlation_group" }
            ?.attributes?.get("name") as? String ?: "Tim Terjemahan ID"
        val rawDate = attrs?.publishAt.orEmpty()
        val shortDate = if (rawDate.length >= 10) rawDate.substring(0, 10) else rawDate

        return ChapterItem(
            id = id,
            chapterNumber = attrs?.chapter?.takeIf { it.isNotBlank() } ?: "0",
            volume = attrs?.volume?.takeIf { it.isNotBlank() },
            title = attrs?.title.orEmpty().trim(),
            scanlationGroup = groupName,
            pagesCount = attrs?.pages ?: 0,
            publishedAt = shortDate,
            translatedLanguage = attrs?.translatedLanguage ?: "id"
        )
    }
}
