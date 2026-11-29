package com.esiscom.music.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.esiscom.music.BuildConfig
import com.esiscom.music.EsiscomApp
import com.esiscom.music.R
import com.esiscom.music.data.CoverStyle
import com.esiscom.music.ui.components.BigButton
import com.esiscom.music.ui.components.ListCard

@Composable
fun SettingsScreen(app: EsiscomApp, onOpenAbout: () -> Unit) {
    val coverStyle by app.visualPrefs.style.collectAsState()
    var pickingStyle by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.tab_settings),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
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
}

private fun CoverStyle.labelRes(): Int = when (this) {
    CoverStyle.BARS -> R.string.style_bars
    CoverStyle.EQUALIZER -> R.string.style_equalizer
    CoverStyle.PULSE -> R.string.style_pulse
    CoverStyle.VINYL -> R.string.style_vinyl
}
