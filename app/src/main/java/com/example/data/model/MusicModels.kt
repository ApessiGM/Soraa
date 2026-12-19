package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class Track(
    val trackId: String = "",
    val title: String = "",
    val artist: String = "",
    val genre: String = "",
    val durationSec: Int = 0,
    val artworkUrl: String = "",
    val streamUrl: String = "",
    val allowDownload: Boolean = true,
    val playCount: Long = 0L,
    val localFilePath: String? = null,
) {
    val safeId: String
        get() = sanitizeFirestoreId(trackId)
}

@Keep
@IgnoreExtraProperties
data class Playlist(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val coverKey: String = "default",
    val trackCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlaylistTrackRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playlistId: String = "",
    val trackId: String = "",
    val title: String = "",
    val artist: String = "",
    val genre: String = "",
    val durationSec: Long = 0L,
    val artworkUrl: String = "",
    val streamUrl: String = "",
    val allowDownload: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun toTrack(): Track = Track(
        trackId = trackId,
        title = title,
        artist = artist,
        genre = genre,
        durationSec = durationSec.toInt(),
        artworkUrl = artworkUrl,
        streamUrl = streamUrl,
        allowDownload = allowDownload,
    )
}

@Keep
@IgnoreExtraProperties
data class LikedTrackRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val trackId: String = "",
    val title: String = "",
    val artist: String = "",
    val genre: String = "",
    val durationSec: Long = 0L,
    val artworkUrl: String = "",
    val streamUrl: String = "",
    val allowDownload: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun toTrack(): Track = Track(
        trackId = trackId,
        title = title,
        artist = artist,
        genre = genre,
        durationSec = durationSec.toInt(),
        artworkUrl = artworkUrl,
        streamUrl = streamUrl,
        allowDownload = allowDownload,
    )
}

data class GenreCategory(
    val id: String,
    val label: String,
    val query: String,
    val color: Color,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE,
}

enum class LibraryFilter {
    ALL,
    PLAYLISTS,
    DOWNLOADED,
    LIKED,
}

fun sanitizeFirestoreId(raw: String): String {
    val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    return if (cleaned.isBlank()) "track_unknown" else cleaned.take(120)
}

fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%d:%02d".format(mins, secs)
}

fun formatDurationMs(ms: Int): String = formatDuration(ms / 1000)

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb < 0.1) "<0.1 MB" else "%.1f MB".format(mb)
}
