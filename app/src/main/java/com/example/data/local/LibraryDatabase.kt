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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "playlists")
data class LocalPlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val coverKey: String,
    val trackCount: Long = 0,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "playlist_tracks", primaryKeys = ["playlistId", "trackId"])
data class LocalPlaylistTrackEntity(
    val playlistId: String,
    val trackId: String,
    val title: String,
    val artist: String,
    val genre: String,
    val durationSec: Long,
    val artworkUrl: String,
    val streamUrl: String,
    val allowDownload: Boolean,
    val createdAt: Long,
)

@Entity(tableName = "liked_tracks")
data class LocalLikedTrackEntity(
    @PrimaryKey val trackId: String,
    val title: String,
    val artist: String,
    val genre: String,
    val durationSec: Long,
    val artworkUrl: String,
    val streamUrl: String,
    val allowDownload: Boolean,
    val createdAt: Long,
)

@Dao
interface LocalLibraryDao {
    @Query("SELECT * FROM playlists ORDER BY updatedAt DESC")
    fun observePlaylists(): Flow<List<LocalPlaylistEntity>>

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY createdAt DESC")
    fun observePlaylistTracks(playlistId: String): Flow<List<LocalPlaylistTrackEntity>>

    @Query("SELECT * FROM liked_tracks ORDER BY createdAt DESC")
    fun observeLikedTracks(): Flow<List<LocalLikedTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: LocalPlaylistEntity)

    @Query("UPDATE playlists SET name = :name, description = :description, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updatePlaylist(id: String, name: String, description: String, updatedAt: Long): Int

    @Query("SELECT COUNT(*) FROM playlists WHERE id = :id")
    suspend fun playlistExists(id: String): Long

    @Query("SELECT COUNT(*) FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun countPlaylistTracks(playlistId: String): Long

    @Query("UPDATE playlists SET trackCount = :trackCount, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updatePlaylistTrackCount(id: String, trackCount: Long, updatedAt: Long)

    @Query("UPDATE playlists SET coverKey = :coverKey WHERE id = :id")
    suspend fun updatePlaylistCover(id: String, coverKey: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: String): Int

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun deletePlaylistTracks(playlistId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistTrack(track: LocalPlaylistTrackEntity)

    @Query("SELECT EXISTS(SELECT 1 FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId)")
    suspend fun hasPlaylistTrack(playlistId: String, trackId: String): Boolean

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun deletePlaylistTrack(playlistId: String, trackId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLikedTrack(track: LocalLikedTrackEntity)

    @Query("SELECT EXISTS(SELECT 1 FROM liked_tracks WHERE trackId = :trackId)")
    suspend fun hasLikedTrack(trackId: String): Boolean

    @Query("DELETE FROM liked_tracks WHERE trackId = :trackId")
    suspend fun deleteLikedTrack(trackId: String)
}

@Database(
    entities = [
        LocalPlaylistEntity::class,
        LocalPlaylistTrackEntity::class,
        LocalLikedTrackEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class LibraryDatabase : RoomDatabase() {
    abstract fun libraryDao(): LocalLibraryDao

    companion object {
        @Volatile
        private var instance: LibraryDatabase? = null

        fun getInstance(context: Context): LibraryDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LibraryDatabase::class.java,
                    "sonora_library.db",
                ).build().also { instance = it }
            }
    }
}
