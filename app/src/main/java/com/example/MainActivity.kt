package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.Track
import com.example.data.model.UiState
import com.example.ui.SonoraViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.FirebaseConfigurationRequiredScreen
import com.example.ui.auth.performSignOut
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.ImportSpotifyDialog
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.TrackOptionsSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.ROUTE_ID_DOWNLOADED
import com.example.ui.screens.ROUTE_ID_LIKED
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.CoralSignal
import com.example.ui.theme.MistText
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SonoraTheme
import com.example.ui.theme.SurfaceElevated1
import com.example.ui.theme.SurfaceElevated3
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private const val ROUTE_HOME = "home"
private const val ROUTE_SEARCH = "search"
private const val ROUTE_LIBRARY = "library"
private const val ROUTE_PLAYLIST = "playlist/{playlistId}"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val firebaseConfigured = FirebaseApp.getApps(this).isNotEmpty()
        setContent {
            SonoraTheme {
                if (firebaseConfigured) {
                    SonoraRoot()
                } else {
                    FirebaseConfigurationRequiredScreen()
                }
            }
        }
    }
}

@Composable
private fun SonoraRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            SonoraMainApp(
                userId = user.uid,
                userDisplayName = user.displayName,
                userEmail = user.email,
                userPhotoUrl = user.photoUrl?.toString(),
            )
        }
    }
}

@Composable
private fun SonoraMainApp(
    userId: String,
    userDisplayName: String?,
    userEmail: String?,
    userPhotoUrl: String?,
) {
    val scope = rememberCoroutineScope()

    val vm: SonoraViewModel = viewModel(
        key = userId,
        factory = SonoraViewModel.Factory(LocalContext.current, userId),
    )

    val trendingState by vm.trendingState.collectAsStateWithLifecycle()
    val electronicState by vm.electronicState.collectAsStateWithLifecycle()
    val hipHopState by vm.hipHopState.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val searchState by vm.searchState.collectAsStateWithLifecycle()
    val playlistsState by vm.playlistsState.collectAsStateWithLifecycle()
    val likedRecordsState by vm.likedRecordsState.collectAsStateWithLifecycle()
    val likedIds by vm.likedTrackIds.collectAsStateWithLifecycle()
    val downloads by vm.downloadsList.collectAsStateWithLifecycle()
    val downloadedIds by vm.downloadedTrackIds.collectAsStateWithLifecycle()
    val downloadProgress by vm.downloadProgress.collectAsStateWithLifecycle()
    val playerState by vm.playerState.collectAsStateWithLifecycle()
    val snackbarMsg by vm.snackbarMessage.collectAsStateWithLifecycle()
    val importUiState by vm.importUiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMsg) {
        val msg = snackbarMsg
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearMessage()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

    var isPlayerExpanded by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var showImportSpotifyDialog by remember { mutableStateOf(false) }
    var trackForOptions by remember { mutableStateOf<Pair<Track, String?>?>(null) }
    var trackForAddToPlaylist by remember { mutableStateOf<Track?>(null) }

    BackHandler(enabled = isPlayerExpanded) {
        isPlayerExpanded = false
    }

    val tabs = remember {
        listOf(
            NavTab(ROUTE_HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
            NavTab(ROUTE_SEARCH, R.string.nav_search, Icons.Rounded.Search, Icons.Outlined.Search, "nav_search"),
            NavTab(ROUTE_LIBRARY, R.string.nav_library, Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_library"),
        )
    }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val playlists = (playlistsState as? UiState.Success)?.data.orEmpty()
    val hasMiniPlayer = playerState.currentTrack != null

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        val isExpandedScreen = maxWidth >= 700.dp

        Scaffold(
            containerColor = ObsidianVoid,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.statusBars,
            bottomBar = {
                if (!isExpandedScreen) {
                    Column(modifier = Modifier.background(SurfaceElevated1)) {
                        if (hasMiniPlayer) {
                            val currentTrack = playerState.currentTrack!!
                            MiniPlayerBar(
                                playerState = playerState,
                                isLiked = likedIds.contains(currentTrack.safeId),
                                onExpand = { isPlayerExpanded = true },
                                onTogglePlayPause = vm.player::togglePlayPause,
                                onToggleLike = { vm.toggleLike(currentTrack) },
                            )
                        }
                        NavigationBar(
                            containerColor = SurfaceElevated1,
                            contentColor = MistText,
                            tonalElevation = 0.dp,
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route ||
                                    (tab.route == ROUTE_LIBRARY && currentRoute.startsWith("playlist/"))
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CoralSignal,
                                        selectedTextColor = MistText,
                                        indicatorColor = SurfaceElevated3,
                                        unselectedIconColor = SecondaryText,
                                        unselectedTextColor = SecondaryText,
                                    ),
                                    modifier = Modifier.testTag(tab.testTag),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isExpandedScreen) {
                    NavigationRail(
                        containerColor = SurfaceElevated1,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route ||
                                (tab.route == ROUTE_LIBRARY && currentRoute.startsWith("playlist/"))
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CoralSignal,
                                    selectedTextColor = MistText,
                                    indicatorColor = SurfaceElevated3,
                                    unselectedIconColor = SecondaryText,
                                    unselectedTextColor = SecondaryText,
                                ),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                userDisplayName = userDisplayName,
                                userEmail = userEmail,
                                userPhotoUrl = userPhotoUrl,
                                trendingState = trendingState,
                                electronicState = electronicState,
                                hipHopState = hipHopState,
                                playlistsState = playlistsState,
                                likedIds = likedIds,
                                downloadedIds = downloadedIds,
                                downloadProgress = downloadProgress,
                                currentTrackId = playerState.currentTrack?.trackId,
                                isPlaying = playerState.isPlaying,
                                hasMiniPlayer = hasMiniPlayer,
                                onPlayTrack = { track, queue -> vm.player.playTrack(track, queue) },
                                onPlayShuffled = { vm.player.playQueueShuffled(it) },
                                onToggleLike = vm::toggleLike,
                                onDownloadClick = { track ->
                                    if (downloadedIds.contains(track.trackId)) vm.removeDownload(track.trackId)
                                    else vm.downloadTrack(track)
                                },
                                onMoreClick = { track -> trackForOptions = track to null },
                                onOpenPlaylist = { id -> navController.navigate("playlist/$id") },
                                onRetryCatalog = vm::loadHomeCatalog,
                                onSignOut = {
                                    vm.player.releasePlayer()
                                    performSignOut(scope)
                                },
                            )
                        }

                        composable(ROUTE_SEARCH) {
                            SearchScreen(
                                query = searchQuery,
                                searchState = searchState,
                                genres = vm.genreCategories,
                                likedIds = likedIds,
                                downloadedIds = downloadedIds,
                                downloadProgress = downloadProgress,
                                currentTrackId = playerState.currentTrack?.trackId,
                                isPlaying = playerState.isPlaying,
                                hasMiniPlayer = hasMiniPlayer,
                                onQueryChange = vm::onSearchQueryChanged,
                                onSubmitSearch = { vm.submitSearch() },
                                onGenreClick = vm::searchByGenre,
                                onPlayTrack = { track, queue -> vm.player.playTrack(track, queue) },
                                onToggleLike = vm::toggleLike,
                                onDownloadClick = { track ->
                                    if (downloadedIds.contains(track.trackId)) vm.removeDownload(track.trackId)
                                    else vm.downloadTrack(track)
                                },
                                onMoreClick = { track -> trackForOptions = track to null },
                            )
                        }

                        composable(ROUTE_LIBRARY) {
                            LibraryScreen(
                                playlistsState = playlistsState,
                                likedRecordsState = likedRecordsState,
                                downloads = downloads,
                                likedIds = likedIds,
                                downloadedIds = downloadedIds,
                                downloadProgress = downloadProgress,
                                currentTrackId = playerState.currentTrack?.trackId,
                                isPlaying = playerState.isPlaying,
                                hasMiniPlayer = hasMiniPlayer,
                                onCreatePlaylistClick = { showCreatePlaylistDialog = true },
                                onImportSpotifyClick = {
                                    vm.resetImportState()
                                    showImportSpotifyDialog = true
                                },
                                onOpenPlaylist = { id -> navController.navigate("playlist/$id") },
                                onPlayTrack = { track, queue -> vm.player.playTrack(track, queue) },
                                onToggleLike = vm::toggleLike,
                                onDownloadClick = { track ->
                                    if (downloadedIds.contains(track.trackId)) vm.removeDownload(track.trackId)
                                    else vm.downloadTrack(track)
                                },
                                onMoreClick = { track -> trackForOptions = track to null },
                            )
                        }

                        composable(
                            route = ROUTE_PLAYLIST,
                            arguments = listOf(navArgument("playlistId") { type = NavType.StringType }),
                        ) { entry ->
                            val playlistId = entry.arguments?.getString("playlistId") ?: return@composable
                            val customPl = playlists.firstOrNull { it.id == playlistId }
                            val tracksState: UiState<List<Track>> = when (playlistId) {
                                ROUTE_ID_LIKED -> when (val s = likedRecordsState) {
                                    is UiState.Loading -> UiState.Loading
                                    is UiState.Error -> UiState.Error(s.message)
                                    is UiState.Success -> UiState.Success(s.data.map { it.toTrack() })
                                }
                                ROUTE_ID_DOWNLOADED -> UiState.Success(downloads.map { it.toTrack() })
                                else -> {
                                    val recState by vm.observePlaylistTracks(playlistId).collectAsStateWithLifecycle()
                                    when (val s = recState) {
                                        is UiState.Loading -> UiState.Loading
                                        is UiState.Error -> UiState.Error(s.message)
                                        is UiState.Success -> UiState.Success(s.data.map { it.toTrack() })
                                    }
                                }
                            }

                            PlaylistDetailScreen(
                                playlistId = playlistId,
                                customPlaylist = customPl,
                                tracksState = tracksState,
                                likedIds = likedIds,
                                downloadedIds = downloadedIds,
                                downloadProgress = downloadProgress,
                                currentTrackId = playerState.currentTrack?.trackId,
                                isPlaying = playerState.isPlaying,
                                hasMiniPlayer = hasMiniPlayer,
                                onBack = { navController.popBackStack() },
                                onPlayTrack = { track, queue -> vm.player.playTrack(track, queue) },
                                onPlayShuffled = { vm.player.playQueueShuffled(it) },
                                onToggleLike = vm::toggleLike,
                                onDownloadClick = { track ->
                                    if (downloadedIds.contains(track.trackId)) vm.removeDownload(track.trackId)
                                    else vm.downloadTrack(track)
                                },
                                onMoreClick = { track, isCustom ->
                                    trackForOptions = track to if (isCustom) playlistId else null
                                },
                                onRenamePlaylist = { name, desc -> vm.renamePlaylist(playlistId, name, desc) },
                                onDeletePlaylist = {
                                    vm.deletePlaylist(playlistId) {
                                        navController.popBackStack()
                                    }
                                },
                            )
                        }
                    }

                    // Expanded tablet floating MiniPlayerBar
                    if (isExpandedScreen && hasMiniPlayer) {
                        val currentTrack = playerState.currentTrack!!
                        MiniPlayerBar(
                            playerState = playerState,
                            isLiked = likedIds.contains(currentTrack.safeId),
                            onExpand = { isPlayerExpanded = true },
                            onTogglePlayPause = vm.player::togglePlayPause,
                            onToggleLike = { vm.toggleLike(currentTrack) },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 24.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }

        // Full-screen Now Playing Player Overlay
        AnimatedVisibility(
            visible = isPlayerExpanded && playerState.currentTrack != null,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it }),
        ) {
            val currentTrack = playerState.currentTrack
            if (currentTrack != null) {
                NowPlayingScreen(
                    playerState = playerState,
                    isLiked = likedIds.contains(currentTrack.safeId),
                    isDownloaded = downloadedIds.contains(currentTrack.trackId),
                    downloadProgress = downloadProgress[currentTrack.trackId],
                    onDismiss = { isPlayerExpanded = false },
                    onTogglePlayPause = vm.player::togglePlayPause,
                    onNext = vm.player::next,
                    onPrevious = vm.player::previous,
                    onSeekTo = vm.player::seekTo,
                    onToggleShuffle = vm.player::toggleShuffle,
                    onCycleRepeat = vm.player::cycleRepeatMode,
                    onToggleLike = { vm.toggleLike(currentTrack) },
                    onDownloadClick = {
                        if (downloadedIds.contains(currentTrack.trackId)) vm.removeDownload(currentTrack.trackId)
                        else vm.downloadTrack(currentTrack)
                    },
                    onAddToPlaylist = { trackForAddToPlaylist = currentTrack },
                    onPlayQueueItem = { qTrack -> vm.player.playTrack(qTrack, playerState.queue) },
                )
            }
        }
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreatePlaylistDialog = false },
            onConfirm = { name, description ->
                val coverChoices = listOf("hero", "focus", "workout")
                val coverKey = coverChoices[playlists.size % coverChoices.size]
                vm.createPlaylist(name, description, coverKey)
                showCreatePlaylistDialog = false
            },
        )
    }

    if (showImportSpotifyDialog) {
        ImportSpotifyDialog(
            state = importUiState,
            onDismiss = {
                showImportSpotifyDialog = false
                vm.resetImportState()
            },
            onStartImport = { url, customName ->
                vm.importFromSpotifyLink(url, customName)
            },
            onOpenPlaylist = { playlistId ->
                showImportSpotifyDialog = false
                vm.resetImportState()
                navController.navigate("playlist/$playlistId")
            },
        )
    }

    trackForOptions?.let { (track, activePlaylistId) ->
        TrackOptionsSheet(
            track = track,
            isLiked = likedIds.contains(track.safeId),
            isDownloaded = downloadedIds.contains(track.trackId),
            onDismiss = { trackForOptions = null },
            onToggleLike = { vm.toggleLike(track) },
            onAddToPlaylist = { trackForAddToPlaylist = track },
            onAddToQueue = {
                vm.player.addToQueue(track)
                vm.showMessage("Dodano do kolejki")
            },
            onDownloadOrRemove = {
                if (downloadedIds.contains(track.trackId)) vm.removeDownload(track.trackId)
                else vm.downloadTrack(track)
            },
            onRemoveFromCurrentPlaylist = activePlaylistId?.let { plId ->
                { vm.removeTrackFromPlaylist(plId, track.trackId) }
            },
        )
    }

    trackForAddToPlaylist?.let { track ->
        AddToPlaylistSheet(
            playlists = playlists,
            onDismiss = { trackForAddToPlaylist = null },
            onSelectPlaylist = { playlist -> vm.addTrackToPlaylist(playlist, track) },
            onCreateNewPlaylist = { showCreatePlaylistDialog = true },
        )
    }
}
