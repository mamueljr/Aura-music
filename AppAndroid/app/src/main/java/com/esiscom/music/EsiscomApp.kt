package com.esiscom.music

import android.app.Application
import androidx.room.Room
import com.esiscom.music.data.LibraryFilterPrefs
import com.esiscom.music.data.LibraryRepository
import com.esiscom.music.data.VisualPrefs
import com.esiscom.music.data.local.AppDatabase
import com.esiscom.music.data.local.MIGRATION_1_2
import com.esiscom.music.data.local.MIGRATION_2_3
import com.esiscom.music.data.local.UserDataRepository
import com.esiscom.music.player.AudioEffectsManager
import com.esiscom.music.player.PlayerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class EsiscomApp : Application() {
    lateinit var player: PlayerController
        private set
    lateinit var libraryFilter: LibraryFilterPrefs
        private set
    lateinit var library: LibraryRepository
        private set
    lateinit var userData: UserDataRepository
        private set
    lateinit var visualPrefs: VisualPrefs
        private set

    override fun onCreate() {
        super.onCreate()
        AudioEffectsManager.init(this)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        val database = Room.databaseBuilder(this, AppDatabase::class.java, "esiscom_music.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .build()
        player = PlayerController(this)
        libraryFilter = LibraryFilterPrefs(this)
        library = LibraryRepository(this, scope, libraryFilter)
        userData = UserDataRepository(database.userDataDao())
        visualPrefs = VisualPrefs(this)
    }
}
