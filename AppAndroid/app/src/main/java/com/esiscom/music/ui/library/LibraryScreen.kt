package com.esiscom.music.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.esiscom.music.EsiscomApp
import com.esiscom.music.R
import com.esiscom.music.data.LibrarySort
import com.esiscom.music.data.Track
import com.esiscom.music.data.covers.coverUri
import com.esiscom.music.ui.components.Artwork
import com.esiscom.music.ui.components.CenteredMessage
import com.esiscom.music.ui.components.ScreenHeader
import com.esiscom.music.ui.components.TrackList

private enum class LibraryTab(val labelRes: Int) {
    SONGS(R.string.library_tab_songs),
    ALBUMS(R.string.library_tab_albums),
    ARTISTS(R.string.library_tab_artists),
    FOLDERS(R.string.library_tab_folders),
}

private data class TrackGroup(
    val name: String,
    val subtitle: String,
    val tracks: List<Track>,
    val coverTrack: Track,
)

@Composable
fun LibraryScreen(app: EsiscomApp) {
    val tracks by app.library.tracks.collectAsStateWithLifecycle()
    val loading by app.library.loading.collectAsStateWithLifecycle()
    val covers by app.userData.coverOverrides.collectAsStateWithLifecycle(initialValue = emptyMap())
    val playCounts by app.userData.playCounts.collectAsStateWithLifecycle(initialValue = emptyMap())
    val sort by app.libraryFilter.sort.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(LibraryTab.SONGS) }
    var selectedGroupName by rememberSaveable { mutableStateOf<String?>(null) }
    var pickingSort by remember { mutableStateOf(false) }

    val sortedTracks = remember(tracks, sort, playCounts) {
        when (sort) {
            LibrarySort.TITLE_ASC -> tracks.sortedBy { it.title.lowercase() }
            LibrarySort.DATE_ADDED_DESC -> tracks.sortedByDescending { it.dateAdded }
            LibrarySort.ARTIST_ASC -> tracks.sortedWith(
                compareBy<Track> { it.artist.lowercase() }.thenBy { it.title.lowercase() },
            )
            LibrarySort.DURATION_DESC -> tracks.sortedByDescending { it.durationMs }
            LibrarySort.MOST_PLAYED -> tracks.sortedWith(
                compareByDescending<Track> { playCounts[it.id] ?: 0 }.thenBy { it.title.lowercase() },
            )
        }
    }

    when {
        tracks.isEmpty() && loading -> CenteredMessage(stringResource(R.string.library_loading))
        tracks.isEmpty() -> CenteredMessage(stringResource(R.string.library_empty))
        else -> {
            val unknownAlbum = stringResource(R.string.unknown_album)
            val unknownArtist = stringResource(R.string.unknown_artist)

            val groups = remember(tracks, selectedTab, unknownAlbum, unknownArtist) {
                when (selectedTab) {
                    LibraryTab.SONGS -> emptyList()
                    LibraryTab.ALBUMS -> tracks.groupBy { it.album.ifBlank { unknownAlbum } }
                        .entries.sortedBy { it.key.lowercase() }
                        .map { (name, list) ->
                            TrackGroup(
                                name = name,
                                subtitle = list.first().artist.ifBlank { unknownArtist },
                                tracks = list,
                                coverTrack = list.first(),
                            )
                        }
                    LibraryTab.ARTISTS -> tracks.groupBy { it.artist.ifBlank { unknownArtist } }
                        .entries.sortedBy { it.key.lowercase() }
                        .map { (name, list) ->
                            TrackGroup(
                                name = name,
                                subtitle = "${list.size}",
                                tracks = list,
                                coverTrack = list.first(),
                            )
                        }
                    LibraryTab.FOLDERS -> tracks.groupBy { it.folder.ifBlank { "/" } }
                        .entries.sortedBy { it.key.lowercase() }
                        .map { (name, list) ->
                            TrackGroup(
                                name = name,
                                subtitle = "${list.size}",
                                tracks = list,
                                coverTrack = list.first(),
                            )
                        }
                }
            }

            val activeGroup = selectedGroupName?.let { name ->
                groups.firstOrNull { it.name == name }
            }

            if (activeGroup != null) {
                BackHandler { selectedGroupName = null }
                Column(modifier = Modifier.fillMaxSize()) {
                    ScreenHeader(title = activeGroup.name, onBack = { selectedGroupName = null })
                    TrackList(
                        app = app,
                        tracks = activeGroup.tracks,
                        onPlay = { index -> app.player.playTracks(activeGroup.tracks, index) },
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LibraryTab.entries.forEach { tab ->
                            FilterChip(
                                selected = selectedTab == tab,
                                onClick = {
                                    selectedTab = tab
                                    selectedGroupName = null
                                },
                                label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                            )
                        }
                    }

                    if (selectedTab == LibraryTab.SONGS) {
                        TrackList(
                            app = app,
                            tracks = sortedTracks,
                            header = {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.library_count, sortedTracks.size),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    TextButton(onClick = { pickingSort = true }) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Sort,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(sort.labelRes()))
                                    }
                                }
                            },
                            onPlay = { index -> app.player.playTracks(sortedTracks, index) },
                        )
                    } else {
                        val icon: ImageVector = when (selectedTab) {
                            LibraryTab.ALBUMS -> Icons.Filled.Album
                            LibraryTab.ARTISTS -> Icons.Filled.Person
                            else -> Icons.Filled.Folder
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            items(groups, key = { it.name }) { group ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { selectedGroupName = group.name }
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (selectedTab == LibraryTab.ALBUMS) {
                                        val artShape = RoundedCornerShape(10.dp)
                                        Artwork(
                                            uri = covers.coverUri(group.coverTrack.id) ?: group.coverTrack.artworkUri,
                                            shape = artShape,
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(artShape),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .padding(8.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = group.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val countText = stringResource(R.string.library_count, group.tracks.size)
                                        val sub = if (selectedTab == LibraryTab.ALBUMS) {
                                            "${group.subtitle} · $countText"
                                        } else {
                                            countText
                                        }
                                        Text(
                                            text = sub,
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
                }
            }
        }
    }

    if (pickingSort) {
        AlertDialog(
            onDismissRequest = { pickingSort = false },
            title = { Text(stringResource(R.string.sort_title)) },
            text = {
                Column {
                    LibrarySort.entries.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    app.libraryFilter.setSort(option)
                                    pickingSort = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = sort == option, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(option.labelRes()), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingSort = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

private fun LibrarySort.labelRes(): Int = when (this) {
    LibrarySort.TITLE_ASC -> R.string.sort_title_asc
    LibrarySort.DATE_ADDED_DESC -> R.string.sort_date_added
    LibrarySort.ARTIST_ASC -> R.string.sort_artist
    LibrarySort.DURATION_DESC -> R.string.sort_duration
    LibrarySort.MOST_PLAYED -> R.string.sort_most_played
}
