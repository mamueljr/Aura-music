package com.esiscom.music.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.esiscom.music.ui.theme.EsiscomBackground
import com.esiscom.music.ui.theme.EsiscomSurface

@Composable
fun Artwork(
    uri: Uri?,
    modifier: Modifier = Modifier,
    animated: Boolean = false,
    playing: Boolean = false,
    displayMode: CoverDisplayMode = CoverDisplayMode.COVER,
    shape: Shape = RoundedCornerShape(12.dp),
) {
    val style = LocalCoverStyle.current
    val fallbackBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF1F1A38),
            EsiscomSurface,
            EsiscomBackground,
        ),
    )
    Box(
        modifier = modifier
            .background(fallbackBrush)
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape),
        contentAlignment = Alignment.Center,
    ) {
        when {
            displayMode == CoverDisplayMode.VINYL_LP && uri != null -> {
                SpinningVinylCover(
                    uri = uri,
                    playing = playing,
                    modifier = Modifier.fillMaxSize(0.92f),
                )
            }
            displayMode == CoverDisplayMode.ANIMATION -> {
                CoverFallback(style = style, playing = playing, modifier = Modifier.fillMaxSize())
            }
            else -> {
                if (animated) {
                    CoverFallback(style = style, playing = playing, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxSize(0.42f),
                    )
                }
                if (uri != null) {
                    AsyncImage(
                        model = uri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}
