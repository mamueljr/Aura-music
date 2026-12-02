package com.esiscom.music.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class CoverStyle { BARS, EQUALIZER, PULSE, VINYL }

enum class ThemeMode { SYSTEM, DARK, LIGHT }

class VisualPrefs(context: Context) {

    private val prefs = context.getSharedPreferences("visual_prefs", Context.MODE_PRIVATE)
    private val _style = MutableStateFlow(loadStyle())
    val style: StateFlow<CoverStyle> = _style.asStateFlow()

    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    fun setStyle(style: CoverStyle) {
        prefs.edit().putString(KEY_STYLE, style.name).apply()
        _style.value = style
    }

    fun cycleStyle() {
        val all = CoverStyle.entries
        setStyle(all[(all.indexOf(_style.value) + 1) % all.size])
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _themeMode.value = mode
    }

    private fun loadStyle(): CoverStyle {
        val saved = prefs.getString(KEY_STYLE, null)
        return CoverStyle.entries.firstOrNull { it.name == saved } ?: CoverStyle.BARS
    }

    private fun loadThemeMode(): ThemeMode {
        val saved = prefs.getString(KEY_THEME, null)
        return ThemeMode.entries.firstOrNull { it.name == saved } ?: ThemeMode.SYSTEM
    }

    private companion object {
        const val KEY_STYLE = "cover_style"
        const val KEY_THEME = "theme_mode"
    }
}
