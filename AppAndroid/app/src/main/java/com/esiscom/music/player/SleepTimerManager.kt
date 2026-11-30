package com.esiscom.music.player

import android.os.SystemClock
import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Service-backed sleep timer so countdowns survive Activity destruction and avoid Doze drift
 * by tracking target time with [SystemClock.elapsedRealtime].
 */
object SleepTimerManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var job: Job? = null
    private var attachedPlayer: Player? = null

    private val _remainingMs = MutableStateFlow<Long?>(null)
    val remainingMs: StateFlow<Long?> = _remainingMs.asStateFlow()

    fun attach(player: Player) {
        attachedPlayer = player
    }

    fun detach() {
        job?.cancel()
        job = null
        attachedPlayer?.volume = 1f
        attachedPlayer = null
        _remainingMs.value = null
    }

    fun setTimer(minutes: Int?) {
        job?.cancel()
        if (minutes == null || minutes <= 0) {
            _remainingMs.value = null
            attachedPlayer?.volume = 1f
            return
        }
        val totalMs = minutes * 60_000L
        val targetElapsedMs = SystemClock.elapsedRealtime() + totalMs
        _remainingMs.value = totalMs
        job = scope.launch {
            while (true) {
                val remaining = targetElapsedMs - SystemClock.elapsedRealtime()
                if (remaining <= 0L) break
                _remainingMs.value = remaining
                if (remaining in 1L..3_000L) {
                    attachedPlayer?.volume = (remaining / 3_000f).coerceIn(0.05f, 1f)
                }
                delay(minOf(1_000L, remaining))
            }
            attachedPlayer?.pause()
            attachedPlayer?.volume = 1f
            _remainingMs.value = null
        }
    }
}
