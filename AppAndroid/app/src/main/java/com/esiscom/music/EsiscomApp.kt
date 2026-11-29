package com.esiscom.music

import android.app.Application
import androidx.room.Room
import com.esiscom.music.data.LibraryRepository
import com.esiscom.music.data.local.AppDatabase
import com.esiscom.music.data.local.UserDataRepository
import com.esiscom.music.player.PlayerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class EsiscomApp : Application() {
    lateinit var player: PlayerController
        private set
    lateinit var library: LibraryRepository
        private set
    lateinit var userData: UserDataRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        val database = Room.databaseBuilder(this, AppDatabase::class.java, "esiscom_music.db").build()
        player = PlayerController(this)
        library = LibraryRepository(this, scope)
        userData = UserDataRepository(database.userDataDao())
    }
}
