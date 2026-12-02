package com.esiscom.music.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.esiscom.music.data.covers.coverUri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.esiscom.music.EsiscomApp
import com.esiscom.music.R
import com.esiscom.music.data.Track
import kotlinx.coroutines.launch

@Composable
fun TrackList(
    app: EsiscomApp,
    tracks: List<Track>,
    modifier: Modifier = Modifier.fillMaxSize(),
    header: (@Composable () -> Unit)? = null,
    onPlay: (Int) -> Unit,
    onRemove: ((Track) -> Unit)? = null,
) {
    val context = LocalContext.current
    val favoriteIds by app.userData.favoriteIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val playlists by app.userData.playlists.collectAsStateWithLifecycle(initialValue = emptyList())
    val playerState by app.player.state.collectAsStateWithLifecycle()
    val covers by app.userData.coverOverrides.collectAsStateWithLifecycle(initialValue = emptyMap())
    val scope = rememberCoroutineScope()
    var pendingTrack by remember { mutableStateOf<Track?>(null) }
    var coverTrack by remember { mutableStateOf<Track?>(null) }
    var detailsTrack by remember { mutableStateOf<Track?>(null) }

    LazyColumn(modifier = modifier) {
        if (header != null) {
            item { header() }
        }
        itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
            TrackRow(
                track = track,
                isFavorite = track.id in favoriteIds,
                isCurrent = track.id == playerState.mediaId,
                artwork = covers.coverUri(track.id) ?: track.artworkUri,
                isPlaying = playerState.isPlaying,
                onClick = { onPlay(index) },
                onToggleFavorite = {
                    scope.launch { app.userData.setFavorite(track.id, track.id !in favoriteIds) }
                },
                onAddToPlaylist = { pendingTrack = track },
                onPlayNext = { app.player.playNext(track) },
                onAddToQueue = { app.player.addToQueue(track) },
                onSearchCover = { coverTrack = track },
                onShare = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "audio/*"
                        putExtra(Intent.EXTRA_STREAM, track.uri)
                        putExtra(Intent.EXTRA_SUBJECT, track.title)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, track.title))
                },
                onDetails = { detailsTrack = track },
                onRemove = if (onRemove == null) null else ({ onRemove(track) }),
            )
        }
    }

    pendingTrack?.let { track ->
        AddToPlaylistDialog(
            playlists = playlists,
            onDismiss = { pendingTrack = null },
            onPick = { playlist ->
                scope.launch { app.userData.addToPlaylist(playlist.id, track.id) }
                pendingTrack = null
            },
        )
    }

    coverTrack?.let { track ->
        CoverPickerDialog(
            app = app,
            trackId = track.id,
            initialQuery = listOf(track.artist, track.title).filter { it.isNotBlank() }.joinToString(" "),
            titleOnlyQuery = track.title,
            hasCustomCover = track.id in covers,
            onDismiss = { coverTrack = null },
        )
    }

    detailsTrack?.let { track ->
        AlertDialog(
            onDismissRequest = { detailsTrack = null },
            title = { Text(stringResource(R.string.details_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailRow(stringResource(R.string.details_artist), track.artist.ifBlank { stringResource(R.string.unknown_artist) })
                    DetailRow(stringResource(R.string.details_album), track.album.ifBlank { stringResource(R.string.unknown_album) })
                    DetailRow(stringResource(R.string.details_duration), formatTime(track.durationMs))
                    if (track.folder.isNotBlank()) {
                        DetailRow(stringResource(R.string.details_folder), track.folder)
                    }
                    if (track.relativePath.isNotBlank()) {
                        DetailRow(stringResource(R.string.details_path), track.relativePath)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { detailsTrack = null }) {
                    Text(stringResource(R.string.action_done))
                }
            },
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun TrackRow(
    track: Track,
    artwork: Uri,
    isFavorite: Boolean,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onSearchCover: () -> Unit,
    onShare: () -> Unit,
    onDetails: () -> Unit,
    onRemove: (() -> Unit)?,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(14.dp))
            .let {
                if (isCurrent) {
                    it.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                } else {
                    it
                }
            }
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(
            uri = artwork,
            animated = isCurrent,
            playing = isPlaying,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(10.dp)),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title.ifBlank { stringResource(R.string.unknown_title) },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (isCurrent) MaterialTheme.colorScheme.secondary else Color.Unspecified,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track.artist.ifBlank { stringResource(R.string.unknown_artist) },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isCurrent) {
            PlayingBars(
                playing = isPlaying,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(width = 16.dp, height = 16.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        if (isFavorite) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = formatTime(track.durationMs),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.action_more))
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_play_next)) },
                onClick = {
                    menuOpen = false
                    onPlayNext()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_add_to_queue)) },
                onClick = {
                    menuOpen = false
                    onAddToQueue()
                },
            )
            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(
                            if (isFavorite) R.string.action_favorite_remove else R.string.action_favorite_add,
                        ),
                    )
                },
                onClick = {
                    menuOpen = false
                    onToggleFavorite()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_add_to_playlist)) },
                onClick = {
                    menuOpen = false
                    onAddToPlaylist()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.cover_search)) },
                onClick = {
                    menuOpen = false
                    onSearchCover()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_share)) },
                onClick = {
                    menuOpen = false
                    onShare()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_details)) },
                onClick = {
                    menuOpen = false
                    onDetails()
                },
            )
            if (onRemove != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_remove_from_playlist)) },
                    onClick = {
                        menuOpen = false
                        onRemove()
                    },
                )
            }
        }
    }
}
