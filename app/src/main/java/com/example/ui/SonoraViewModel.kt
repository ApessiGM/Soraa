package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.DownloadEntity
import com.example.data.local.DownloadRepository
import com.example.data.model.GenreCategory
import com.example.data.model.LikedTrackRecord
import com.example.data.model.Playlist
import com.example.data.model.PlaylistTrackRecord
import com.example.data.model.Track
import com.example.data.model.UiState
import com.example.data.model.sanitizeFirestoreId
import com.example.data.player.PlayerState
import com.example.data.player.SonoraAudioPlayer
import com.example.data.remote.LibraryRepository
import com.example.data.remote.MusicCatalogRepository
import com.example.data.remote.SpotifyLinkImporter
import com.example.ui.theme.GenreAmbient
import com.example.ui.theme.GenreChill
import com.example.ui.theme.GenreElectronic
import com.example.ui.theme.GenreHipHop
import com.example.ui.theme.GenreHouse
import com.example.ui.theme.GenreIndie
import com.example.ui.theme.GenrePop
import com.example.ui.theme.GenreRock
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SpotifyImportUiState {
    data object Idle : SpotifyImportUiState
    data object FetchingLink : SpotifyImportUiState
    data class Matching(
        val current: Int,
        val total: Int,
        val matched: Int,
        val currentTitle: String,
    ) : SpotifyImportUiState
    data object Saving : SpotifyImportUiState
    data class Success(
        val playlistId: String,
        val playlistName: String,
        val matchedCount: Int,
        val totalInLink: Int,
    ) : SpotifyImportUiState
    data class Error(val message: String) : SpotifyImportUiState
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SonoraViewModel(
    appContext: Context,
    val currentUserId: String,
    private val catalogRepository: MusicCatalogRepository,
    private val libraryRepository: LibraryRepository,
    private val downloadRepository: DownloadRepository,
    private val spotifyImporter: SpotifyLinkImporter,
) : ViewModel() {

    val player = SonoraAudioPlayer(
        context = appContext,
        downloadRepository = downloadRepository,
        scope = viewModelScope,
    )

    val playerState: StateFlow<PlayerState> = player.state

    val genreCategories: List<GenreCategory> = listOf(
        GenreCategory("electronic", "Elektronika", "Electronic", GenreElectronic),
        GenreCategory("hiphop", "Hip-Hop", "Hip-Hop/Rap", GenreHipHop),
        GenreCategory("pop", "Pop", "Pop", GenrePop),
        GenreCategory("chill", "Lo-Fi & Chill", "Lo-Fi", GenreChill),
        GenreCategory("rock", "Rock", "Rock", GenreRock),
        GenreCategory("indie", "Indie", "Indie", GenreIndie),
        GenreCategory("ambient", "Ambient", "Ambient", GenreAmbient),
        GenreCategory("house", "House", "House", GenreHouse),
    )

    private val _trendingState = MutableStateFlow<UiState<List<Track>>>(UiState.Loading)
    val trendingState: StateFlow<UiState<List<Track>>> = _trendingState.asStateFlow()

    private val _electronicState = MutableStateFlow<UiState<List<Track>>>(UiState.Loading)
    val electronicState: StateFlow<UiState<List<Track>>> = _electronicState.asStateFlow()

    private val _hipHopState = MutableStateFlow<UiState<List<Track>>>(UiState.Loading)
    val hipHopState: StateFlow<UiState<List<Track>>> = _hipHopState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchState = MutableStateFlow<UiState<List<Track>>>(UiState.Success(emptyList()))
    val searchState: StateFlow<UiState<List<Track>>> = _searchState.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _importUiState = MutableStateFlow<SpotifyImportUiState>(SpotifyImportUiState.Idle)
    val importUiState: StateFlow<SpotifyImportUiState> = _importUiState.asStateFlow()

    val playlistsState: StateFlow<UiState<List<Playlist>>> = libraryRepository
        .observePlaylists(currentUserId)
        .map<List<Playlist>, UiState<List<Playlist>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).localizedMessage ?: "Nie udało się pobrać playlist."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    val likedRecordsState: StateFlow<UiState<List<LikedTrackRecord>>> = libraryRepository
        .observeLikedTracks(currentUserId)
        .map<List<LikedTrackRecord>, UiState<List<LikedTrackRecord>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).localizedMessage ?: "Nie udało się pobrać polubionych."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    val likedTrackIds: StateFlow<Set<String>> = likedRecordsState
        .map { state ->
            when (state) {
                is UiState.Success -> state.data.map { sanitizeFirestoreId(it.trackId) }.toSet()
                else -> emptySet()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val downloadsList: StateFlow<List<DownloadEntity>> = downloadRepository.downloadedTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val downloadedTrackIds: StateFlow<Set<String>> = downloadsList
        .map { list -> list.map { it.trackId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    private val playlistTracksFlows = mutableMapOf<String, StateFlow<UiState<List<PlaylistTrackRecord>>>>()

    init {
        loadHomeCatalog()
        observeSearchQueries()
    }

    fun loadHomeCatalog() {
        viewModelScope.launch {
            _trendingState.value = UiState.Loading
            catalogRepository.getTrending(genre = null, limit = 18)
                .onSuccess { _trendingState.value = UiState.Success(it) }
                .onFailure {
                    _trendingState.value = UiState.Error("Brak połączenia z katalogiem muzyki.")
                }
        }
        viewModelScope.launch {
            _electronicState.value = UiState.Loading
            catalogRepository.getTrending(genre = "Electronic", limit = 14)
                .onSuccess { _electronicState.value = UiState.Success(it) }
                .onFailure {
                    _electronicState.value = UiState.Error("Nie udało się wczytać elektroniki.")
                }
        }
        viewModelScope.launch {
            _hipHopState.value = UiState.Loading
            catalogRepository.getTrending(genre = "Hip-Hop/Rap", limit = 14)
                .onSuccess { _hipHopState.value = UiState.Success(it) }
                .onFailure {
                    _hipHopState.value = UiState.Error("Nie udało się wczytać hip-hopu.")
                }
        }
    }

    private fun observeSearchQueries() {
        viewModelScope.launch {
            _searchQuery
                .debounce(400L)
                .distinctUntilChanged()
                .collect { query ->
                    if (query.trim().isEmpty()) {
                        _searchState.value = UiState.Success(emptyList())
                    } else {
                        executeSearch(query)
                    }
                }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            _searchState.value = UiState.Success(emptyList())
        }
    }

    fun submitSearch(query: String = _searchQuery.value) {
        _searchQuery.value = query
        if (query.isBlank()) {
            _searchState.value = UiState.Success(emptyList())
            return
        }
        viewModelScope.launch { executeSearch(query) }
    }

    fun searchByGenre(genre: GenreCategory) {
        _searchQuery.value = genre.label
        viewModelScope.launch {
            _searchState.value = UiState.Loading
            catalogRepository.getTrending(genre = genre.query, limit = 25)
                .onSuccess { tracks ->
                    if (tracks.isNotEmpty()) {
                        _searchState.value = UiState.Success(tracks)
                    } else {
                        executeSearch(genre.query)
                    }
                }
                .onFailure {
                    executeSearch(genre.query)
                }
        }
    }

    private suspend fun executeSearch(query: String) {
        _searchState.value = UiState.Loading
        catalogRepository.search(query, limit = 25)
            .onSuccess { _searchState.value = UiState.Success(it) }
            .onFailure {
                _searchState.value = UiState.Error("Nie udało się wyszukać utworów. Sprawdź internet.")
            }
    }

    fun observePlaylistTracks(playlistId: String): StateFlow<UiState<List<PlaylistTrackRecord>>> {
        return playlistTracksFlows.getOrPut(playlistId) {
            libraryRepository.observePlaylistTracks(currentUserId, playlistId)
                .map<List<PlaylistTrackRecord>, UiState<List<PlaylistTrackRecord>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(UiState.Error((fsError ?: error).localizedMessage ?: "Nie udało się wczytać utworów playlisty."))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Loading,
                )
        }
    }

    fun createPlaylist(
        name: String,
        description: String,
        coverKey: String = "default",
        onCreated: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            libraryRepository.createPlaylist(name, description, coverKey)
                .onSuccess { id ->
                    showMessage("Utworzono playlistę „${name.trim()}”")
                    onCreated(id)
                }
                .onFailure {
                    showMessage(it.localizedMessage ?: "Nie udało się utworzyć playlisty.")
                }
        }
    }

    fun renamePlaylist(playlistId: String, name: String, description: String) {
        viewModelScope.launch {
            libraryRepository.renamePlaylist(playlistId, name, description)
                .onSuccess { showMessage("Zaktualizowano playlistę") }
                .onFailure { showMessage("Nie udało się zaktualizować playlisty.") }
        }
    }

    fun deletePlaylist(playlistId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            libraryRepository.deletePlaylist(playlistId)
                .onSuccess {
                    playlistTracksFlows.remove(playlistId)
                    showMessage("Usunięto playlistę")
                    onDeleted()
                }
                .onFailure { showMessage("Nie udało się usunąć playlisty.") }
        }
    }

    fun addTrackToPlaylist(playlist: Playlist, track: Track) {
        viewModelScope.launch {
            libraryRepository.addTrackToPlaylist(playlist.id, track)
                .onSuccess { showMessage("Dodano do „${playlist.name}”") }
                .onFailure { showMessage("Nie udało się dodać utworu do playlisty.") }
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            libraryRepository.removeTrackFromPlaylist(playlistId, trackId)
                .onSuccess { showMessage("Usunięto z playlisty") }
                .onFailure { showMessage("Nie udało się usunąć utworu.") }
        }
    }

    fun toggleLike(track: Track) {
        val currentlyLiked = likedTrackIds.value.contains(track.safeId)
        viewModelScope.launch {
            libraryRepository.toggleLike(track, currentlyLiked)
                .onSuccess { nowLiked ->
                    showMessage(if (nowLiked) "Dodano do polubionych" else "Usunięto z polubionych")
                }
                .onFailure { showMessage("Nie udało się zapisać zmiany.") }
        }
    }

    fun downloadTrack(track: Track) {
        if (_downloadProgress.value.containsKey(track.trackId)) return
        if (downloadedTrackIds.value.contains(track.trackId)) {
            showMessage("Utwór jest już pobrany offline")
            return
        }
        viewModelScope.launch {
            _downloadProgress.update { it + (track.trackId to 0.02f) }
            downloadRepository.downloadTrack(track) { progress ->
                _downloadProgress.update { it + (track.trackId to progress) }
            }.onSuccess {
                _downloadProgress.update { it - track.trackId }
                showMessage("Pobrano offline: „${track.title}”")
            }.onFailure { err ->
                _downloadProgress.update { it - track.trackId }
                showMessage(err.localizedMessage ?: "Błąd pobierania utworu.")
            }
        }
    }

    fun removeDownload(trackId: String) {
        viewModelScope.launch {
            downloadRepository.removeDownload(trackId)
                .onSuccess { showMessage("Usunięto plik offline") }
                .onFailure { showMessage("Nie udało się usunąć pliku.") }
        }
    }

    fun resetImportState() {
        _importUiState.value = SpotifyImportUiState.Idle
    }

    fun importFromSpotifyLink(link: String, customName: String = "") {
        if (_importUiState.value is SpotifyImportUiState.FetchingLink ||
            _importUiState.value is SpotifyImportUiState.Matching ||
            _importUiState.value is SpotifyImportUiState.Saving
        ) return

        viewModelScope.launch {
            _importUiState.value = SpotifyImportUiState.FetchingLink
            val metadataResult = spotifyImporter.fetchMetadataFromLink(link)
            val metadata = metadataResult.getOrElse { err ->
                _importUiState.value = SpotifyImportUiState.Error(
                    err.localizedMessage ?: "Nie udało się pobrać danych z linku Spotify."
                )
                return@launch
            }

            val matchResult = spotifyImporter.matchWithCatalog(metadata) { current, total, matched, currentTitle ->
                _importUiState.value = SpotifyImportUiState.Matching(
                    current = current,
                    total = total,
                    matched = matched,
                    currentTitle = currentTitle,
                )
            }

            if (matchResult.matchedTracks.isEmpty()) {
                _importUiState.value = SpotifyImportUiState.Error(
                    "Znaleziono ${matchResult.totalInLink} utworów w linku, ale żaden nie jest dostępny w darmowym katalogu."
                )
                return@launch
            }

            _importUiState.value = SpotifyImportUiState.Saving
            val finalName = customName.trim().take(80).ifBlank { matchResult.playlistName }
            val coverKey = matchResult.coverUrl.takeIf { it.startsWith("https://") }
                ?: matchResult.matchedTracks.firstOrNull()?.artworkUrl?.takeIf { it.startsWith("https://") }
                ?: "hero"

            val createdId = libraryRepository.createPlaylist(
                name = finalName,
                description = matchResult.description,
                coverKey = coverKey,
            ).getOrElse { err ->
                _importUiState.value = SpotifyImportUiState.Error(
                    err.localizedMessage ?: "Nie udało się zapisać nowej playlisty."
                )
                return@launch
            }

            matchResult.matchedTracks.forEach { track ->
                libraryRepository.addTrackToPlaylist(createdId, track)
            }

            _importUiState.value = SpotifyImportUiState.Success(
                playlistId = createdId,
                playlistName = finalName,
                matchedCount = matchResult.matchedTracks.size,
                totalInLink = matchResult.totalInLink,
            )
            showMessage("Zaimportowano ${matchResult.matchedTracks.size} utworów do „$finalName”")
        }
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        player.releasePlayer()
    }

    class Factory(
        private val context: Context,
        private val userId: String,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appCtx = context.applicationContext
            val catalog = MusicCatalogRepository()
            val library = LibraryRepository(appCtx)
            val downloads = DownloadRepository(appCtx, catalog.getOkHttpClient())
            val importer = SpotifyLinkImporter(catalog.getOkHttpClient(), catalog)
            return SonoraViewModel(
                appContext = appCtx,
                currentUserId = userId,
                catalogRepository = catalog,
                libraryRepository = library,
                downloadRepository = downloads,
                spotifyImporter = importer,
            ) as T
        }
    }
}
