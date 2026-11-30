package com.esiscom.music.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.esiscom.music.EsiscomApp
import com.esiscom.music.MainActivity
import com.esiscom.music.R

class MusicWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val state = (context.applicationContext as? EsiscomApp)?.player?.state?.value
        updateWidgets(
            context = context,
            title = state?.title,
            artist = state?.artist,
            isPlaying = state?.isPlaying == true,
            appWidgetIds = appWidgetIds,
        )
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val app = context.applicationContext as? EsiscomApp ?: return
        when (intent.action) {
            ACTION_TOGGLE -> app.player.togglePlayPause()
            ACTION_NEXT -> app.player.next()
            ACTION_PREV -> app.player.previous()
        }
    }

    companion object {
        const val ACTION_TOGGLE = "com.esiscom.music.widget.ACTION_TOGGLE"
        const val ACTION_NEXT = "com.esiscom.music.widget.ACTION_NEXT"
        const val ACTION_PREV = "com.esiscom.music.widget.ACTION_PREV"

        fun updateWidgets(
            context: Context,
            title: String?,
            artist: String?,
            isPlaying: Boolean,
            appWidgetIds: IntArray? = null,
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = appWidgetIds ?: manager.getAppWidgetIds(
                ComponentName(context, MusicWidgetProvider::class.java),
            )
            if (ids.isEmpty()) return

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val views = RemoteViews(context.packageName, R.layout.widget_music).apply {
                setTextViewText(R.id.widget_title, title ?: context.getString(R.string.app_name))
                setTextViewText(R.id.widget_artist, artist ?: context.getString(R.string.now_playing))
                setImageViewResource(
                    R.id.widget_play_pause,
                    if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
                )
                setOnClickPendingIntent(R.id.widget_root, openPending)
                setOnClickPendingIntent(R.id.widget_prev, actionPending(context, ACTION_PREV, 1))
                setOnClickPendingIntent(R.id.widget_play_pause, actionPending(context, ACTION_TOGGLE, 2))
                setOnClickPendingIntent(R.id.widget_next, actionPending(context, ACTION_NEXT, 3))
            }
            manager.updateAppWidget(ids, views)
        }

        private fun actionPending(context: Context, action: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, MusicWidgetProvider::class.java).setAction(action)
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
