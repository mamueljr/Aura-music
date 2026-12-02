package com.esiscom.music.player

import android.content.Context
import android.content.SharedPreferences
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
    val bassAvailable: Boolean = false,
    val enabled: Boolean = false,
    val minLevelMb: Short = -1500,
    val maxLevelMb: Short = 1500,
    val bands: List<EqBand> = emptyList(),
    val presets: List<String> = emptyList(),
    val activePreset: Int = -1,
    val bassStrength: Short = 0,
    val playbackSpeed: Float = 1.0f,
    val skipSilence: Boolean = false,
    val crossfadeEnabled: Boolean = false,
    val crossfadeSeconds: Int = 5,
)

object AudioEffectsManager {

    private const val PREFS_NAME = "esiscom_audio_effects"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_PRESET = "active_preset"
    private const val KEY_BASS = "bass_strength"
    private const val KEY_BAND_PREFIX = "band_"
    private const val KEY_SPEED = "playback_speed"
    private const val KEY_SKIP_SILENCE = "skip_silence"
    private const val KEY_CROSSFADE_ENABLED = "crossfade_enabled"
    private const val KEY_CROSSFADE_SECONDS = "crossfade_seconds"

    private var prefs: SharedPreferences? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var attachedSessionId: Int = 0

    private val _state = MutableStateFlow(AudioEffectsState())
    val state: StateFlow<AudioEffectsState> = _state.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = p
        val savedFadeSec = p.getInt(KEY_CROSSFADE_SECONDS, 5)
        _state.value = _state.value.copy(
            enabled = p.getBoolean(KEY_ENABLED, false),
            activePreset = p.getInt(KEY_PRESET, -1),
            bassStrength = p.getInt(KEY_BASS, 0).coerceIn(0, 1000).toShort(),
            playbackSpeed = p.getFloat(KEY_SPEED, 1.0f).coerceIn(0.5f, 2.0f),
            skipSilence = p.getBoolean(KEY_SKIP_SILENCE, false),
            crossfadeEnabled = p.getBoolean(KEY_CROSSFADE_ENABLED, false),
            crossfadeSeconds = if (savedFadeSec in listOf(5, 7, 9, 11, 15)) savedFadeSec else 5,
        )
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        prefs?.edit()?.putFloat(KEY_SPEED, clamped)?.apply()
        _state.value = _state.value.copy(playbackSpeed = clamped)
    }

    fun setSkipSilence(enabled: Boolean) {
        prefs?.edit()?.putBoolean(KEY_SKIP_SILENCE, enabled)?.apply()
        _state.value = _state.value.copy(skipSilence = enabled)
    }

    fun setCrossfadeEnabled(enabled: Boolean) {
        prefs?.edit()?.putBoolean(KEY_CROSSFADE_ENABLED, enabled)?.apply()
        _state.value = _state.value.copy(crossfadeEnabled = enabled)
    }

    fun setCrossfadeSeconds(seconds: Int) {
        val valid = if (seconds in listOf(5, 7, 9, 11, 15)) seconds else 5
        prefs?.edit()?.putInt(KEY_CROSSFADE_SECONDS, valid)?.apply()
        _state.value = _state.value.copy(crossfadeSeconds = valid)
    }

    fun attach(audioSessionId: Int) {
        if (audioSessionId == 0 || audioSessionId == attachedSessionId) return
        release()
        attachedSessionId = audioSessionId

        val desiredEnabled = _state.value.enabled
        val desiredPreset = _state.value.activePreset
        val desiredBass = _state.value.bassStrength

        equalizer = try {
            Equalizer(0, audioSessionId).apply {
                enabled = desiredEnabled
                if (desiredPreset in 0 until numberOfPresets) {
                    usePreset(desiredPreset.toShort())
                } else {
                    val range = bandLevelRange
                    val savedPrefs = prefs
                    if (savedPrefs != null) {
                        for (i in 0 until numberOfBands) {
                            val key = "$KEY_BAND_PREFIX$i"
                            if (savedPrefs.contains(key)) {
                                val lvl = savedPrefs.getInt(key, 0)
                                    .coerceIn(range[0].toInt(), range[1].toInt())
                                    .toShort()
                                setBandLevel(i.toShort(), lvl)
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
            null
        }

        bassBoost = try {
            BassBoost(0, audioSessionId).apply {
                enabled = desiredEnabled
                if (strengthSupported) {
                    setStrength(desiredBass.coerceIn(0, 1000))
                }
            }
        } catch (_: Exception) {
            null
        }

        publish()
    }

    fun setEnabled(enabled: Boolean) {
        try {
            equalizer?.enabled = enabled
        } catch (_: Exception) {
        }
        try {
            bassBoost?.enabled = enabled
        } catch (_: Exception) {
        }
        prefs?.edit()?.putBoolean(KEY_ENABLED, enabled)?.apply()
        _state.value = _state.value.copy(enabled = enabled)
    }

    fun setBandLevel(bandIndex: Short, levelMb: Short) {
        try {
            val eq = equalizer ?: return
            eq.setBandLevel(bandIndex, levelMb)
            prefs?.edit()
                ?.putInt(KEY_PRESET, -1)
                ?.putInt("$KEY_BAND_PREFIX$bandIndex", levelMb.toInt())
                ?.apply()
            _state.value = _state.value.copy(activePreset = -1)
            publish()
        } catch (_: Exception) {
        }
    }

    fun usePreset(presetIndex: Short) {
        try {
            val eq = equalizer ?: return
            eq.usePreset(presetIndex)
            prefs?.edit()?.putInt(KEY_PRESET, presetIndex.toInt())?.apply()
            _state.value = _state.value.copy(activePreset = presetIndex.toInt())
            publish()
        } catch (_: Exception) {
        }
    }

    fun setBassStrength(strength: Short) {
        try {
            val bb = bassBoost ?: return
            if (bb.strengthSupported) {
                val clamped = strength.coerceIn(0, 1000)
                bb.setStrength(clamped)
                val rounded = bb.roundedStrength
                prefs?.edit()?.putInt(KEY_BASS, rounded.toInt())?.apply()
                _state.value = _state.value.copy(bassStrength = rounded)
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
        val eq = equalizer
        val bb = bassBoost
        if (eq == null && bb == null) {
            _state.value = _state.value.copy(available = false, bassAvailable = false)
            return
        }
        val bands = if (eq != null) {
            val bandCount = eq.numberOfBands
            (0 until bandCount).map { i ->
                val idx = i.toShort()
                val hz = eq.getCenterFreq(idx) / 1000
                val label = if (hz >= 1000) "${hz / 1000}k" else "$hz"
                EqBand(index = idx, label = label, levelMb = eq.getBandLevel(idx))
            }
        } else {
            emptyList()
        }
        val range = eq?.bandLevelRange ?: shortArrayOf(-1500, 1500)
        val presets = if (eq != null) {
            (0 until eq.numberOfPresets).map { eq.getPresetName(it.toShort()) }
        } else {
            emptyList()
        }
        _state.value = _state.value.copy(
            available = eq != null || (bb?.strengthSupported == true),
            bassAvailable = bb?.strengthSupported == true,
            enabled = eq?.enabled ?: bb?.enabled ?: _state.value.enabled,
            minLevelMb = range[0],
            maxLevelMb = range[1],
            bands = bands,
            presets = presets,
            activePreset = _state.value.activePreset,
            bassStrength = bb?.roundedStrength ?: _state.value.bassStrength,
        )
    }
}
