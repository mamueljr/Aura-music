package com.esiscom.music.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EqBand(
    val index: Short,
    val label: String,
    val levelMb: Short,
)

data class AudioEffectsState(
    val available: Boolean = false,
    val enabled: Boolean = false,
    val minLevelMb: Short = -1500,
    val maxLevelMb: Short = 1500,
    val bands: List<EqBand> = emptyList(),
    val presets: List<String> = emptyList(),
    val activePreset: Int = -1,
    val bassStrength: Short = 0,
)

object AudioEffectsManager {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var attachedSessionId: Int = 0

    private val _state = MutableStateFlow(AudioEffectsState())
    val state: StateFlow<AudioEffectsState> = _state.asStateFlow()

    fun attach(audioSessionId: Int) {
        if (audioSessionId == 0 || audioSessionId == attachedSessionId) return
        release()
        attachedSessionId = audioSessionId
        try {
            val eq = Equalizer(0, audioSessionId).apply { enabled = _state.value.enabled }
            val bass = BassBoost(0, audioSessionId).apply {
                enabled = _state.value.enabled
                if (strengthSupported) setStrength(_state.value.bassStrength)
            }
            equalizer = eq
            bassBoost = bass
            publish()
        } catch (_: Exception) {
            release()
            _state.value = AudioEffectsState(available = false)
        }
    }

    fun setEnabled(enabled: Boolean) {
        try {
            equalizer?.enabled = enabled
            bassBoost?.enabled = enabled
            _state.value = _state.value.copy(enabled = enabled)
        } catch (_: Exception) {
        }
    }

    fun setBandLevel(bandIndex: Short, levelMb: Short) {
        try {
            val eq = equalizer ?: return
            eq.setBandLevel(bandIndex, levelMb)
            _state.value = _state.value.copy(activePreset = -1)
            publish()
        } catch (_: Exception) {
        }
    }

    fun usePreset(presetIndex: Short) {
        try {
            val eq = equalizer ?: return
            eq.usePreset(presetIndex)
            _state.value = _state.value.copy(activePreset = presetIndex.toInt())
            publish()
        } catch (_: Exception) {
        }
    }

    fun setBassStrength(strength: Short) {
        try {
            val bb = bassBoost ?: return
            if (bb.strengthSupported) {
                bb.setStrength(strength.coerceIn(0, 1000))
                _state.value = _state.value.copy(bassStrength = bb.roundedStrength)
            }
        } catch (_: Exception) {
        }
    }

    fun release() {
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        try {
            bassBoost?.release()
        } catch (_: Exception) {
        }
        equalizer = null
        bassBoost = null
        attachedSessionId = 0
    }

    private fun publish() {
        val eq = equalizer ?: return
        val range = eq.bandLevelRange
        val bandCount = eq.numberOfBands
        val bands = (0 until bandCount).map { i ->
            val idx = i.toShort()
            val hz = eq.getCenterFreq(idx) / 1000
            val label = if (hz >= 1000) "${hz / 1000}k" else "$hz"
            EqBand(index = idx, label = label, levelMb = eq.getBandLevel(idx))
        }
        val presets = (0 until eq.numberOfPresets).map { eq.getPresetName(it.toShort()) }
        _state.value = AudioEffectsState(
            available = true,
            enabled = eq.enabled,
            minLevelMb = range[0],
            maxLevelMb = range[1],
            bands = bands,
            presets = presets,
            activePreset = _state.value.activePreset,
            bassStrength = bassBoost?.roundedStrength ?: 0,
        )
    }
}
