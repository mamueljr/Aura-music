package com.esiscom.music.ui.playlists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.esiscom.music.EsiscomApp
import com.esiscom.music.R
import com.esiscom.music.data.local.PlaylistEntity
import com.esiscom.music.ui.components.BigButton
import com.esiscom.music.ui.components.CenteredMessage
import com.esiscom.music.ui.components.ListCard
import com.esiscom.music.ui.components.NameDialog
import com.esiscom.music.ui.components.ScreenHeader
import com.esiscom.music.ui.components.TrackList
import kotlinx.coroutines.launch

@Composable
fun PlaylistsScreen(
    app: EsiscomApp,
    onOpenPlaylist: (Long) -> Unit,
    onOpenFavorites: () -> Unit,
) {
    val playlists by app.userData.playlists.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var creating by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<PlaylistEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.tab_playlists),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        item {
            ListCard(
                icon = Icons.Filled.Favorite,
                title = stringResource(R.string.tab_favorites),
                onClick = onOpenFavorites,
            )
        }
        item {
            BigButton(
                text = stringResource(R.string.playlists_new),
                icon = Icons.Filled.Add,
                onClick = { creating = true },
            )
        }
        if (playlists.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.playlists_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(playlists, key = { it.id }) { playlist ->
            ListCard(
                icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                title = playlist.name,
                onClick = { onOpenPlaylist(playlist.id) },
                trailing = {
                    Row {
                        IconButton(
                            onClick = { renaming = playlist },
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.action_rename))
                        }
                        IconButton(
                            onClick = { scope.launch { app.userData.deletePlaylist(playlist.id) } },
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.action_delete))
                        }
                    }
                },
            )
        }
    }

    if (creating) {
        NameDialog(
            title = stringResource(R.string.playlist_new_title),
            onDismiss = { creating = false },
            onConfirm = { name ->
                scope.launch { app.userData.createPlaylist(name) }
                creating = false
            },
        )
    }

    renaming?.let { target ->
        NameDialog(
            title = stringResource(R.string.playlist_rename_title),
            initialValue = target.name,
            confirmLabel = stringResource(R.string.action_save),
            onDismiss = { renaming = null },
            onConfirm = { newName ->
                scope.launch { app.userData.renamePlaylist(target.id, newName) }
                renaming = null
            },
        )
    }
}

@Composable
fun PlaylistDetailScreen(
    app: EsiscomApp,
    playlistId: Long,
    onBack: () -> Unit,
) {
    val playlist by app.userData.playlist(playlistId).collectAsState(initial = null)
    val trackIds by app.userData.playlistTrackIds(playlistId).collectAsState(initial = emptyList())
    val library by app.library.tracks.collectAsState()
    val scope = rememberCoroutineScope()

    val tracks = remember(trackIds, library) {
        val byId = library.associateBy { it.id }
        trackIds.mapNotNull { byId[it] }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = playlist?.name.orEmpty(),
            onBack = onBack,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BigButton(
                text = stringResource(R.string.action_play_all),
                icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                enabled = tracks.isNotEmpty(),
                modifier = Modifier.weight(1f),
                onClick = { app.player.playTracks(tracks, 0) },
            )
            BigButton(
                text = stringResource(R.string.action_shuffle),
                icon = Icons.Filled.Add,
                enabled = tracks.isNotEmpty(),
                modifier = Modifier.weight(1f),
                onClick = { app.player.playTracks(tracks, 0, shuffle = true) },
            )
        }
        Spacer(Modifier.height(16.dp))
        if (tracks.isEmpty()) {
            CenteredMessage(
                text = stringResource(R.string.playlist_empty),
                modifier = Modifier.weight(1f),
            )
        } else {
            TrackList(
                app = app,
                tracks = tracks,
                modifier = Modifier.weight(1f),
                onPlay = { index -> app.player.playTracks(tracks, index) },
                onRemove = { track ->
                    scope.launch { app.userData.removeFromPlaylist(playlistId, track.id) }
                },
            )
        }
    }
}

@Composable
fun FavoritesScreen(
    app: EsiscomApp,
    onBack: () -> Unit,
) {
    val favoriteIds by app.userData.favoriteIds.collectAsState(initial = emptySet())
    val library by app.library.tracks.collectAsState()
    val favorites = remember(favoriteIds, library) { library.filter { it.id in favoriteIds } }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.tab_favorites),
            onBack = onBack,
        )
        if (favorites.isEmpty()) {
            CenteredMessage(
                text = stringResource(R.string.favorites_empty),
                modifier = Modifier.weight(1f),
            )
        } else {
            TrackList(
                app = app,
                tracks = favorites,
                modifier = Modifier.weight(1f),
                onPlay = { index -> app.player.playTracks(favorites, index) },
            )
        }
    }
}
