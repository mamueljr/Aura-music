package com.esiscom.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.esiscom.music.EsiscomApp
import com.esiscom.music.R
import com.esiscom.music.data.covers.autoCover
import com.esiscom.music.data.covers.coverUri
import com.esiscom.music.ui.about.AboutScreen
import com.esiscom.music.ui.components.LocalCoverStyle
import com.esiscom.music.ui.home.HomeScreen
import com.esiscom.music.ui.library.LibraryScreen
import com.esiscom.music.ui.player.MiniPlayer
import com.esiscom.music.ui.player.NowPlayingScreen
import com.esiscom.music.ui.playlists.FavoritesScreen
import com.esiscom.music.ui.playlists.PlaylistDetailScreen
import com.esiscom.music.ui.playlists.PlaylistsScreen
import com.esiscom.music.ui.search.SearchScreen
import com.esiscom.music.ui.settings.SettingsScreen
import kotlinx.coroutines.delay

private enum class Tab(val route: String, val labelRes: Int, val icon: ImageVector) {
    Home("home", R.string.tab_home, Icons.Filled.Home),
    Library("library", R.string.tab_library, Icons.AutoMirrored.Filled.List),
    Search("search", R.string.tab_search, Icons.Filled.Search),
    Playlists("playlists", R.string.tab_playlists, Icons.AutoMirrored.Filled.PlaylistPlay),
    Settings("settings", R.string.tab_settings, Icons.Filled.Settings),
}

private const val FAVORITES_ROUTE = "favorites"
private const val PLAYLIST_ROUTE = "playlist"
private const val ABOUT_ROUTE = "about"

@Composable
fun EsiscomScaffold() {
    val app = LocalContext.current.applicationContext as EsiscomApp
    val coverStyle by app.visualPrefs.style.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalCoverStyle provides coverStyle) {
        PermissionGate(app) {
            MainScaffold(app)
        }
    }
}

@Composable
private fun MainScaffold(app: EsiscomApp) {
    val playerState by app.player.state.collectAsStateWithLifecycle()
    val coverOverrides by app.userData.coverOverrides.collectAsStateWithLifecycle(initialValue = emptyMap())
    val attemptedCovers = remember { mutableSetOf<Long>() }
    val recordedTrack = remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(playerState.mediaId, playerState.isPlaying) {
        val id = playerState.mediaId ?: return@LaunchedEffect
        if (!playerState.isPlaying || recordedTrack.value == id) return@LaunchedEffect
        val thresholdMs = if (playerState.durationMs in 1L..30_000L) {
            (playerState.durationMs / 2L).coerceAtLeast(2_000L)
        } else {
            15_000L
        }
        delay(thresholdMs)
        app.userData.recordPlay(id)
        recordedTrack.value = id
    }

    LaunchedEffect(playerState.mediaId) {
        val id = playerState.mediaId ?: return@LaunchedEffect
        val title = playerState.title ?: return@LaunchedEffect
        if (id in attemptedCovers || id in coverOverrides) return@LaunchedEffect
        attemptedCovers += id
        autoCover(app, app.userData, id, title, playerState.artist.orEmpty())
    }
    var nowPlayingOpen by rememberSaveable { mutableStateOf(false) }
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            bottomBar = {
                Column {
                    AnimatedVisibility(
                        visible = playerState.title != null,
                        enter = expandVertically(tween(260)) + fadeIn(tween(260)),
                        exit = shrinkVertically(tween(200)) + fadeOut(tween(200)),
                    ) {
                        MiniPlayer(
                            state = playerState,
                            artwork = coverOverrides.coverUri(playerState.mediaId) ?: playerState.artworkUri,
                            currentPositionMs = { app.player.currentPositionMs() },
                            onOpen = { nowPlayingOpen = true },
                            onToggle = { app.player.togglePlayPause() },
                            onNext = { app.player.next() },
                            onPrevious = { app.player.previous() },
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                    ) {
                        Tab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = tab.isSelectedFor(currentRoute),
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = null, modifier = Modifier.size(24.dp)) },
                                label = {
                                    Text(
                                        stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.secondary,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }
            },
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = Tab.Home.route,
                modifier = Modifier.padding(padding),
            ) {
                composable(Tab.Home.route) { HomeScreen(app) }
                composable(Tab.Library.route) { LibraryScreen(app) }
                composable(Tab.Search.route) { SearchScreen(app) }
                composable(Tab.Playlists.route) {
                    PlaylistsScreen(
                        app = app,
                        onOpenPlaylist = { id -> navController.navigate("$PLAYLIST_ROUTE/$id") },
                        onOpenFavorites = { navController.navigate(FAVORITES_ROUTE) },
                    )
                }
                composable(FAVORITES_ROUTE) {
                    FavoritesScreen(app = app, onBack = { navController.popBackStack() })
                }
                composable(
                    route = "$PLAYLIST_ROUTE/{playlistId}",
                    arguments = listOf(navArgument("playlistId") { type = NavType.LongType }),
                ) { entry ->
                    PlaylistDetailScreen(
                        app = app,
                        playlistId = entry.arguments?.getLong("playlistId") ?: 0L,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Tab.Settings.route) {
                    SettingsScreen(app = app, onOpenAbout = { navController.navigate(ABOUT_ROUTE) })
                }
                composable(ABOUT_ROUTE) {
                    AboutScreen(onBack = { navController.popBackStack() })
                }
            }
        }

        AnimatedVisibility(
            visible = nowPlayingOpen && playerState.title != null,
            modifier = Modifier.fillMaxSize(),
            enter = slideInVertically(animationSpec = tween(380), initialOffsetY = { it }) + fadeIn(tween(260)),
            exit = slideOutVertically(animationSpec = tween(300), targetOffsetY = { it }) + fadeOut(tween(220)),
        ) {
            BackHandler { nowPlayingOpen = false }
            NowPlayingScreen(app = app, onClose = { nowPlayingOpen = false })
        }
    }
}

private fun Tab.isSelectedFor(route: String?): Boolean = when {
    route == null -> false
    this == Tab.Playlists -> route == this.route || route == FAVORITES_ROUTE || route.startsWith("$PLAYLIST_ROUTE/")
    else -> route == this.route
}
