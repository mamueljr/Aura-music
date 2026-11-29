package com.esiscom.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.esiscom.music.EsiscomApp
import com.esiscom.music.R
import com.esiscom.music.ui.home.HomeScreen
import com.esiscom.music.ui.library.LibraryScreen
import com.esiscom.music.ui.player.MiniPlayer
import com.esiscom.music.ui.player.NowPlayingScreen
import com.esiscom.music.ui.playlists.FavoritesScreen
import com.esiscom.music.ui.playlists.PlaylistDetailScreen
import com.esiscom.music.ui.playlists.PlaylistsScreen
import com.esiscom.music.ui.search.SearchScreen
import com.esiscom.music.ui.settings.SettingsScreen

private enum class Tab(val route: String, val labelRes: Int, val icon: ImageVector) {
    Home("home", R.string.tab_home, Icons.Filled.Home),
    Library("library", R.string.tab_library, Icons.AutoMirrored.Filled.List),
    Search("search", R.string.tab_search, Icons.Filled.Search),
    Playlists("playlists", R.string.tab_playlists, Icons.Filled.PlaylistPlay),
    Settings("settings", R.string.tab_settings, Icons.Filled.Settings),
}

private const val FAVORITES_ROUTE = "favorites"
private const val PLAYLIST_ROUTE = "playlist"

@Composable
fun EsiscomScaffold() {
    val app = LocalContext.current.applicationContext as EsiscomApp
    PermissionGate(app) {
        MainScaffold(app)
    }
}

@Composable
private fun MainScaffold(app: EsiscomApp) {
    val playerState by app.player.state.collectAsState()
    var nowPlayingOpen by rememberSaveable { mutableStateOf(false) }
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            bottomBar = {
                Column {
                    MiniPlayer(
                        state = playerState,
                        onOpen = { nowPlayingOpen = true },
                        onToggle = { app.player.togglePlayPause() },
                        onNext = { app.player.next() },
                    )
                    NavigationBar {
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
                                icon = { Icon(tab.icon, contentDescription = null, modifier = Modifier.size(28.dp)) },
                                label = { Text(stringResource(tab.labelRes), style = androidx.compose.material3.MaterialTheme.typography.labelLarge) },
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
                composable(Tab.Settings.route) { SettingsScreen(app) }
            }
        }

        if (nowPlayingOpen && playerState.title != null) {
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
