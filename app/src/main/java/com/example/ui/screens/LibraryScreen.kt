package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DownloadEntity
import com.example.data.model.LibraryFilter
import com.example.data.model.LikedTrackRecord
import com.example.data.model.Playlist
import com.example.data.model.Track
import com.example.data.model.UiState
import com.example.data.model.formatBytes
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackRow
import com.example.ui.theme.CoralSignal
import com.example.ui.theme.MistText
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SurfaceElevated2
import com.example.ui.theme.TealDownloaded
import com.example.ui.theme.TertiaryText

@Composable
fun LibraryScreen(
    playlistsState: UiState<List<Playlist>>,
    likedRecordsState: UiState<List<LikedTrackRecord>>,
    downloads: List<DownloadEntity>,
    likedIds: Set<String>,
    downloadedIds: Set<String>,
    downloadProgress: Map<String, Float>,
    currentTrackId: String?,
    isPlaying: Boolean,
    hasMiniPlayer: Boolean,
    onCreatePlaylistClick: () -> Unit,
    onImportSpotifyClick: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onDownloadClick: (Track) -> Unit,
    onMoreClick: (Track) -> Unit,
) {
    var activeFilter by remember { mutableStateOf(LibraryFilter.ALL) }
    val bottomPadding = if (hasMiniPlayer) 96.dp else 24.dp

    val playlists = (playlistsState as? UiState.Success)?.data.orEmpty()
    val likedTracks = (likedRecordsState as? UiState.Success)?.data?.map { it.toTrack() }.orEmpty()
    val downloadedTracks = remember(downloads) { downloads.map { it.toTrack() } }
    val totalDownloadBytes = remember(downloads) { downloads.sumOf { it.fileSizeBytes } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.library_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MistText,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onImportSpotifyClick,
                    modifier = Modifier.testTag("import_spotify_icon_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = stringResource(R.string.cd_import_spotify),
                        tint = CoralSignal,
                        modifier = Modifier.size(26.dp),
                    )
                }
                IconButton(
                    onClick = onCreatePlaylistClick,
                    modifier = Modifier.testTag("create_playlist_icon_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.action_create_playlist),
                        tint = MistText,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val filters = listOf(
                LibraryFilter.ALL to R.string.library_filter_all,
                LibraryFilter.PLAYLISTS to R.string.library_filter_playlists,
                LibraryFilter.DOWNLOADED to R.string.library_filter_downloaded,
                LibraryFilter.LIKED to R.string.library_filter_liked,
            )
            items(filters) { (filter, labelRes) ->
                FilterChip(
                    selected = activeFilter == filter,
                    onClick = { activeFilter = filter },
                    label = { Text(stringResource(labelRes)) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = SurfaceElevated2,
                        labelColor = MistText,
                        selectedContainerColor = CoralSignal,
                        selectedLabelColor = ObsidianVoid,
                    ),
                    border = null,
                    modifier = Modifier.testTag("library_filter_${filter.name.lowercase()}"),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            when (activeFilter) {
                LibraryFilter.DOWNLOADED -> {
                    if (downloadedTracks.isEmpty()) {
                        item {
                            EmptyLibraryState(
                                icon = Icons.Rounded.DownloadDone,
                                title = stringResource(R.string.empty_downloads_title),
                                hint = stringResource(R.string.empty_downloads_hint),
                            )
                        }
                    } else {
                        item {
                            Text(
                                text = "${downloadedTracks.size} utworów offline • ${formatBytes(totalDownloadBytes)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = TealDownloaded,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            )
                        }
                        items(downloadedTracks, key = { "dl_${it.trackId}" }) { track ->
                            TrackRow(
                                track = track,
                                isCurrent = currentTrackId == track.trackId,
                                isPlaying = isPlaying && currentTrackId == track.trackId,
                                isLiked = likedIds.contains(track.safeId),
                                isDownloaded = true,
                                downloadProgress = null,
                                onPlay = { onPlayTrack(track, downloadedTracks) },
                                onToggleLike = { onToggleLike(track) },
                                onDownloadClick = { onDownloadClick(track) },
                                onMoreClick = { onMoreClick(track) },
                                modifier = Modifier.padding(horizontal = 6.dp),
                            )
                        }
                    }
                }

                LibraryFilter.LIKED -> {
                    if (likedRecordsState is UiState.Loading) {
                        item { LoadingLibraryState() }
                    } else if (likedTracks.isEmpty()) {
                        item {
                            EmptyLibraryState(
                                icon = Icons.Rounded.Favorite,
                                title = stringResource(R.string.empty_liked_title),
                                hint = stringResource(R.string.empty_liked_hint),
                            )
                        }
                    } else {
                        items(likedTracks, key = { "lk_${it.trackId}" }) { track ->
                            TrackRow(
                                track = track,
                                isCurrent = currentTrackId == track.trackId,
                                isPlaying = isPlaying && currentTrackId == track.trackId,
                                isLiked = true,
                                isDownloaded = downloadedIds.contains(track.trackId),
                                downloadProgress = downloadProgress[track.trackId],
                                onPlay = { onPlayTrack(track, likedTracks) },
                                onToggleLike = { onToggleLike(track) },
                                onDownloadClick = { onDownloadClick(track) },
                                onMoreClick = { onMoreClick(track) },
                                modifier = Modifier.padding(horizontal = 6.dp),
                            )
                        }
                    }
                }

                LibraryFilter.ALL, LibraryFilter.PLAYLISTS -> {
                    if (activeFilter == LibraryFilter.ALL) {
                        item {
                            LibraryRowItem(
                                title = stringResource(R.string.liked_songs_title),
                                subtitle = "Playlista • ${likedTracks.size} utworów",
                                artworkUrl = null,
                                coverKey = "liked",
                                onClick = { onOpenPlaylist(ROUTE_ID_LIKED) },
                            )
                        }
                        item {
                            LibraryRowItem(
                                title = stringResource(R.string.downloaded_songs_title),
                                subtitle = "Offline • ${downloads.size} utworów (${formatBytes(totalDownloadBytes)})",
                                artworkUrl = null,
                                coverKey = "downloaded",
                                onClick = { onOpenPlaylist(ROUTE_ID_DOWNLOADED) },
                            )
                        }
                    }

                    when (playlistsState) {
                        is UiState.Loading -> item { LoadingLibraryState() }
                        is UiState.Error -> {
                            item {
                                Text(
                                    text = playlistsState.message,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                        is UiState.Success -> {
                            if (playlists.isEmpty() && activeFilter == LibraryFilter.PLAYLISTS) {
                                item {
                                    EmptyLibraryState(
                                        icon = Icons.Rounded.LibraryMusic,
                                        title = stringResource(R.string.empty_playlists_title),
                                        hint = stringResource(R.string.empty_playlists_hint),
                                    )
                                }
                            } else {
                                items(playlists, key = { it.id }) { pl ->
                                    LibraryRowItem(
                                        title = pl.name,
                                        subtitle = "Playlista • ${pl.trackCount} utworów",
                                        artworkUrl = pl.coverKey.takeIf { it.startsWith("https://") },
                                        coverKey = pl.coverKey,
                                        onClick = { onOpenPlaylist(pl.id) },
                                    )
                                }
                            }
                        }
                    }

                    // Create & import playlist action rows at bottom
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onCreatePlaylistClick)
                                .padding(horizontal = 6.dp, vertical = 10.dp)
                                .testTag("create_playlist_row"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SurfaceElevated2),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = CoralSignal,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = stringResource(R.string.action_create_playlist),
                                style = MaterialTheme.typography.titleMedium,
                                color = MistText,
                            )
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onImportSpotifyClick)
                                .padding(horizontal = 6.dp, vertical = 10.dp)
                                .testTag("import_spotify_row"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SurfaceElevated2),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = null,
                                    tint = TealDownloaded,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.action_import_spotify),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MistText,
                                )
                                Text(
                                    text = "Wklej link do publicznej playlisty",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SecondaryText,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryRowItem(
    title: String,
    subtitle: String,
    artworkUrl: String?,
    coverKey: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackArtwork(
            artworkUrl = artworkUrl,
            coverKey = coverKey,
            size = 58.dp,
            cornerRadius = 10.dp,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MistText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SecondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LoadingLibraryState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = CoralSignal, strokeWidth = 3.dp)
    }
}

@Composable
private fun EmptyLibraryState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    hint: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = TertiaryText, modifier = Modifier.size(56.dp))
        Spacer(modifier = Modifier.height(14.dp))
        Text(text = title, style = MaterialTheme.typography.titleLarge, color = MistText, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = hint, style = MaterialTheme.typography.bodyMedium, color = SecondaryText, textAlign = TextAlign.Center)
    }
}
