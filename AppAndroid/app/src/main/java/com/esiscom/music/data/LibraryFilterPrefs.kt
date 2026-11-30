package com.esiscom.music.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class LibrarySort {
    TITLE_ASC,
    DATE_ADDED_DESC,
    ARTIST_ASC,
    DURATION_DESC,
    MOST_PLAYED,
}

class LibraryFilterPrefs(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _config = MutableStateFlow(load())
    val config: StateFlow<LibraryFilterConfig> = _config.asStateFlow()

    private val _sort = MutableStateFlow(loadSort())
    val sort: StateFlow<LibrarySort> = _sort.asStateFlow()

    fun setSort(sort: LibrarySort) {
        prefs.edit().putString(KEY_SORT, sort.name).apply()
        _sort.value = sort
    }

    fun setExcludeNonMusicFolders(exclude: Boolean) {
        prefs.edit().putBoolean(KEY_EXCLUDE_NON_MUSIC, exclude).apply()
        _config.value = _config.value.copy(excludeNonMusicFolders = exclude)
    }

    fun setMinDurationSec(seconds: Int) {
        val clamped = seconds.coerceAtLeast(0)
        prefs.edit().putInt(KEY_MIN_DURATION_SEC, clamped).apply()
        _config.value = _config.value.copy(minDurationSec = clamped)
    }

    fun setFolderEnabled(folder: String, enabled: Boolean, isNonMusicByDefault: Boolean) {
        val current = _config.value
        val excluded = current.excludedFolders.toMutableSet()
        val included = current.includedFolders.toMutableSet()
        if (enabled) {
            excluded.remove(folder)
            if (isNonMusicByDefault) included.add(folder) else included.remove(folder)
        } else {
            included.remove(folder)
            excluded.add(folder)
        }
        prefs.edit()
            .putStringSet(KEY_EXCLUDED_FOLDERS, excluded)
            .putStringSet(KEY_INCLUDED_FOLDERS, included)
            .apply()
        _config.value = current.copy(excludedFolders = excluded, includedFolders = included)
    }

    private fun load(): LibraryFilterConfig = LibraryFilterConfig(
        excludeNonMusicFolders = prefs.getBoolean(KEY_EXCLUDE_NON_MUSIC, true),
        minDurationSec = prefs.getInt(KEY_MIN_DURATION_SEC, 30),
        excludedFolders = prefs.getStringSet(KEY_EXCLUDED_FOLDERS, emptySet())?.toSet() ?: emptySet(),
        includedFolders = prefs.getStringSet(KEY_INCLUDED_FOLDERS, emptySet())?.toSet() ?: emptySet(),
    )

    private fun loadSort(): LibrarySort {
        val saved = prefs.getString(KEY_SORT, null)
        return LibrarySort.entries.firstOrNull { it.name == saved } ?: LibrarySort.TITLE_ASC
    }

    private companion object {
        const val PREFS_NAME = "library_filter_prefs"
        const val KEY_EXCLUDE_NON_MUSIC = "exclude_non_music"
        const val KEY_MIN_DURATION_SEC = "min_duration_sec"
        const val KEY_EXCLUDED_FOLDERS = "excluded_folders"
        const val KEY_INCLUDED_FOLDERS = "included_folders"
        const val KEY_SORT = "library_sort"
    }
}
