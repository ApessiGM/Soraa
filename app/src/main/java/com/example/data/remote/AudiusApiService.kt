package com.example.data.remote

import com.example.data.model.Track
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class AudiusTrackListResponse(
    val data: List<AudiusTrackDto> = emptyList(),
)

data class AudiusTrackDto(
    val id: String = "",
    val title: String = "",
    val genre: String? = null,
    val duration: Int = 0,
    @Json(name = "play_count") val playCount: Long = 0L,
    @Json(name = "is_downloadable") val isDownloadable: Boolean = false,
    @Json(name = "is_stream_gated") val isStreamGated: Boolean = false,
    val artwork: Map<String, String>? = null,
    val user: AudiusUserDto? = null,
) {
    fun toTrack(): Track? {
        if (id.isBlank() || title.isBlank() || isStreamGated) return null
        val art = artwork?.get("480x480")
            ?: artwork?.get("1000x1000")
            ?: artwork?.get("150x150")
            ?: ""
        return Track(
            trackId = id,
            title = title.trim().take(190),
            artist = (user?.name?.takeIf { it.isNotBlank() } ?: user?.handle ?: "Niezależny artysta")
                .trim()
                .take(150),
            genre = (genre ?: "").trim().take(75),
            durationSec = duration.coerceIn(0, 86400),
            artworkUrl = art.take(990),
            streamUrl = "https://api.audius.co/v1/tracks/$id/stream?app_name=Sonora",
            allowDownload = true,
            playCount = playCount,
        )
    }
}

data class AudiusUserDto(
    val id: String = "",
    val name: String? = null,
    val handle: String? = null,
)

interface AudiusApiService {
    @GET("v1/tracks/trending")
    suspend fun getTrendingTracks(
        @Query("genre") genre: String? = null,
        @Query("time") time: String = "week",
        @Query("limit") limit: Int = 20,
        @Query("app_name") appName: String = "Sonora",
    ): AudiusTrackListResponse

    @GET("v1/tracks/search")
    suspend fun searchTracks(
        @Query("query") query: String,
        @Query("limit") limit: Int = 25,
        @Query("app_name") appName: String = "Sonora",
    ): AudiusTrackListResponse
}

class MusicCatalogRepository {
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
        )
        .build()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val api: AudiusApiService = Retrofit.Builder()
        .baseUrl("https://api.audius.co/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(AudiusApiService::class.java)

    suspend fun getTrending(genre: String? = null, limit: Int = 20): Result<List<Track>> {
        return runCatching {
            api.getTrendingTracks(genre = genre, limit = limit)
                .data
                .mapNotNull { it.toTrack() }
        }
    }

    suspend fun search(query: String, limit: Int = 25): Result<List<Track>> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return Result.success(emptyList())
        return runCatching {
            api.searchTracks(query = trimmed, limit = limit)
                .data
                .mapNotNull { it.toTrack() }
        }
    }

    fun getOkHttpClient(): OkHttpClient = okHttpClient
}
