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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GenreCategory
import com.example.data.model.Track
import com.example.data.model.UiState
import com.example.ui.components.TrackRow
import com.example.ui.theme.CoralSignal
import com.example.ui.theme.MistText
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SurfaceElevated2
import com.example.ui.theme.TertiaryText

@Composable
fun SearchScreen(
    query: String,
    searchState: UiState<List<Track>>,
    genres: List<GenreCategory>,
    likedIds: Set<String>,
    downloadedIds: Set<String>,
    downloadProgress: Map<String, Float>,
    currentTrackId: String?,
    isPlaying: Boolean,
    hasMiniPlayer: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onGenreClick: (GenreCategory) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onDownloadClick: (Track) -> Unit,
    onMoreClick: (Track) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val bottomPadding = if (hasMiniPlayer) 96.dp else 24.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.nav_search),
                style = MaterialTheme.typography.headlineLarge,
                color = MistText,
            )

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_placeholder),
                        color = TertiaryText,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MistText,
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.testTag("clear_search_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear_search),
                                tint = SecondaryText,
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        focusManager.clearFocus()
                        onSubmitSearch()
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceElevated2,
                    unfocusedContainerColor = SurfaceElevated2,
                    focusedBorderColor = CoralSignal,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = MistText,
                    unfocusedTextColor = MistText,
                    cursorColor = CoralSignal,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input"),
            )
        }

        if (query.isBlank()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(
                        text = stringResource(R.string.search_browse_all),
                        style = MaterialTheme.typography.titleLarge,
                        color = MistText,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }

                items(genres.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        pair.forEach { genre ->
                            GenreBrowseCard(
                                genre = genre,
                                onClick = {
                                    focusManager.clearFocus()
                                    onGenreClick(genre)
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            when (searchState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = CoralSignal, strokeWidth = 3.dp)
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = searchState.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = SecondaryText,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                is UiState.Success -> {
                    if (searchState.data.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicOff,
                                contentDescription = null,
                                tint = TertiaryText,
                                modifier = Modifier.size(56.dp),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.search_empty_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MistText,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.search_empty_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SecondaryText,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 4.dp, bottom = bottomPadding),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            item {
                                Text(
                                    text = "${stringResource(R.string.search_recent_results)} (${searchState.data.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SecondaryText,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                )
                            }
                            items(searchState.data, key = { it.trackId }) { track ->
                                TrackRow(
                                    track = track,
                                    isCurrent = currentTrackId == track.trackId,
                                    isPlaying = isPlaying && currentTrackId == track.trackId,
                                    isLiked = likedIds.contains(track.safeId),
                                    isDownloaded = downloadedIds.contains(track.trackId),
                                    downloadProgress = downloadProgress[track.trackId],
                                    onPlay = { onPlayTrack(track, searchState.data) },
                                    onToggleLike = { onToggleLike(track) },
                                    onDownloadClick = { onDownloadClick(track) },
                                    onMoreClick = { onMoreClick(track) },
                                    modifier = Modifier.padding(horizontal = 6.dp),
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
private fun GenreBrowseCard(
    genre: GenreCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(98.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(genre.color, genre.color.copy(alpha = 0.65f)),
                )
            )
            .clickable(onClick = onClick)
            .testTag("genre_tile_${genre.id}"),
    ) {
        Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.22f),
            modifier = Modifier
                .size(64.dp)
                .align(Alignment.BottomEnd)
                .offset(x = 12.dp, y = 10.dp)
                .rotate(-18f),
        )
        Text(
            text = genre.label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MistText,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(14.dp),
        )
    }
}
