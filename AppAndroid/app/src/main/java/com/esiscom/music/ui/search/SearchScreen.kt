package com.esiscom.music.ui.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.esiscom.music.EsiscomApp
import com.esiscom.music.R
import com.esiscom.music.ui.components.CenteredMessage
import com.esiscom.music.ui.components.TrackList

@Composable
fun SearchScreen(app: EsiscomApp) {
    val tracks by app.library.tracks.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }

    val results = remember(tracks, query) {
        val q = query.trim()
        if (q.isEmpty()) {
            emptyList()
        } else {
            tracks.filter { track ->
                track.title.contains(q, ignoreCase = true) ||
                    track.artist.contains(q, ignoreCase = true) ||
                    track.album.contains(q, ignoreCase = true)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.action_clear))
                    }
                }
            },
            textStyle = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        )

        when {
            query.isBlank() -> CenteredMessage(
                text = stringResource(R.string.search_prompt),
                modifier = Modifier.weight(1f),
            )
            results.isEmpty() -> CenteredMessage(
                text = stringResource(R.string.search_no_results),
                modifier = Modifier.weight(1f),
            )
            else -> TrackList(
                app = app,
                tracks = results,
                modifier = Modifier.weight(1f),
                onPlay = { index -> app.player.playTracks(results, index) },
            )
        }
    }
}
