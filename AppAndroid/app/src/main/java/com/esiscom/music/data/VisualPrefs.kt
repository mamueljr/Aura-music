package com.esiscom.music.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class CoverStyle { BARS, EQUALIZER, PULSE, VINYL }

class VisualPrefs(context: Context) {

    private val prefs = context.getSharedPreferences("visual_prefs", Context.MODE_PRIVATE)
    private val _style = MutableStateFlow(load())
    val style: StateFlow<CoverStyle> = _style.asStateFlow()

    fun setStyle(style: CoverStyle) {
        prefs.edit().putString(KEY_STYLE, style.name).apply()
        _style.value = style
    }

    fun cycleStyle() {
        val all = CoverStyle.entries
        setStyle(all[(all.indexOf(_style.value) + 1) % all.size])
    }

    private fun load(): CoverStyle {
        val saved = prefs.getString(KEY_STYLE, null)
        return CoverStyle.entries.firstOrNull { it.name == saved } ?: CoverStyle.BARS
    }

    private companion object {
        const val KEY_STYLE = "cover_style"
    }
}
