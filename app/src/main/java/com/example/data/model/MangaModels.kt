package com.example.data.model

enum class MangaStatus(val apiValue: String, val labelId: String) {
    ONGOING("ongoing", "On-Going"),
    COMPLETED("completed", "Tamat"),
    HIATUS("hiatus", "Hiatus"),
    CANCELLED("cancelled", "Dibatalkan"),
    UNKNOWN("unknown", "Lainnya");

    companion object {
        fun fromApiValue(raw: String?): MangaStatus {
            val normalized = raw?.lowercase() ?: return UNKNOWN
            return entries.firstOrNull { it.apiValue == normalized } ?: UNKNOWN
        }
    }
}

enum class StatusFilter(val apiValue: String?, val labelId: String) {
    ALL(null, "Semua"),
    ONGOING("ongoing", "On-Going"),
    COMPLETED("completed", "Tamat"),
    HIATUS("hiatus", "Hiatus")
}

enum class MangaSortOption(val labelId: String, val queryOrder: Map<String, String>) {
    POPULAR("Terpopuler", mapOf("order[followedCount]" to "desc")),
    LATEST("Terbaru Diperbarui", mapOf("order[latestUploadedChapter]" to "desc")),
    RATING("Rating Tertinggi", mapOf("order[rating]" to "desc")),
    TITLE_ASC("Judul A–Z", mapOf("order[title]" to "asc"))
}

enum class GenreMatchMode(val apiValue: String, val labelId: String) {
    AND("AND", "Semua Genre (DAN)"),
    OR("OR", "Salah Satu (ATAU)")
}

enum class SearchViewMode {
    GRID,
    LIST
}

enum class ReaderMode(val labelId: String) {
    VERTICAL_WEBTOON("Gulir Vertikal (Webtoon)"),
    PAGED_RTL("Geser Kanan ke Kiri (Manga)"),
    PAGED_LTR("Geser Kiri ke Kanan")
}

data class MangaGenre(
    val id: String,
    val englishName: String,
    val indonesianName: String,
    val group: String
)

data class MangaItem(
    val id: String,
    val title: String,
    val altTitle: String?,
    val description: String,
    val coverUrl: String,
    val coverFullUrl: String,
    val status: MangaStatus,
    val year: Int?,
    val authorName: String,
    val artistName: String,
    val genres: List<MangaGenre>,
    val contentRating: String,
    val lastChapter: String?
)

data class MangaPageResult(
    val items: List<MangaItem>,
    val total: Int,
    val offset: Int,
    val limit: Int
) {
    val hasMore: Boolean get() = offset + items.size < total
}

data class ChapterItem(
    val id: String,
    val chapterNumber: String,
    val volume: String?,
    val title: String,
    val scanlationGroup: String,
    val pagesCount: Int,
    val publishedAt: String,
    val translatedLanguage: String
) {
    val displayLabel: String
        get() = buildString {
            append("Chapter ")
            append(chapterNumber.ifBlank { "Oneshot" })
            if (title.isNotBlank()) {
                append(" — ")
                append(title)
            }
        }
}

data class ChapterPages(
    val chapterId: String,
    val hdUrls: List<String>,
    val dataSaverUrls: List<String>
)

object GenreTranslations {
    private val map = mapOf(
        "Action" to "Aksi",
        "Adventure" to "Petualangan",
        "Boys' Love" to "Boys' Love",
        "Comedy" to "Komedi",
        "Crime" to "Kriminal",
        "Drama" to "Drama",
        "Fantasy" to "Fantasi",
        "Girls' Love" to "Girls' Love",
        "Historical" to "Sejarah",
        "Horror" to "Horor",
        "Isekai" to "Isekai",
        "Magical Girls" to "Gadis Sihir",
        "Mecha" to "Mecha",
        "Medical" to "Medis",
        "Mystery" to "Misteri",
        "Philosophical" to "Filosofis",
        "Psychological" to "Psikologis",
        "Romance" to "Romansa",
        "Sci-Fi" to "Fiksi Ilmiah",
        "Slice of Life" to "Keseharian",
        "Sports" to "Olahraga",
        "Superhero" to "Pahlawan Super",
        "Thriller" to "Thriller",
        "Tragedy" to "Tragedi",
        "Wuxia" to "Wuxia",
        "Aliens" to "Alien",
        "Animals" to "Hewan",
        "Cooking" to "Kuliner",
        "Crossdressing" to "Crossdressing",
        "Delinquents" to "Kenakalan Remaja",
        "Demons" to "Iblis",
        "Genderswap" to "Tukar Gender",
        "Ghosts" to "Hantu",
        "Gyaru" to "Gyaru",
        "Harem" to "Harem",
        "Mafia" to "Mafia",
        "Magic" to "Sihir",
        "Martial Arts" to "Bela Diri",
        "Military" to "Militer",
        "Monster Girls" to "Gadis Monster",
        "Monsters" to "Monster",
        "Music" to "Musik",
        "Ninja" to "Ninja",
        "Office Workers" to "Pekerja Kantoran",
        "Police" to "Polisi",
        "Post-Apocalyptic" to "Pasca-Apokaliptik",
        "Reincarnation" to "Reinkarnasi",
        "Reverse Harem" to "Reverse Harem",
        "Samurai" to "Samurai",
        "School Life" to "Kehidupan Sekolah",
        "Supernatural" to "Supranatural",
        "Survival" to "Bertahan Hidup",
        "Time Travel" to "Perjalanan Waktu",
        "Traditional Games" to "Permainan Tradisional",
        "Vampires" to "Vampir",
        "Video Games" to "Gim Video",
        "Villainess" to "Villainess",
        "Virtual Reality" to "Realitas Virtual",
        "Zombies" to "Zombi",
        "Long Strip" to "Webtoon / Gulir Panjang",
        "Full Color" to "Berwarna Penuh",
        "Oneshot" to "Oneshot",
        "Adaptation" to "Adaptasi",
        "Award Winning" to "Pemenang Penghargaan"
    )

    fun toIndonesian(englishName: String): String = map[englishName] ?: englishName
}
