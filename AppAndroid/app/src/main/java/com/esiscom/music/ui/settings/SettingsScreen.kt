package com.esiscom.music.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.esiscom.music.BuildConfig
import com.esiscom.music.EsiscomApp
import com.esiscom.music.R
import com.esiscom.music.data.CoverStyle
import com.esiscom.music.data.ThemeMode
import com.esiscom.music.ui.components.BigButton
import com.esiscom.music.ui.components.ListCard

@Composable
fun SettingsScreen(app: EsiscomApp, onOpenAbout: () -> Unit) {
    val coverStyle by app.visualPrefs.style.collectAsStateWithLifecycle()
    val themeMode by app.visualPrefs.themeMode.collectAsStateWithLifecycle()
    val filterConfig by app.libraryFilter.config.collectAsStateWithLifecycle()
    val folders by app.library.folders.collectAsStateWithLifecycle()
    var pickingStyle by remember { mutableStateOf(false) }
    var pickingTheme by remember { mutableStateOf(false) }
    var pickingDuration by remember { mutableStateOf(false) }
    var pickingFolders by remember { mutableStateOf(false) }

    val enabledFolderCount = folders.count { it.enabled }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.tab_settings),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
        )
        ListCard(
            icon = Icons.Filled.FilterAlt,
            title = stringResource(R.string.settings_filter_non_music_title),
            subtitle = stringResource(R.string.settings_filter_non_music_subtitle),
            onClick = { app.libraryFilter.setExcludeNonMusicFolders(!filterConfig.excludeNonMusicFolders) },
            trailing = {
                Switch(
                    checked = filterConfig.excludeNonMusicFolders,
                    onCheckedChange = { app.libraryFilter.setExcludeNonMusicFolders(it) },
                )
            },
        )
        ListCard(
            icon = Icons.Filled.Timer,
            title = stringResource(R.string.settings_min_duration_title),
            subtitle = if (filterConfig.minDurationSec <= 0) {
                stringResource(R.string.settings_min_duration_off)
            } else {
                stringResource(R.string.settings_min_duration_sec, filterConfig.minDurationSec)
            },
            onClick = { pickingDuration = true },
        )
        ListCard(
            icon = Icons.Filled.Folder,
            title = stringResource(R.string.settings_folders_title),
            subtitle = stringResource(R.string.settings_folders_subtitle, enabledFolderCount, folders.size),
            onClick = { pickingFolders = true },
        )
        ListCard(
            icon = Icons.Filled.Brightness6,
            title = stringResource(R.string.settings_theme_title),
            subtitle = stringResource(themeMode.labelRes()),
            onClick = { pickingTheme = true },
        )
        ListCard(
            icon = Icons.Filled.GraphicEq,
            title = stringResource(R.string.settings_cover_style),
            subtitle = stringResource(coverStyle.labelRes()),
            onClick = { pickingStyle = true },
        )
        ListCard(
            icon = Icons.Filled.Info,
            title = stringResource(R.string.settings_version),
            subtitle = BuildConfig.VERSION_NAME,
            onClick = {},
        )
        ListCard(
            icon = Icons.Filled.Language,
            title = stringResource(R.string.settings_language_title),
            subtitle = stringResource(R.string.settings_language_subtitle),
            onClick = {},
        )
        ListCard(
            icon = Icons.Filled.Info,
            title = stringResource(R.string.settings_about_title),
            subtitle = stringResource(R.string.settings_about_subtitle),
            onClick = onOpenAbout,
        )
        BigButton(
            text = stringResource(R.string.settings_rescan),
            icon = Icons.Filled.Refresh,
            onClick = { app.library.reload() },
        )
    }

    if (pickingDuration) {
        val options = listOf(0, 15, 30, 60)
        AlertDialog(
            onDismissRequest = { pickingDuration = false },
            title = { Text(stringResource(R.string.settings_min_duration_title)) },
            text = {
                Column {
                    options.forEach { sec ->
                        val label = if (sec == 0) {
                            stringResource(R.string.settings_min_duration_off)
                        } else {
                            stringResource(R.string.settings_min_duration_sec, sec)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    app.libraryFilter.setMinDurationSec(sec)
                                    pickingDuration = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = filterConfig.minDurationSec == sec, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingDuration = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (pickingFolders) {
        AlertDialog(
            onDismissRequest = { pickingFolders = false },
            title = { Text(stringResource(R.string.settings_folders_title)) },
            text = {
                if (folders.isEmpty()) {
                    Text(stringResource(R.string.settings_folders_empty))
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                    ) {
                        items(folders, key = { it.name }) { folder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        app.libraryFilter.setFolderEnabled(
                                            folder = folder.name,
                                            enabled = !folder.enabled,
                                            isNonMusicByDefault = folder.isNonMusicByDefault,
                                        )
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = folder.enabled,
                                    onCheckedChange = { checked ->
                                        app.libraryFilter.setFolderEnabled(
                                            folder = folder.name,
                                            enabled = checked,
                                            isNonMusicByDefault = folder.isNonMusicByDefault,
                                        )
                                    },
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(folder.name, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        text = stringResource(R.string.settings_folders_count, folder.trackCount),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingFolders = false }) {
                    Text(stringResource(R.string.action_done))
                }
            },
        )
    }

    if (pickingStyle) {
        AlertDialog(
            onDismissRequest = { pickingStyle = false },
            title = { Text(stringResource(R.string.settings_cover_style)) },
            text = {
                Column {
                    CoverStyle.entries.forEach { style ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    app.visualPrefs.setStyle(style)
                                    pickingStyle = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = style == coverStyle, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(style.labelRes()), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingStyle = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (pickingTheme) {
        AlertDialog(
            onDismissRequest = { pickingTheme = false },
            title = { Text(stringResource(R.string.settings_theme_title)) },
            text = {
                Column {
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    app.visualPrefs.setThemeMode(mode)
                                    pickingTheme = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = mode == themeMode, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(mode.labelRes()), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingTheme = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

private fun CoverStyle.labelRes(): Int = when (this) {
    CoverStyle.BARS -> R.string.style_bars
    CoverStyle.EQUALIZER -> R.string.style_equalizer
    CoverStyle.PULSE -> R.string.style_pulse
    CoverStyle.VINYL -> R.string.style_vinyl
}

private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.DARK -> R.string.theme_dark
    ThemeMode.LIGHT -> R.string.theme_light
}
