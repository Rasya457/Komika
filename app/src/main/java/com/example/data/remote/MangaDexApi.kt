package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap
import java.util.concurrent.TimeUnit

interface MangaDexApi {

    @GET("manga")
    suspend fun searchManga(
        @Query("limit") limit: Int = 24,
        @Query("offset") offset: Int = 0,
        @Query("title") title: String? = null,
        @Query("status[]") status: List<String>? = null,
        @Query("includedTags[]") includedTags: List<String>? = null,
        @Query("includedTagsMode") includedTagsMode: String? = null,
        @Query("availableTranslatedLanguage[]") availableTranslatedLanguage: List<String> = listOf("id"),
        @Query("contentRating[]") contentRating: List<String> = listOf("safe", "suggestive"),
        @Query("includes[]") includes: List<String> = listOf("cover_art", "author", "artist"),
        @Query("hasAvailableChapters") hasAvailableChapters: String = "true",
        @QueryMap order: Map<String, String> = mapOf("order[followedCount]" to "desc")
    ): MangaListResponseDto

    @GET("manga/{id}")
    suspend fun getMangaDetail(
        @Path("id") mangaId: String,
        @Query("includes[]") includes: List<String> = listOf("cover_art", "author", "artist")
    ): MangaSingleResponseDto

    @GET("manga/tag")
    suspend fun getTags(): TagListResponseDto

    @GET("manga/{id}/feed")
    suspend fun getMangaChapters(
        @Path("id") mangaId: String,
        @Query("translatedLanguage[]") translatedLanguage: List<String> = listOf("id"),
        @Query("includes[]") includes: List<String> = listOf("scanlation_group"),
        @Query("contentRating[]") contentRating: List<String> = listOf("safe", "suggestive"),
        @Query("order[chapter]") orderChapter: String = "desc",
        @Query("limit") limit: Int = 100,
        @Query("offset") offset: Int = 0
    ): ChapterFeedResponseDto

    @GET("at-home/server/{chapterId}")
    suspend fun getAtHomeServer(
        @Path("chapterId") chapterId: String
    ): AtHomeResponseDto
}

object MangaDexNetwork {
    private const val BASE_URL = "https://api.mangadex.org/"

    private val userAgentInterceptor = Interceptor { chain ->
        val request = chain.request().newBuilder()
            .header("User-Agent", "KomikNusa/1.0 (Android Manga Reader)")
            .header("Accept", "application/json")
            .build()
        chain.proceed(request)
    }

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(userAgentInterceptor)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    val api: MangaDexApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(MangaDexApi::class.java)
    }
}
