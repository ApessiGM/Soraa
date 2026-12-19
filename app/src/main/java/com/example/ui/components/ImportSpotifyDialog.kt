package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.SpotifyImportUiState
import com.example.ui.theme.CoralSignal
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.MistText
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SubtleDivider
import com.example.ui.theme.SurfaceElevated2
import com.example.ui.theme.SurfaceElevated3
import com.example.ui.theme.TealDownloaded

@Composable
fun ImportSpotifyDialog(
    state: SpotifyImportUiState,
    onDismiss: () -> Unit,
    onStartImport: (url: String, customName: String) -> Unit,
    onOpenPlaylist: (playlistId: String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var url by remember { mutableStateOf("") }
    var customName by remember { mutableStateOf("") }

    val isBusy = state is SpotifyImportUiState.FetchingLink ||
        state is SpotifyImportUiState.Matching ||
        state is SpotifyImportUiState.Saving

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        containerColor = SurfaceElevated2,
        titleContentColor = MistText,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    tint = CoralSignal,
                )
                Text(
                    text = stringResource(R.string.import_dialog_title),
                    style = MaterialTheme.typography.headlineMedium,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (state) {
                    is SpotifyImportUiState.Idle, is SpotifyImportUiState.Error -> {
                        Text(
                            text = stringResource(R.string.import_dialog_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText,
                        )
                        OutlinedTextField(
                            value = url,
                            onValueChange = { url = it },
                            label = { Text(stringResource(R.string.import_url_label)) },
                            placeholder = { Text(stringResource(R.string.import_url_placeholder)) },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        val pasted = clipboard.getText()?.text?.trim().orEmpty()
                                        if (pasted.isNotEmpty()) url = pasted
                                    },
                                    modifier = Modifier.testTag("paste_spotify_url_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentPaste,
                                        contentDescription = "Wklej ze schowka",
                                        tint = CoralSignal,
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CoralSignal,
                                unfocusedBorderColor = SubtleDivider,
                                focusedTextColor = MistText,
                                unfocusedTextColor = MistText,
                                cursorColor = CoralSignal,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("spotify_url_input"),
                        )
                        OutlinedTextField(
                            value = customName,
                            onValueChange = { if (it.length <= 80) customName = it },
                            label = { Text("Własna nazwa playlisty (opcjonalnie)") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CoralSignal,
                                unfocusedBorderColor = SubtleDivider,
                                focusedTextColor = MistText,
                                unfocusedTextColor = MistText,
                                cursorColor = CoralSignal,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (state is SpotifyImportUiState.Error) {
                            Surface(
                                color = CrimsonError.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(
                                    text = state.message,
                                    color = CrimsonError,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }

                    is SpotifyImportUiState.FetchingLink -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(vertical = 8.dp),
                        ) {
                            CircularProgressIndicator(
                                color = CoralSignal,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "Odczytywanie listy utworów z linku...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MistText,
                            )
                        }
                    }

                    is SpotifyImportUiState.Matching -> {
                        val fraction = if (state.total > 0) {
                            (state.current.toFloat() / state.total.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Dopasowywanie utworów: ${state.current}/${state.total}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MistText,
                            )
                            LinearProgressIndicator(
                                progress = { fraction },
                                color = CoralSignal,
                                trackColor = SurfaceElevated3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp),
                            )
                            if (state.currentTitle.isNotBlank()) {
                                Text(
                                    text = "Szukam: ${state.currentTitle}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SecondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "Znaleziono pasujących: ${state.matched}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TealDownloaded,
                            )
                        }
                    }

                    is SpotifyImportUiState.Saving -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(vertical = 8.dp),
                        ) {
                            CircularProgressIndicator(
                                color = TealDownloaded,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "Tworzenie playlisty w Twojej Bibliotece...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MistText,
                            )
                        }
                    }

                    is SpotifyImportUiState.Success -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = TealDownloaded,
                                modifier = Modifier.size(28.dp),
                            )
                            Column {
                                Text(
                                    text = state.playlistName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MistText,
                                )
                                Text(
                                    text = "Dopasowano ${state.matchedCount} z ${state.totalInLink} utworów.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SecondaryText,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (state) {
                is SpotifyImportUiState.Success -> {
                    Button(
                        onClick = { onOpenPlaylist(state.playlistId) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TealDownloaded,
                            contentColor = ObsidianVoid,
                        ),
                        modifier = Modifier.testTag("open_imported_playlist_button"),
                    ) {
                        Text(stringResource(R.string.import_open_playlist), fontWeight = FontWeight.Bold)
                    }
                }
                is SpotifyImportUiState.Idle, is SpotifyImportUiState.Error -> {
                    Button(
                        onClick = { onStartImport(url.trim(), customName.trim()) },
                        enabled = url.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralSignal,
                            contentColor = ObsidianVoid,
                        ),
                        modifier = Modifier.testTag("confirm_spotify_import_button"),
                    ) {
                        Text(stringResource(R.string.action_import), fontWeight = FontWeight.Bold)
                    }
                }
                else -> {
                    Spacer(modifier = Modifier.width(1.dp))
                }
            }
        },
        dismissButton = {
            if (!isBusy) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = if (state is SpotifyImportUiState.Success) "Zamknij" else stringResource(R.string.action_cancel),
                        color = SecondaryText,
                    )
                }
            }
        },
    )
}
