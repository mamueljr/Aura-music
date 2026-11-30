package com.esiscom.music.player

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Levels(
    val bass: Float = 0f,
    val mid: Float = 0f,
    val treble: Float = 0f,
)

object AudioAnalysis {
    private val _levels = MutableStateFlow(Levels())
    val levels: StateFlow<Levels> = _levels.asStateFlow()

    val hasObservers: Boolean
        get() = _levels.subscriptionCount.value > 0

    fun publish(levels: Levels) {
        _levels.value = levels
    }
}
