package com.esiscom.music.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.esiscom.music.BuildConfig
import com.esiscom.music.EsiscomApp
import com.esiscom.music.R
import com.esiscom.music.ui.components.BigButton
import com.esiscom.music.ui.components.ListCard

@Composable
fun SettingsScreen(app: EsiscomApp) {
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
        BigButton(
            text = stringResource(R.string.settings_rescan),
            icon = Icons.Filled.Refresh,
            onClick = { app.library.reload() },
        )
        Text(
            text = stringResource(R.string.settings_about),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
