package com.esiscom.music.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.esiscom.music.EsiscomApp
import com.esiscom.music.R
import com.esiscom.music.ui.components.BigButton

@Composable
fun HomeScreen(app: EsiscomApp) {
    val tracks by app.library.tracks.collectAsState()
    val loading by app.library.loading.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.ic_esiscom_e),
                contentDescription = null,
                modifier = Modifier.size(44.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            text = if (loading && tracks.isEmpty()) {
                stringResource(R.string.library_loading)
            } else {
                stringResource(R.string.library_count, tracks.size)
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        BigButton(
            text = stringResource(R.string.action_play_all),
            icon = Icons.Filled.PlayArrow,
            enabled = tracks.isNotEmpty(),
            onClick = { app.player.playTracks(tracks, 0) },
        )
        BigButton(
            text = stringResource(R.string.action_shuffle),
            icon = Icons.Filled.Shuffle,
            enabled = tracks.isNotEmpty(),
            onClick = { app.player.playTracks(tracks, 0, shuffle = true) },
        )
    }
}
