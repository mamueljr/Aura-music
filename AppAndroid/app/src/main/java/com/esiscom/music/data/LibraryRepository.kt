package com.esiscom.music.data

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LibraryRepository(
    private val context: Context,
    private val scope: CoroutineScope,
    private val filterPrefs: LibraryFilterPrefs,
) {
    private val _allTracks = MutableStateFlow<List<Track>>(emptyList())

    private val _tracks = MutableStateFlow<List<Track>>(emptyList())
    val tracks: StateFlow<List<Track>> = _tracks.asStateFlow()

    private val _folders = MutableStateFlow<List<FolderSummary>>(emptyList())
    val folders: StateFlow<List<FolderSummary>> = _folders.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private var loaded = false
    private var observing = false
    private var debounceJob: Job? = null

    init {
        scope.launch {
            filterPrefs.config.collect { config ->
                applyFilter(_allTracks.value, config)
            }
        }
    }

    private val mediaObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            debounceJob?.cancel()
            debounceJob = scope.launch {
                delay(500L)
                reload()
            }
        }
    }

    fun ensureLoaded() {
        registerObserver()
        if (!loaded) reload()
    }

    fun reload() {
        if (_loading.value) return
        scope.launch {
            _loading.value = true
            val scanned = MediaStoreScanner.scanAll(context)
            _allTracks.value = scanned
            applyFilter(scanned, filterPrefs.config.value)
            loaded = true
            _loading.value = false
        }
    }

    private fun applyFilter(all: List<Track>, config: LibraryFilterConfig) {
        _tracks.value = all.filter { AudioFilter.shouldInclude(it, config) }
        _folders.value = AudioFilter.summarizeFolders(all, config)
    }

    private fun registerObserver() {
        if (observing) return
        observing = true
        try {
            context.contentResolver.registerContentObserver(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                mediaObserver,
            )
        } catch (_: Exception) {
            observing = false
        }
    }
}
