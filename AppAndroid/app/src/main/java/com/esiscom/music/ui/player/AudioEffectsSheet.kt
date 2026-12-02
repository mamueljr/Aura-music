package com.esiscom.music.ui.player

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.esiscom.music.EsiscomApp
import com.esiscom.music.R
import com.esiscom.music.player.AudioEffectsManager
import com.esiscom.music.ui.components.formatTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioEffectsSheet(
    app: EsiscomApp,
    onDismiss: () -> Unit,
) {
    val eqState by AudioEffectsManager.state.collectAsStateWithLifecycle()
    val sleepRemaining by app.player.sleepTimerRemainingMs.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.audio_effects_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )

            // Sleep Timer section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.sleep_timer_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                sleepRemaining?.let { remaining ->
                    Text(
                        text = formatTime(remaining),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = sleepRemaining == null,
                    onClick = { app.player.setSleepTimer(null) },
                    label = { Text(stringResource(R.string.sleep_timer_off)) },
                )
                listOf(15, 30, 45, 60).forEach { mins ->
                    FilterChip(
                        selected = false,
                        onClick = { app.player.setSleepTimer(mins) },
                        label = { Text(stringResource(R.string.sleep_timer_minutes, mins)) },
                    )
                }
            }

            HorizontalDivider()

            // Playback Speed & Skip Silence
            Text(
                text = stringResource(R.string.playback_speed_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                    val label = if (speed == 1.0f) "1.0x" else "${speed}x"
                    FilterChip(
                        selected = kotlin.math.abs(eqState.playbackSpeed - speed) < 0.01f,
                        onClick = { AudioEffectsManager.setPlaybackSpeed(speed) },
                        label = { Text(label) },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.skip_silence_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Switch(
                    checked = eqState.skipSilence,
                    onCheckedChange = { AudioEffectsManager.setSkipSilence(it) },
                )
            }

            HorizontalDivider()

            // Crossfade section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.crossfade_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Switch(
                    checked = eqState.crossfadeEnabled,
                    onCheckedChange = { AudioEffectsManager.setCrossfadeEnabled(it) },
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(5, 7, 9, 11, 15).forEach { sec ->
                    FilterChip(
                        selected = eqState.crossfadeSeconds == sec,
                        enabled = eqState.crossfadeEnabled,
                        onClick = { AudioEffectsManager.setCrossfadeSeconds(sec) },
                        label = { Text(stringResource(R.string.crossfade_seconds, sec)) },
                    )
                }
            }

            if (eqState.available) {
                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.eq_enable),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Switch(
                        checked = eqState.enabled,
                        onCheckedChange = { AudioEffectsManager.setEnabled(it) },
                    )
                }

                if (eqState.presets.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        eqState.presets.forEachIndexed { idx, name ->
                            FilterChip(
                                selected = eqState.activePreset == idx,
                                enabled = eqState.enabled,
                                onClick = { AudioEffectsManager.usePreset(idx.toShort()) },
                                label = { Text(name) },
                            )
                        }
                    }
                }

                eqState.bands.forEach { band ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${band.label} Hz",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth(0.2f),
                        )
                        Slider(
                            value = band.levelMb.toFloat(),
                            enabled = eqState.enabled,
                            onValueChange = { AudioEffectsManager.setBandLevel(band.index, it.toInt().toShort()) },
                            valueRange = eqState.minLevelMb.toFloat()..eqState.maxLevelMb.toFloat(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if (eqState.bassAvailable) {
                    Text(
                        text = stringResource(R.string.eq_bass_boost),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Slider(
                        value = eqState.bassStrength.toFloat(),
                        enabled = eqState.enabled,
                        onValueChange = { AudioEffectsManager.setBassStrength(it.toInt().toShort()) },
                        valueRange = 0f..1000f,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
