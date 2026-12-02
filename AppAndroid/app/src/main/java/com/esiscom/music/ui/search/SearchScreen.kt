package com.esiscom.music.ui.search

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.esiscom.music.EsiscomApp
import com.esiscom.music.R
import com.esiscom.music.data.SearchUtils
import com.esiscom.music.ui.components.CenteredMessage
import com.esiscom.music.ui.components.TrackList

private const val SEARCH_PREFS = "search_history_prefs"
private const val KEY_HISTORY = "recent_queries"
private const val MAX_HISTORY = 8

private fun loadHistory(context: Context): List<String> {
    val raw = context.getSharedPreferences(SEARCH_PREFS, Context.MODE_PRIVATE)
        .getString(KEY_HISTORY, "")
        .orEmpty()
    return raw.split('\n').filter { it.isNotBlank() }
}

private fun saveHistory(context: Context, items: List<String>) {
    context.getSharedPreferences(SEARCH_PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_HISTORY, items.joinToString("\n"))
        .apply()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(app: EsiscomApp) {
    val context = LocalContext.current
    val tracks by app.library.tracks.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var history by remember { mutableStateOf(loadHistory(context)) }

    val recordQuery: (String) -> Unit = { raw ->
        val cleaned = raw.trim()
        if (cleaned.length >= 2) {
            val updated = (listOf(cleaned) + history.filterNot { it.equals(cleaned, ignoreCase = true) })
                .take(MAX_HISTORY)
            history = updated
            saveHistory(context, updated)
        }
    }

    val results = remember(tracks, query) {
        SearchUtils.filterTracks(tracks, query)
    }

    val topArtists = remember(tracks) {
        tracks.map { it.artist.trim() }
            .filter { it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(8)
            .map { it.key }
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
            query.isBlank() -> {
                if (history.isEmpty() && topArtists.isEmpty()) {
                    CenteredMessage(
                        text = stringResource(R.string.search_prompt),
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                    ) {
                        if (history.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.search_recent),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                TextButton(
                                    onClick = {
                                        history = emptyList()
                                        saveHistory(context, emptyList())
                                    },
                                ) {
                                    Text(stringResource(R.string.action_clear))
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                history.forEach { term ->
                                    AssistChip(
                                        onClick = { query = term },
                                        label = { Text(term) },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Filled.History,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                    )
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                        }

                        if (topArtists.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.search_top_artists),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                topArtists.forEach { artist ->
                                    AssistChip(
                                        onClick = {
                                            query = artist
                                            recordQuery(artist)
                                        },
                                        label = { Text(artist) },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Filled.Person,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            results.isEmpty() -> CenteredMessage(
                text = stringResource(R.string.search_no_results),
                modifier = Modifier.weight(1f),
            )
            else -> TrackList(
                app = app,
                tracks = results,
                modifier = Modifier.weight(1f),
                onPlay = { index ->
                    recordQuery(query)
                    app.player.playTracks(results, index)
                },
            )
        }
    }
}
