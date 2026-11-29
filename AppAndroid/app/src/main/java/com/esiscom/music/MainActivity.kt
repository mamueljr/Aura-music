package com.esiscom.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.esiscom.music.ui.EsiscomScaffold
import com.esiscom.music.ui.theme.EsiscomTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EsiscomTheme {
                EsiscomScaffold()
            }
        }
    }
}
