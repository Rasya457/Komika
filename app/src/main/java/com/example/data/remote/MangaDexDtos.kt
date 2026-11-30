package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MangaListResponseDto(
    val result: String? = null,
    val data: List<MangaDataDto> = emptyList(),
    val limit: Int = 0,
    val offset: Int = 0,
    val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class MangaSingleResponseDto(
    val result: String? = null,
    val data: MangaDataDto? = null
)

@JsonClass(generateAdapter = true)
data class MangaDataDto(
    val id: String = "",
    val type: String = "",
    val attributes: MangaAttributesDto? = null,
    val relationships: List<RelationshipDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MangaAttributesDto(
    val title: Map<String, String> = emptyMap(),
    val altTitles: List<Map<String, String>> = emptyList(),
    val description: Map<String, String> = emptyMap(),
    val status: String? = null,
    val year: Int? = null,
    val contentRating: String? = null,
    val lastChapter: String? = null,
    val tags: List<TagDataDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class RelationshipDto(
    val id: String = "",
    val type: String = "",
    val attributes: Map<String, Any?>? = null
)

@JsonClass(generateAdapter = true)
data class TagListResponseDto(
    val result: String? = null,
    val data: List<TagDataDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TagDataDto(
    val id: String = "",
    val type: String = "",
    val attributes: TagAttributesDto? = null
)

@JsonClass(generateAdapter = true)
data class TagAttributesDto(
    val name: Map<String, String> = emptyMap(),
    val group: String? = null
)

@JsonClass(generateAdapter = true)
data class ChapterFeedResponseDto(
    val result: String? = null,
    val data: List<ChapterDataDto> = emptyList(),
    val limit: Int = 0,
    val offset: Int = 0,
    val total: Int = 0
)

@JsonClass(generateAdapter = true)
data class ChapterDataDto(
    val id: String = "",
    val attributes: ChapterAttributesDto? = null,
    val relationships: List<RelationshipDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ChapterAttributesDto(
    val volume: String? = null,
    val chapter: String? = null,
    val title: String? = null,
    val translatedLanguage: String? = null,
    val externalUrl: String? = null,
    val publishAt: String? = null,
    val pages: Int = 0
)

@JsonClass(generateAdapter = true)
data class AtHomeResponseDto(
    val result: String? = null,
    val baseUrl: String = "",
    val chapter: AtHomeChapterDto? = null
)

@JsonClass(generateAdapter = true)
data class AtHomeChapterDto(
    val hash: String = "",
    val data: List<String> = emptyList(),
    @Json(name = "dataSaver") val dataSaver: List<String> = emptyList()
)
