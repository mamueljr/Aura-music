package com.esiscom.music.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LibraryRepository(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private val _tracks = MutableStateFlow<List<Track>>(emptyList())
    val tracks: StateFlow<List<Track>> = _tracks.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private var loaded = false

    fun ensureLoaded() {
        if (!loaded) reload()
    }

    fun reload() {
        if (_loading.value) return
        scope.launch {
            _loading.value = true
            _tracks.value = MediaStoreScanner.scan(context)
            loaded = true
            _loading.value = false
        }
    }
}
