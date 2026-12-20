package com.example.data.local

import android.content.Context
import androidx.room.withTransaction
import com.example.data.model.LikedTrackRecord
import com.example.data.model.Playlist
import com.example.data.model.PlaylistTrackRecord
import com.example.data.model.Track
import com.example.data.model.sanitizeId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class LocalLibraryRepository(context: Context) {
    private val database = LibraryDatabase.getInstance(context)
    private val dao = database.libraryDao()

    fun observePlaylists(uid: String): Flow<List<Playlist>> = dao.observePlaylists().map { playlists ->
        playlists.map { playlist ->
            Playlist(
                id = playlist.id,
                userId = uid,
                name = playlist.name,
                description = playlist.description,
                coverKey = playlist.coverKey,
                trackCount = playlist.trackCount,
                createdAt = playlist.createdAt,
                updatedAt = playlist.updatedAt,
            )
        }
    }

    fun observeLikedTracks(uid: String): Flow<List<LikedTrackRecord>> = dao.observeLikedTracks().map { tracks ->
        tracks.map { track ->
            LikedTrackRecord(
                id = track.trackId,
                userId = uid,
                trackId = track.trackId,
                title = track.title,
                artist = track.artist,
                genre = track.genre,
                durationSec = track.durationSec,
                artworkUrl = track.artworkUrl,
                streamUrl = track.streamUrl,
                allowDownload = track.allowDownload,
                createdAt = track.createdAt,
            )
        }
    }

    fun observePlaylistTracks(uid: String, playlistId: String): Flow<List<PlaylistTrackRecord>> =
        dao.observePlaylistTracks(playlistId).map { tracks ->
            tracks.map { track ->
                PlaylistTrackRecord(
                    id = track.trackId,
                    userId = uid,
                    playlistId = track.playlistId,
                    trackId = track.trackId,
                    title = track.title,
                    artist = track.artist,
                    genre = track.genre,
                    durationSec = track.durationSec,
                    artworkUrl = track.artworkUrl,
                    streamUrl = track.streamUrl,
                    allowDownload = track.allowDownload,
                    createdAt = track.createdAt,
                )
            }
        }

    suspend fun createPlaylist(
        name: String,
        description: String = "",
        coverKey: String = "default",
    ): Result<String> = try {
        val trimmedName = name.trim().take(80)
        require(trimmedName.isNotEmpty()) { "Nazwa playlisty nie może być pusta." }
        val id = UUID.randomUUID().toString()
        val timestamp = System.currentTimeMillis()
        dao.insertPlaylist(
            LocalPlaylistEntity(
                id = id,
                name = trimmedName,
                description = description.trim().take(300),
                coverKey = coverKey.take(500).ifBlank { "default" },
                createdAt = timestamp,
                updatedAt = timestamp,
            )
        )
        Result.success(id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun renamePlaylist(playlistId: String, name: String, description: String): Result<Unit> = try {
        val trimmedName = name.trim().take(80)
        require(trimmedName.isNotEmpty()) { "Nazwa playlisty nie może być pusta." }
        val updated = dao.updatePlaylist(
            id = playlistId,
            name = trimmedName,
            description = description.trim().take(300),
            updatedAt = System.currentTimeMillis(),
        )
        check(updated > 0) { "Nie znaleziono playlisty." }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> = try {
        database.withTransaction {
            dao.deletePlaylistTracks(playlistId)
            dao.deletePlaylist(playlistId)
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun addTrackToPlaylist(playlistId: String, track: Track): Result<Unit> = try {
        val trackId = sanitizeId(track.trackId)
        database.withTransaction {
            check(dao.playlistExists(playlistId) > 0L) { "Nie znaleziono playlisty." }
            if (!dao.hasPlaylistTrack(playlistId, trackId)) {
                dao.insertPlaylistTrack(track.toPlaylistEntity(playlistId, trackId))
                dao.updatePlaylistTrackCount(
                    id = playlistId,
                    trackCount = dao.countPlaylistTracks(playlistId),
                    updatedAt = System.currentTimeMillis(),
                )
                if (track.artworkUrl.startsWith("https://")) {
                    dao.updatePlaylistCover(playlistId, track.artworkUrl.take(500))
                }
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String): Result<Unit> = try {
        database.withTransaction {
            val deleted = dao.deletePlaylistTrack(playlistId, sanitizeId(trackId))
            if (deleted > 0) {
                dao.updatePlaylistTrackCount(
                    id = playlistId,
                    trackCount = dao.countPlaylistTracks(playlistId),
                    updatedAt = System.currentTimeMillis(),
                )
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun toggleLike(track: Track): Result<Boolean> = try {
        val trackId = sanitizeId(track.trackId)
        val liked = dao.hasLikedTrack(trackId)
        if (liked) {
            dao.deleteLikedTrack(trackId)
            Result.success(false)
        } else {
            dao.insertLikedTrack(track.toLikedEntity(trackId))
            Result.success(true)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun Track.toPlaylistEntity(playlistId: String, safeTrackId: String) = LocalPlaylistTrackEntity(
        playlistId = playlistId,
        trackId = safeTrackId,
        title = title.trim().take(200).ifBlank { "Bez tytułu" },
        artist = artist.trim().take(160).ifBlank { "Nieznany artysta" },
        genre = genre.trim().take(80),
        durationSec = durationSec.coerceIn(0, 86400).toLong(),
        artworkUrl = artworkUrl.take(1000),
        streamUrl = streamUrl.take(1000),
        allowDownload = allowDownload,
        createdAt = System.currentTimeMillis(),
    )

    private fun Track.toLikedEntity(safeTrackId: String) = LocalLikedTrackEntity(
        trackId = safeTrackId,
        title = title.trim().take(200).ifBlank { "Bez tytułu" },
        artist = artist.trim().take(160).ifBlank { "Nieznany artysta" },
        genre = genre.trim().take(80),
        durationSec = durationSec.coerceIn(0, 86400).toLong(),
        artworkUrl = artworkUrl.take(1000),
        streamUrl = streamUrl.take(1000),
        allowDownload = allowDownload,
        createdAt = System.currentTimeMillis(),
    )
}
