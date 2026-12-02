package com.esiscom.music.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.esiscom.music.EsiscomApp
import com.esiscom.music.R
import com.esiscom.music.data.Track
import com.esiscom.music.data.covers.coverUri
import com.esiscom.music.ui.components.Artwork

private data class HomeCollection(
    val name: String,
    val tracks: List<Track>,
    val coverTrack: Track,
)

@Composable
fun HomeScreen(app: EsiscomApp) {
    val tracks by app.library.tracks.collectAsStateWithLifecycle()
    val loading by app.library.loading.collectAsStateWithLifecycle()
    val playerState by app.player.state.collectAsStateWithLifecycle()
    val covers by app.userData.coverOverrides.collectAsStateWithLifecycle(initialValue = emptyMap())
    val recentIds by app.userData.recentTrackIds.collectAsStateWithLifecycle(initialValue = emptyList())
    val playCounts by app.userData.playCounts.collectAsStateWithLifecycle(initialValue = emptyMap())

    val recentTracks = remember(recentIds, tracks) {
        val byId = tracks.associateBy { it.id }
        recentIds.mapNotNull { byId[it] }
    }

    val mostPlayedTracks = remember(playCounts, tracks) {
        if (playCounts.isEmpty()) emptyList()
        else tracks.filter { (playCounts[it.id] ?: 0) > 0 }
            .sortedByDescending { playCounts[it.id] ?: 0 }
            .take(15)
    }

    val recentlyAddedTracks = remember(tracks) {
        tracks.filter { it.dateAdded > 0L }
            .sortedByDescending { it.dateAdded }
            .take(15)
    }

    val collections = remember(tracks) {
        val byFolder = tracks.groupBy { it.folder.ifBlank { "" } }
            .filterKeys { it.isNotBlank() }
        val grouped = if (byFolder.size > 1) {
            byFolder
        } else {
            tracks.groupBy { it.album.ifBlank { it.artist } }.filterKeys { it.isNotBlank() }
        }
        grouped.entries
            .sortedByDescending { it.value.size }
            .take(10)
            .map { (name, list) ->
                HomeCollection(name = name, tracks = list, coverTrack = list.first())
            }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.ic_esiscom_e),
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (loading && tracks.isEmpty()) {
                            stringResource(R.string.library_loading)
                        } else {
                            stringResource(R.string.library_count, tracks.size)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        playerState.title?.let { activeTitle ->
            item {
                val cardShape = RoundedCornerShape(20.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                                    MaterialTheme.colorScheme.surfaceVariant,
                                ),
                            ),
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.08f), cardShape)
                        .clickable { app.player.togglePlayPause() }
                        .padding(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val artShape = RoundedCornerShape(14.dp)
                        Artwork(
                            uri = covers.coverUri(playerState.mediaId) ?: playerState.artworkUri,
                            animated = true,
                            playing = playerState.isPlaying,
                            shape = artShape,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(artShape),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.now_playing).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = activeTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.basicMarquee(
                                    iterations = Int.MAX_VALUE,
                                    initialDelayMillis = 1_500,
                                    repeatDelayMillis = 2_000,
                                    velocity = 36.dp,
                                ),
                            )
                            Text(
                                text = playerState.artist ?: stringResource(R.string.unknown_artist),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = { app.player.playTracks(tracks, 0) },
                    enabled = tracks.isNotEmpty(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_play_all), fontWeight = FontWeight.SemiBold)
                }
                FilledTonalButton(
                    onClick = { app.player.playTracks(tracks, 0, shuffle = true) },
                    enabled = tracks.isNotEmpty(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                ) {
                    Icon(Icons.Filled.Shuffle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_shuffle), fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (recentTracks.isNotEmpty()) {
            item {
                TrackCarousel(
                    title = stringResource(R.string.home_recent),
                    items = recentTracks,
                    covers = covers,
                    subtitleFor = { it.artist.ifBlank { stringResource(R.string.unknown_artist) } },
                    onPick = { track ->
                        val idx = tracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                        app.player.playTracks(tracks, idx)
                    },
                )
            }
        }

        if (mostPlayedTracks.isNotEmpty()) {
            item {
                TrackCarousel(
                    title = stringResource(R.string.home_most_played),
                    items = mostPlayedTracks,
                    covers = covers,
                    subtitleFor = { track ->
                        val count = playCounts[track.id] ?: 0
                        stringResource(R.string.home_plays_count, count)
                    },
                    onPick = { track ->
                        val idx = mostPlayedTracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                        app.player.playTracks(mostPlayedTracks, idx)
                    },
                )
            }
        }

        if (recentlyAddedTracks.isNotEmpty()) {
            item {
                TrackCarousel(
                    title = stringResource(R.string.home_recently_added),
                    items = recentlyAddedTracks,
                    covers = covers,
                    subtitleFor = { it.artist.ifBlank { stringResource(R.string.unknown_artist) } },
                    onPick = { track ->
                        val idx = recentlyAddedTracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                        app.player.playTracks(recentlyAddedTracks, idx)
                    },
                )
            }
        }

        if (collections.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.home_groups),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            items(collections.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pair.forEach { group ->
                        val shape = RoundedCornerShape(16.dp)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(shape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                .clickable { app.player.playTracks(group.tracks, 0) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val artShape = RoundedCornerShape(10.dp)
                            Artwork(
                                uri = covers.coverUri(group.coverTrack.id) ?: group.coverTrack.artworkUri,
                                shape = artShape,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(artShape),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = group.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stringResource(R.string.library_count, group.tracks.size),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackCarousel(
    title: String,
    items: List<Track>,
    covers: Map<Long, String>,
    subtitleFor: @Composable (Track) -> String,
    onPick: (Track) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items, key = { it.id }) { track ->
                val cardShape = RoundedCornerShape(14.dp)
                Column(
                    modifier = Modifier
                        .width(124.dp)
                        .clip(cardShape)
                        .clickable { onPick(track) },
                ) {
                    Artwork(
                        uri = covers.coverUri(track.id) ?: track.artworkUri,
                        shape = cardShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(cardShape),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = track.title.ifBlank { stringResource(R.string.unknown_title) },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitleFor(track),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
