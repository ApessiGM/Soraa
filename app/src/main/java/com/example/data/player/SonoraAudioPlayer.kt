package com.example.data.player

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import com.example.data.local.DownloadRepository
import com.example.data.model.RepeatMode
import com.example.data.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlayerState(
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val errorMessage: String? = null,
    val isPlayingOffline: Boolean = false,
) {
    val currentTrack: Track?
        get() = queue.getOrNull(currentIndex)
}

class SonoraAudioPlayer(
    private val context: Context,
    private val downloadRepository: DownloadRepository,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    fun playTrack(track: Track, newQueue: List<Track> = listOf(track)) {
        val queue = if (newQueue.isEmpty()) listOf(track) else newQueue
        val index = queue.indexOfFirst { it.trackId == track.trackId }.takeIf { it >= 0 } ?: 0
        _state.update {
            it.copy(
                queue = queue,
                currentIndex = index,
                errorMessage = null,
            )
        }
        startPlayback(queue[index])
    }

    fun playQueueShuffled(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val shuffled = tracks.shuffled()
        _state.update { it.copy(shuffleEnabled = true) }
        playTrack(shuffled.first(), shuffled)
    }

    fun togglePlayPause() {
        val player = mediaPlayer
        val current = _state.value.currentTrack ?: return
        if (player == null) {
            startPlayback(current)
            return
        }
        try {
            if (player.isPlaying) {
                player.pause()
                stopProgressUpdates()
                _state.update { it.copy(isPlaying = false) }
            } else {
                player.start()
                startProgressUpdates()
                _state.update { it.copy(isPlaying = true) }
            }
        } catch (_: Exception) {
            startPlayback(current)
        }
    }

    fun seekTo(positionMs: Int) {
        val clamped = positionMs.coerceIn(0, _state.value.durationMs.coerceAtLeast(1))
        try {
            mediaPlayer?.seekTo(clamped)
            _state.update { it.copy(positionMs = clamped) }
        } catch (_: Exception) {
        }
    }

    fun next() {
        val s = _state.value
        if (s.queue.isEmpty()) return
        val nextIndex = when {
            s.shuffleEnabled && s.queue.size > 1 -> {
                var candidate = s.currentIndex
                while (candidate == s.currentIndex) {
                    candidate = s.queue.indices.random()
                }
                candidate
            }
            s.currentIndex + 1 < s.queue.size -> s.currentIndex + 1
            s.repeatMode == RepeatMode.ALL -> 0
            else -> {
                stopPlayback()
                return
            }
        }
        _state.update { it.copy(currentIndex = nextIndex, errorMessage = null) }
        startPlayback(s.queue[nextIndex])
    }

    fun previous() {
        val s = _state.value
        if (s.queue.isEmpty()) return
        if (s.positionMs > 3000) {
            seekTo(0)
            return
        }
        val prevIndex = when {
            s.currentIndex - 1 >= 0 -> s.currentIndex - 1
            s.repeatMode == RepeatMode.ALL -> s.queue.lastIndex
            else -> 0
        }
        _state.update { it.copy(currentIndex = prevIndex, errorMessage = null) }
        startPlayback(s.queue[prevIndex])
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _state.update {
            val next = when (it.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            it.copy(repeatMode = next)
        }
    }

    fun addToQueue(track: Track) {
        _state.update { current ->
            if (current.queue.any { it.trackId == track.trackId }) current
            else {
                val updated = current.queue + track
                current.copy(queue = updated)
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun startPlayback(track: Track) {
        releasePlayer()
        _state.update {
            it.copy(
                isBuffering = true,
                isPlaying = false,
                positionMs = 0,
                durationMs = (track.durationSec * 1000).coerceAtLeast(0),
                errorMessage = null,
                isPlayingOffline = false,
            )
        }

        scope.launch(Dispatchers.IO) {
            val localPath = track.localFilePath ?: downloadRepository.getLocalPathIfExists(track.trackId)
            val isOffline = localPath != null
            launch(Dispatchers.Main) {
                prepareAndPlay(track, localPath, isOffline)
            }
        }
    }

    private fun prepareAndPlay(track: Track, localPath: String?, isOffline: Boolean) {
        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                if (localPath != null) {
                    setDataSource(localPath)
                } else {
                    setDataSource(context.applicationContext, Uri.parse(track.streamUrl))
                }
                setOnPreparedListener { mp ->
                    val dur = mp.duration.takeIf { it > 0 } ?: (track.durationSec * 1000)
                    mp.start()
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = true,
                            durationMs = dur,
                            isPlayingOffline = isOffline,
                            errorMessage = null,
                        )
                    }
                    startProgressUpdates()
                }
                setOnCompletionListener {
                    val current = _state.value
                    if (current.repeatMode == RepeatMode.ONE) {
                        seekTo(0)
                        try {
                            start()
                        } catch (_: Exception) {
                        }
                    } else {
                        next()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    stopProgressUpdates()
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = false,
                            errorMessage = "Nie udało się odtworzyć utworu. Sprawdź połączenie z internetem.",
                        )
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = "Błąd odtwarzacza: ${e.localizedMessage ?: "nieznany"}",
                )
            }
        }
    }

    private fun stopPlayback() {
        stopProgressUpdates()
        try {
            mediaPlayer?.pause()
            mediaPlayer?.seekTo(0)
        } catch (_: Exception) {
        }
        _state.update { it.copy(isPlaying = false, positionMs = 0) }
    }

    private fun startProgressUpdates() {
        stopProgressUpdates()
        progressJob = scope.launch(Dispatchers.Main) {
            while (true) {
                val mp = mediaPlayer
                if (mp != null) {
                    try {
                        if (mp.isPlaying) {
                            _state.update { it.copy(positionMs = mp.currentPosition) }
                        }
                    } catch (_: Exception) {
                    }
                }
                delay(350L)
            }
        }
    }

    private fun stopProgressUpdates() {
        progressJob?.cancel()
        progressJob = null
    }

    fun releasePlayer() {
        stopProgressUpdates()
        try {
            mediaPlayer?.reset()
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }
}
