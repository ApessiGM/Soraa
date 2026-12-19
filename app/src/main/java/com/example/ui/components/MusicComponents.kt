package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Playlist
import com.example.data.model.Track
import com.example.data.model.formatDuration
import com.example.data.player.PlayerState
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralSignal
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.MistText
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SubtleDivider
import com.example.ui.theme.SurfaceElevated1
import com.example.ui.theme.SurfaceElevated2
import com.example.ui.theme.SurfaceElevated3
import com.example.ui.theme.TealDownloaded
import com.example.ui.theme.TertiaryText

@Composable
fun TrackArtwork(
    artworkUrl: String?,
    coverKey: String = "default",
    size: Dp,
    cornerRadius: Dp = 10.dp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(SurfaceElevated3, SurfaceElevated2),
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        when {
            !artworkUrl.isNullOrBlank() && artworkUrl.startsWith("https://") -> {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = stringResource(R.string.cd_album_cover),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            coverKey == "focus" -> {
                Image(
                    painter = painterResource(R.drawable.img_playlist_focus_1797712349870),
                    contentDescription = stringResource(R.string.cd_album_cover),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            coverKey == "workout" -> {
                Image(
                    painter = painterResource(R.drawable.img_playlist_workout_1797712346973),
                    contentDescription = stringResource(R.string.cd_album_cover),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            coverKey == "hero" -> {
                Image(
                    painter = painterResource(R.drawable.img_hero_nightdrive_1797712348563),
                    contentDescription = stringResource(R.string.cd_album_cover),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            coverKey == "liked" -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(CoralSignal, AmberGold))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = ObsidianVoid,
                        modifier = Modifier.size(size * 0.45f),
                    )
                }
            }
            coverKey == "downloaded" -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF0E7A65), TealDownloaded))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DownloadDone,
                        contentDescription = null,
                        tint = ObsidianVoid,
                        modifier = Modifier.size(size * 0.45f),
                    )
                }
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(SurfaceElevated3, Color(0xFF2B2228)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = CoralSignal.copy(alpha = 0.85f),
                        modifier = Modifier.size(size * 0.44f),
                    )
                }
            }
        }
    }
}

@Composable
fun TrackRow(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isLiked: Boolean,
    isDownloaded: Boolean,
    downloadProgress: Float?,
    onPlay: () -> Unit,
    onToggleLike: () -> Unit,
    onDownloadClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isCurrent) SurfaceElevated2.copy(alpha = 0.72f) else Color.Transparent)
            .clickable(onClick = onPlay)
            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
            .testTag("track_row_${track.safeId}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(contentAlignment = Alignment.Center) {
            TrackArtwork(
                artworkUrl = track.artworkUrl,
                size = 52.dp,
                cornerRadius = 10.dp,
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianVoid.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = CoralSignal,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (isCurrent) CoralSignal else MistText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (isDownloaded) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = stringResource(R.string.action_downloaded),
                        tint = TealDownloaded,
                        modifier = Modifier.size(13.dp),
                    )
                }
                Text(
                    text = buildString {
                        append(track.artist)
                        if (track.durationSec > 0) {
                            append(" • ")
                            append(formatDuration(track.durationSec))
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        IconButton(
            onClick = onDownloadClick,
            modifier = Modifier.testTag("download_track_${track.safeId}"),
        ) {
            when {
                downloadProgress != null -> {
                    CircularProgressIndicator(
                        progress = { downloadProgress.coerceIn(0.05f, 1f) },
                        color = TealDownloaded,
                        trackColor = SurfaceElevated3,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp),
                    )
                }
                isDownloaded -> {
                    Icon(
                        imageVector = Icons.Rounded.DownloadDone,
                        contentDescription = stringResource(R.string.action_downloaded),
                        tint = TealDownloaded,
                        modifier = Modifier.size(20.dp),
                    )
                }
                else -> {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = stringResource(R.string.cd_download),
                        tint = SecondaryText,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        IconButton(onClick = onToggleLike) {
            Icon(
                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = stringResource(R.string.cd_like),
                tint = if (isLiked) CoralSignal else SecondaryText,
                modifier = Modifier.size(20.dp),
            )
        }

        IconButton(onClick = onMoreClick) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.cd_more_options),
                tint = SecondaryText,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun TrackCardHorizontal(
    track: Track,
    isCurrent: Boolean,
    isDownloaded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(152.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
        ) {
            TrackArtwork(
                artworkUrl = track.artworkUrl,
                size = 144.dp,
                cornerRadius = 14.dp,
                modifier = Modifier.fillMaxSize(),
            )
            if (isDownloaded) {
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.78f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DownloadDone,
                        contentDescription = null,
                        tint = TealDownloaded,
                        modifier = Modifier
                            .padding(5.dp)
                            .size(14.dp),
                    )
                }
            }
            if (isCurrent) {
                Surface(
                    color = CoralSignal,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = ObsidianVoid,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(16.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleSmall,
            color = if (isCurrent) CoralSignal else MistText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = track.artist,
            style = MaterialTheme.typography.bodyMedium,
            color = SecondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun QuickAccessTile(
    title: String,
    artworkUrl: String?,
    coverKey: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        color = SurfaceElevated2,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.height(58.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize(),
        ) {
            TrackArtwork(
                artworkUrl = artworkUrl,
                coverKey = coverKey,
                size = 58.dp,
                cornerRadius = 0.dp,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MistText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp),
            )
        }
    }
}

@Composable
fun MiniPlayerBar(
    playerState: PlayerState,
    isLiked: Boolean,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleLike: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = playerState.currentTrack ?: return
    val progress = if (playerState.durationMs > 0) {
        (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        color = SurfaceElevated2,
        tonalElevation = 8.dp,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .clickable(onClick = onExpand)
            .testTag("mini_player_bar"),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, top = 8.dp, bottom = 6.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrackArtwork(
                    artworkUrl = track.artworkUrl,
                    size = 44.dp,
                    cornerRadius = 8.dp,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MistText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (playerState.isPlayingOffline) {
                            Text(
                                text = "OFFLINE",
                                style = MaterialTheme.typography.labelSmall,
                                color = TealDownloaded,
                            )
                        }
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(onClick = onToggleLike) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = stringResource(R.string.cd_like),
                        tint = if (isLiked) CoralSignal else MistText,
                        modifier = Modifier.size(22.dp),
                    )
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_player_play_pause"),
                ) {
                    if (playerState.isBuffering) {
                        CircularProgressIndicator(
                            color = CoralSignal,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp),
                        )
                    } else {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = MistText,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                color = CoralSignal,
                trackColor = SurfaceElevated3,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
            )
        }
    }
}

@Composable
fun CreatePlaylistDialog(
    initialName: String = "",
    initialDescription: String = "",
    isRename: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated2,
        titleContentColor = MistText,
        title = {
            Text(
                text = if (isRename) "Edytuj playlistę" else stringResource(R.string.action_create_playlist),
                style = MaterialTheme.typography.headlineMedium,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text("Nazwa playlisty") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CoralSignal,
                        unfocusedBorderColor = SubtleDivider,
                        focusedTextColor = MistText,
                        unfocusedTextColor = MistText,
                        cursorColor = CoralSignal,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_name_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 300) description = it },
                    label = { Text("Opis (opcjonalny)") },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CoralSignal,
                        unfocusedBorderColor = SubtleDivider,
                        focusedTextColor = MistText,
                        unfocusedTextColor = MistText,
                        cursorColor = CoralSignal,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.trim(), description.trim()) },
                enabled = name.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralSignal,
                    contentColor = ObsidianVoid,
                ),
                modifier = Modifier.testTag("confirm_create_playlist_button"),
            ) {
                Text(
                    text = if (isRename) stringResource(R.string.action_save) else stringResource(R.string.action_create),
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = SecondaryText)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackOptionsSheet(
    track: Track,
    isLiked: Boolean,
    isDownloaded: Boolean,
    onDismiss: () -> Unit,
    onToggleLike: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onAddToQueue: () -> Unit,
    onDownloadOrRemove: () -> Unit,
    onRemoveFromCurrentPlaylist: (() -> Unit)? = null,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SurfaceElevated1,
        contentColor = MistText,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 14.dp),
            ) {
                TrackArtwork(artworkUrl = track.artworkUrl, size = 50.dp, cornerRadius = 10.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, style = MaterialTheme.typography.bodyMedium, color = SecondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider(color = SubtleDivider)
            Spacer(modifier = Modifier.height(6.dp))

            SheetOptionRow(
                icon = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                iconTint = if (isLiked) CoralSignal else MistText,
                label = if (isLiked) "Usuń z polubionych" else "Dodaj do polubionych",
                onClick = {
                    onToggleLike()
                    onDismiss()
                },
            )
            SheetOptionRow(
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                label = stringResource(R.string.action_add_to_playlist),
                onClick = {
                    onDismiss()
                    onAddToPlaylist()
                },
            )
            SheetOptionRow(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                label = "Dodaj do kolejki",
                onClick = {
                    onAddToQueue()
                    onDismiss()
                },
            )
            SheetOptionRow(
                icon = if (isDownloaded) Icons.Rounded.DeleteOutline else Icons.Rounded.Download,
                iconTint = if (isDownloaded) CrimsonError else TealDownloaded,
                label = if (isDownloaded) stringResource(R.string.action_remove_download) else "Pobierz do słuchania offline",
                onClick = {
                    onDownloadOrRemove()
                    onDismiss()
                },
            )
            if (onRemoveFromCurrentPlaylist != null) {
                SheetOptionRow(
                    icon = Icons.Rounded.DeleteOutline,
                    iconTint = CrimsonError,
                    label = "Usuń z tej playlisty",
                    onClick = {
                        onRemoveFromCurrentPlaylist()
                        onDismiss()
                    },
                )
            }
        }
    }
}

@Composable
private fun SheetOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    iconTint: Color = MistText,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = MistText)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Playlist) -> Unit,
    onCreateNewPlaylist: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SurfaceElevated1,
        contentColor = MistText,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = stringResource(R.string.action_add_to_playlist),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            )
            SheetOptionRow(
                icon = Icons.Rounded.Add,
                iconTint = CoralSignal,
                label = stringResource(R.string.action_create_playlist),
                onClick = {
                    onDismiss()
                    onCreateNewPlaylist()
                },
            )
            HorizontalDivider(color = SubtleDivider, modifier = Modifier.padding(vertical = 6.dp))
            if (playlists.isEmpty()) {
                Text(
                    text = "Nie masz jeszcze żadnej playlisty. Utwórz pierwszą powyżej.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText,
                    modifier = Modifier.padding(12.dp),
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(playlists, key = { it.id }) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelectPlaylist(pl)
                                    onDismiss()
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TrackArtwork(
                                artworkUrl = pl.coverKey.takeIf { it.startsWith("https://") },
                                coverKey = pl.coverKey,
                                size = 46.dp,
                                cornerRadius = 8.dp,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${pl.trackCount} utworów",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TertiaryText,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
