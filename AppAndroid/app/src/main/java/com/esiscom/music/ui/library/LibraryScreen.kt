package com.esiscom.music.ui.library

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.esiscom.music.EsiscomApp
import com.esiscom.music.R
import com.esiscom.music.ui.components.CenteredMessage
import com.esiscom.music.ui.components.TrackList

@Composable
fun LibraryScreen(app: EsiscomApp) {
    val tracks by app.library.tracks.collectAsState()
    val loading by app.library.loading.collectAsState()

    when {
        tracks.isEmpty() && loading -> CenteredMessage(stringResource(R.string.library_loading))
        tracks.isEmpty() -> CenteredMessage(stringResource(R.string.library_empty))
        else -> TrackList(
            app = app,
            tracks = tracks,
            header = {
                Text(
                    text = stringResource(R.string.library_count, tracks.size),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(16.dp),
                )
            },
            onPlay = { index -> app.player.playTracks(tracks, index) },
        )
    }
}
