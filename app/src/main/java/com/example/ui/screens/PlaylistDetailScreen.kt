package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Playlist
import com.example.data.model.Track
import com.example.data.model.UiState
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackRow
import com.example.ui.theme.CoralSignal
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.MistText
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SurfaceElevated2
import com.example.ui.theme.TealDownloaded
import com.example.ui.theme.TertiaryText

@Composable
fun PlaylistDetailScreen(
    playlistId: String,
    customPlaylist: Playlist?,
    tracksState: UiState<List<Track>>,
    likedIds: Set<String>,
    downloadedIds: Set<String>,
    downloadProgress: Map<String, Float>,
    currentTrackId: String?,
    isPlaying: Boolean,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayShuffled: (List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onDownloadClick: (Track) -> Unit,
    onMoreClick: (Track, Boolean) -> Unit,
    onRenamePlaylist: (name: String, description: String) -> Unit,
    onDeletePlaylist: () -> Unit,
) {
    val isLikedCollection = playlistId == ROUTE_ID_LIKED
    val isDownloadedCollection = playlistId == ROUTE_ID_DOWNLOADED
    val isCustomPlaylist = !isLikedCollection && !isDownloadedCollection

    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val title = when {
        isLikedCollection -> stringResource(R.string.liked_songs_title)
        isDownloadedCollection -> stringResource(R.string.downloaded_songs_title)
        else -> customPlaylist?.name ?: "Playlista"
    }
    val description = when {
        isLikedCollection -> "Wszystkie utwory oznaczone sercem, zsynchronizowane z Twoim kontem."
        isDownloadedCollection -> "Utwory zapisane w pamięci urządzenia — działają bez internetu."
        else -> customPlaylist?.description.orEmpty()
    }
    val coverKey = when {
        isLikedCollection -> "liked"
        isDownloadedCollection -> "downloaded"
        else -> customPlaylist?.coverKey ?: "default"
    }
    val headerTint = when {
        isLikedCollection -> Color(0xFF5D2118)
        isDownloadedCollection -> Color(0xFF0E3E37)
        else -> Color(0xFF28223A)
    }

    val tracks = (tracksState as? UiState.Success)?.data.orEmpty()
    val bottomPadding = if (hasMiniPlayer) 96.dp else 24.dp

    if (showRenameDialog && customPlaylist != null) {
        CreatePlaylistDialog(
            initialName = customPlaylist.name,
            initialDescription = customPlaylist.description,
            isRename = true,
            onDismiss = { showRenameDialog = false },
            onConfirm = { newName, newDesc ->
                onRenamePlaylist(newName, newDesc)
                showRenameDialog = false
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = SurfaceElevated2,
            title = { Text("Usunąć playlistę?", color = MistText) },
            text = { Text("Playlista „$title” i jej lista utworów zostaną trwale usunięte.", color = SecondaryText) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeletePlaylist()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = MistText),
                ) {
                    Text(stringResource(R.string.action_delete_playlist))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.action_cancel), color = SecondaryText)
                }
            },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(bottom = bottomPadding),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(headerTint, ObsidianVoid),
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("playlist_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = MistText)
                    }
                    if (isCustomPlaylist && customPlaylist != null) {
                        Row {
                            IconButton(onClick = { showRenameDialog = true }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edytuj playlistę", tint = MistText)
                            }
                            IconButton(onClick = { showDeleteConfirm = true }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_delete_playlist), tint = CrimsonError)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    TrackArtwork(
                        artworkUrl = coverKey.takeIf { it.startsWith("https://") },
                        coverKey = coverKey,
                        size = 188.dp,
                        cornerRadius = 18.dp,
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MistText,
                )
                if (description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${tracks.size} utworów" + if (isDownloadedCollection) " • Offline" else "",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isDownloadedCollection) TealDownloaded else SecondaryText,
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                ) {
                    IconButton(
                        onClick = { if (tracks.isNotEmpty()) onPlayShuffled(tracks) },
                        enabled = tracks.isNotEmpty(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = stringResource(R.string.action_shuffle),
                            tint = if (tracks.isNotEmpty()) CoralSignal else TertiaryText,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledIconButton(
                        onClick = { if (tracks.isNotEmpty()) onPlayTrack(tracks.first(), tracks) },
                        enabled = tracks.isNotEmpty(),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = CoralSignal,
                            contentColor = ObsidianVoid,
                        ),
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("playlist_play_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.action_play), modifier = Modifier.size(32.dp))
                    }
                }
            }
        }

        when (tracksState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(36.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = CoralSignal, strokeWidth = 3.dp)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Text(
                        text = tracksState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }

            is UiState.Success -> {
                if (tracks.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = TertiaryText, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Ta lista jest jeszcze pusta",
                                style = MaterialTheme.typography.titleMedium,
                                color = MistText,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Wyszukaj utwory w zakładce Szukaj lub na Głównej, aby je tutaj dodać.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SecondaryText,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    items(tracks, key = { "${playlistId}_${it.trackId}" }) { track ->
                        TrackRow(
                            track = track,
                            isCurrent = currentTrackId == track.trackId,
                            isPlaying = isPlaying && currentTrackId == track.trackId,
                            isLiked = likedIds.contains(track.safeId),
                            isDownloaded = downloadedIds.contains(track.trackId),
                            downloadProgress = downloadProgress[track.trackId],
                            onPlay = { onPlayTrack(track, tracks) },
                            onToggleLike = { onToggleLike(track) },
                            onDownloadClick = { onDownloadClick(track) },
                            onMoreClick = { onMoreClick(track, isCustomPlaylist) },
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                    }
                }
            }
        }
    }
}
