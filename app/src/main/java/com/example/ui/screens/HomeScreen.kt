package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Playlist
import com.example.data.model.Track
import com.example.data.model.UiState
import com.example.ui.components.QuickAccessTile
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackCardHorizontal
import com.example.ui.components.TrackRow
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralSignal
import com.example.ui.theme.MistText
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SubtleDivider
import com.example.ui.theme.SurfaceElevated2
import com.example.ui.theme.SurfaceElevated3
import java.util.Calendar

@Composable
fun HomeScreen(
    userDisplayName: String?,
    userEmail: String?,
    userPhotoUrl: String?,
    trendingState: UiState<List<Track>>,
    electronicState: UiState<List<Track>>,
    hipHopState: UiState<List<Track>>,
    playlistsState: UiState<List<Playlist>>,
    likedIds: Set<String>,
    downloadedIds: Set<String>,
    downloadProgress: Map<String, Float>,
    currentTrackId: String?,
    isPlaying: Boolean,
    hasMiniPlayer: Boolean,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayShuffled: (List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onDownloadClick: (Track) -> Unit,
    onMoreClick: (Track) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onRetryCatalog: () -> Unit,
    onSignOut: () -> Unit,
) {
    var showAccountMenu by remember { mutableStateOf(false) }

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> R.string.home_greeting_morning
            in 12..17 -> R.string.home_greeting_afternoon
            else -> R.string.home_greeting_evening
        }
    }

    val playlists = (playlistsState as? UiState.Success)?.data.orEmpty()
    val trendingTracks = (trendingState as? UiState.Success)?.data.orEmpty()
    val electronicTracks = (electronicState as? UiState.Success)?.data.orEmpty()
    val hipHopTracks = (hipHopState as? UiState.Success)?.data.orEmpty()

    val bottomPadding = if (hasMiniPlayer) 96.dp else 24.dp

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF2B1612),
                        0.28f to ObsidianVoid,
                        1.0f to ObsidianVoid,
                    )
                )
            ),
        contentPadding = PaddingValues(top = 14.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        // Header with greeting + user avatar menu
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(greeting),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MistText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!userDisplayName.isNullOrBlank()) {
                        Text(
                            text = userDisplayName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText,
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { showAccountMenu = true },
                        modifier = Modifier.testTag("account_menu_button"),
                    ) {
                        if (!userPhotoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = userPhotoUrl,
                                contentDescription = stringResource(R.string.cd_account),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(SurfaceElevated3),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = stringResource(R.string.cd_account),
                                    tint = MistText,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }

                    DropdownMenu(
                        expanded = showAccountMenu,
                        onDismissRequest = { showAccountMenu = false },
                        containerColor = SurfaceElevated2,
                    ) {
                        if (!userEmail.isNullOrBlank()) {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                Text(
                                    text = userDisplayName ?: "Konto użytkownika",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MistText,
                                )
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SecondaryText,
                                )
                            }
                            HorizontalDivider(color = SubtleDivider)
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_sign_out), color = MistText) },
                            leadingIcon = {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CoralSignal)
                            },
                            onClick = {
                                showAccountMenu = false
                                onSignOut()
                            },
                            modifier = Modifier.testTag("sign_out_menu_item"),
                        )
                    }
                }
            }
        }

        // 2-column quick access grid (Spotify-inspired)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickAccessTile(
                        title = stringResource(R.string.liked_songs_title),
                        artworkUrl = null,
                        coverKey = "liked",
                        onClick = { onOpenPlaylist(ROUTE_ID_LIKED) },
                        modifier = Modifier.weight(1f).testTag("quick_tile_liked"),
                    )
                    QuickAccessTile(
                        title = stringResource(R.string.downloaded_songs_title),
                        artworkUrl = null,
                        coverKey = "downloaded",
                        onClick = { onOpenPlaylist(ROUTE_ID_DOWNLOADED) },
                        modifier = Modifier.weight(1f).testTag("quick_tile_downloaded"),
                    )
                }

                val secondRowLeft = playlists.getOrNull(0)
                val secondRowRight = playlists.getOrNull(1)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (secondRowLeft != null) {
                        QuickAccessTile(
                            title = secondRowLeft.name,
                            artworkUrl = secondRowLeft.coverKey.takeIf { it.startsWith("https://") },
                            coverKey = secondRowLeft.coverKey,
                            onClick = { onOpenPlaylist(secondRowLeft.id) },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        QuickAccessTile(
                            title = "Elektronika",
                            artworkUrl = null,
                            coverKey = "focus",
                            onClick = {
                                if (electronicTracks.isNotEmpty()) {
                                    onPlayTrack(electronicTracks.first(), electronicTracks)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (secondRowRight != null) {
                        QuickAccessTile(
                            title = secondRowRight.name,
                            artworkUrl = secondRowRight.coverKey.takeIf { it.startsWith("https://") },
                            coverKey = secondRowRight.coverKey,
                            onClick = { onOpenPlaylist(secondRowRight.id) },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        QuickAccessTile(
                            title = "Energia i Rytm",
                            artworkUrl = null,
                            coverKey = "workout",
                            onClick = {
                                if (hipHopTracks.isNotEmpty()) {
                                    onPlayTrack(hipHopTracks.first(), hipHopTracks)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Featured Editorial Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(210.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable {
                        if (trendingTracks.isNotEmpty()) {
                            onPlayTrack(trendingTracks.first(), trendingTracks)
                        }
                    },
            ) {
                Image(
                    painter = painterResource(R.drawable.img_hero_nightdrive_1797712348563),
                    contentDescription = stringResource(R.string.home_hero_title),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0.0f to ObsidianVoid.copy(alpha = 0.90f),
                                    0.58f to ObsidianVoid.copy(alpha = 0.62f),
                                    1.0f to ObsidianVoid.copy(alpha = 0.25f),
                                )
                            )
                        ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        color = CoralSignal.copy(alpha = 0.92f),
                        shape = CircleShape,
                    ) {
                        Text(
                            text = stringResource(R.string.home_hero_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianVoid,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.home_hero_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MistText,
                        )
                        Text(
                            text = stringResource(R.string.home_hero_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistText.copy(alpha = 0.82f),
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth(0.85f),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    if (trendingTracks.isNotEmpty()) {
                                        onPlayTrack(trendingTracks.first(), trendingTracks)
                                    }
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CoralSignal,
                                    contentColor = ObsidianVoid,
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("hero_play_button"),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_play), fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    if (trendingTracks.isNotEmpty()) {
                                        onPlayShuffled(trendingTracks)
                                    }
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MistText),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_shuffle))
                            }
                        }
                    }
                }
            }
        }

        // User playlists carousel
        if (playlists.isNotEmpty()) {
            item {
                SectionHeader(title = stringResource(R.string.home_your_playlists))
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(playlists, key = { it.id }) { pl ->
                        Column(
                            modifier = Modifier
                                .width(148.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenPlaylist(pl.id) }
                                .padding(4.dp),
                        ) {
                            TrackArtwork(
                                artworkUrl = pl.coverKey.takeIf { it.startsWith("https://") },
                                coverKey = pl.coverKey,
                                size = 140.dp,
                                cornerRadius = 14.dp,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = pl.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MistText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${pl.trackCount} utworów",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SecondaryText,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Trending horizontal carousel
        item {
            SectionHeader(title = stringResource(R.string.home_trending_title))
            Spacer(modifier = Modifier.height(10.dp))
            when (trendingState) {
                is UiState.Loading -> LoadingCarousel()
                is UiState.Error -> CatalogErrorCard(message = trendingState.message, onRetry = onRetryCatalog)
                is UiState.Success -> {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(trendingState.data.take(10), key = { "tr_${it.trackId}" }) { track ->
                            TrackCardHorizontal(
                                track = track,
                                isCurrent = currentTrackId == track.trackId,
                                isDownloaded = downloadedIds.contains(track.trackId),
                                onClick = { onPlayTrack(track, trendingState.data) },
                            )
                        }
                    }
                }
            }
        }

        // Electronic carousel
        if (electronicState is UiState.Success && electronicState.data.isNotEmpty()) {
            item {
                SectionHeader(title = stringResource(R.string.home_fresh_title))
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(electronicState.data, key = { "el_${it.trackId}" }) { track ->
                        TrackCardHorizontal(
                            track = track,
                            isCurrent = currentTrackId == track.trackId,
                            isDownloaded = downloadedIds.contains(track.trackId),
                            onClick = { onPlayTrack(track, electronicState.data) },
                        )
                    }
                }
            }
        }

        // Quick playable top list
        if (trendingTracks.size > 4) {
            item {
                SectionHeader(title = "Szybkie odtwarzanie")
            }
            items(trendingTracks.take(6), key = { "list_${it.trackId}" }) { track ->
                TrackRow(
                    track = track,
                    isCurrent = currentTrackId == track.trackId,
                    isPlaying = isPlaying && currentTrackId == track.trackId,
                    isLiked = likedIds.contains(track.safeId),
                    isDownloaded = downloadedIds.contains(track.trackId),
                    downloadProgress = downloadProgress[track.trackId],
                    onPlay = { onPlayTrack(track, trendingTracks) },
                    onToggleLike = { onToggleLike(track) },
                    onDownloadClick = { onDownloadClick(track) },
                    onMoreClick = { onMoreClick(track) },
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }
        }

        // Hip-Hop carousel
        if (hipHopState is UiState.Success && hipHopState.data.isNotEmpty()) {
            item {
                SectionHeader(title = stringResource(R.string.home_hiphop_title))
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(hipHopState.data, key = { "hh_${it.trackId}" }) { track ->
                        TrackCardHorizontal(
                            track = track,
                            isCurrent = currentTrackId == track.trackId,
                            isDownloaded = downloadedIds.contains(track.trackId),
                            onClick = { onPlayTrack(track, hipHopState.data) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MistText,
        )
    }
}

@Composable
private fun LoadingCarousel() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = CoralSignal, strokeWidth = 3.dp)
    }
}

@Composable
private fun CatalogErrorCard(message: String, onRetry: () -> Unit) {
    Surface(
        color = SurfaceElevated2,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(text = message, style = MaterialTheme.typography.bodyMedium, color = SecondaryText)
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianVoid),
                shape = CircleShape,
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_retry))
            }
        }
    }
}

const val ROUTE_ID_LIKED = "__liked__"
const val ROUTE_ID_DOWNLOADED = "__downloaded__"
