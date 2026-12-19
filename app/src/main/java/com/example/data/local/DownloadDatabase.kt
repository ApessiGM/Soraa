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
import com.example.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

@Entity(tableName = "downloaded_tracks")
data class DownloadEntity(
    @PrimaryKey val trackId: String,
    val title: String,
    val artist: String,
    val genre: String,
    val durationSec: Int,
    val artworkUrl: String,
    val streamUrl: String,
    val localFilePath: String,
    val fileSizeBytes: Long,
    val downloadedAt: Long = System.currentTimeMillis(),
) {
    fun toTrack(): Track = Track(
        trackId = trackId,
        title = title,
        artist = artist,
        genre = genre,
        durationSec = durationSec,
        artworkUrl = artworkUrl,
        streamUrl = streamUrl,
        allowDownload = true,
        localFilePath = localFilePath,
    )
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloaded_tracks ORDER BY downloadedAt DESC")
    fun observeAllDownloads(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloaded_tracks WHERE trackId = :trackId LIMIT 1")
    suspend fun getDownloadById(trackId: String): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDownload(entity: DownloadEntity)

    @Query("DELETE FROM downloaded_tracks WHERE trackId = :trackId")
    suspend fun deleteDownload(trackId: String)
}

@Database(entities = [DownloadEntity::class], version = 1, exportSchema = false)
abstract class SonoraDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao

    companion object {
        @Volatile
        private var INSTANCE: SonoraDatabase? = null

        fun getInstance(context: Context): SonoraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SonoraDatabase::class.java,
                    "sonora_offline_cache.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class DownloadRepository(
    context: Context,
    private val okHttpClient: OkHttpClient,
) {
    private val dao = SonoraDatabase.getInstance(context).downloadDao()
    private val downloadsDir: File = File(context.applicationContext.filesDir, "downloads").apply {
        if (!exists()) mkdirs()
    }

    val downloadedTracks: Flow<List<DownloadEntity>> = dao.observeAllDownloads()

    suspend fun getLocalPathIfExists(trackId: String): String? = withContext(Dispatchers.IO) {
        val record = dao.getDownloadById(trackId) ?: return@withContext null
        val file = File(record.localFilePath)
        if (file.exists() && file.length() > 0L) file.absolutePath else null
    }

    suspend fun downloadTrack(
        track: Track,
        onProgress: (Float) -> Unit,
    ): Result<DownloadEntity> = withContext(Dispatchers.IO) {
        val safeName = track.safeId
        val targetFile = File(downloadsDir, "$safeName.mp3")
        val tempFile = File(downloadsDir, "$safeName.mp3.part")
        try {
            val request = Request.Builder()
                .url(track.streamUrl)
                .header("Accept", "audio/*")
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Błąd pobierania (HTTP ${response.code})")
                    )
                }
                val body = response.body
                    ?: return@withContext Result.failure(IllegalStateException("Pusta odpowiedź serwera"))

                val contentLength = body.contentLength()
                var bytesReadTotal = 0L
                val buffer = ByteArray(8 * 1024)

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            bytesReadTotal += read
                            if (contentLength > 0L) {
                                onProgress((bytesReadTotal.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (tempFile.length() == 0L) {
                tempFile.delete()
                return@withContext Result.failure(IllegalStateException("Pobrany plik audio jest pusty"))
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            val entity = DownloadEntity(
                trackId = track.trackId,
                title = track.title,
                artist = track.artist,
                genre = track.genre,
                durationSec = track.durationSec,
                artworkUrl = track.artworkUrl,
                streamUrl = track.streamUrl,
                localFilePath = targetFile.absolutePath,
                fileSizeBytes = targetFile.length(),
                downloadedAt = System.currentTimeMillis(),
            )
            dao.insertDownload(entity)
            onProgress(1f)
            Result.success(entity)
        } catch (e: Exception) {
            if (tempFile.exists()) tempFile.delete()
            Result.failure(e)
        }
    }

    suspend fun removeDownload(trackId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = dao.getDownloadById(trackId)
            if (existing != null) {
                val file = File(existing.localFilePath)
                if (file.exists()) file.delete()
            }
            dao.deleteDownload(trackId)
        }
    }
}
