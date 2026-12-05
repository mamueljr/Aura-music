package com.esiscom.music.ui.theme

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CoverColors(
    val backdrop: Color,
    val accent: Color,
)

private val DefaultBackdrop = EsiscomSurface
private val DefaultAccent = EsiscomPhosphor

@Composable
fun rememberCoverColors(uri: Uri?): CoverColors {
    val context = LocalContext.current
    var targetBackdrop by remember { mutableStateOf(DefaultBackdrop) }
    var targetAccent by remember { mutableStateOf(DefaultAccent) }

    LaunchedEffect(uri) {
        if (uri == null) {
            targetBackdrop = DefaultBackdrop
            targetAccent = DefaultAccent
            return@LaunchedEffect
        }
        val extracted = extractPalette(context, uri)
        targetBackdrop = extracted?.backdrop ?: DefaultBackdrop
        targetAccent = extracted?.accent ?: DefaultAccent
    }

    val backdrop by animateColorAsState(targetBackdrop, tween(350), label = "coverBackdrop")
    val accent by animateColorAsState(targetAccent, tween(350), label = "coverAccent")
    return CoverColors(backdrop = backdrop, accent = accent)
}

private suspend fun extractPalette(context: android.content.Context, uri: Uri): CoverColors? =
    withContext(Dispatchers.IO) {
        try {
            val request = ImageRequest.Builder(context)
                .data(uri)
                .size(128)
                .allowHardware(false)
                .build()
            val result = context.imageLoader.execute(request) as? SuccessResult ?: return@withContext null
            val bitmap: Bitmap = (result.drawable as? BitmapDrawable)?.bitmap ?: return@withContext null
            val palette = Palette.from(bitmap).generate()
            val rawBg = palette.darkVibrantSwatch?.rgb
                ?: palette.darkMutedSwatch?.rgb
                ?: palette.dominantSwatch?.rgb
            val rawAccent = palette.vibrantSwatch?.rgb
                ?: palette.lightVibrantSwatch?.rgb
                ?: palette.mutedSwatch?.rgb
            val backdrop = rawBg?.let { lerp(Color(it), EsiscomBackground, 0.72f) } ?: DefaultBackdrop
            val accent = rawAccent?.let { Color(it) } ?: DefaultAccent
            CoverColors(backdrop = backdrop, accent = accent)
        } catch (_: Exception) {
            null
        }
    }
