package com.esiscom.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.esiscom.music.data.ThemeMode
import com.esiscom.music.ui.EsiscomScaffold
import com.esiscom.music.ui.theme.EsiscomTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as EsiscomApp
        setContent {
            val themeMode by app.visualPrefs.themeMode.collectAsStateWithLifecycle()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }
            EsiscomTheme(darkTheme = darkTheme) {
                EsiscomScaffold()
            }
        }
    }
}
