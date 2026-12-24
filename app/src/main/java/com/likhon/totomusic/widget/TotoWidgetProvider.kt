package com.likhon.totomusic.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.likhon.totomusic.R
import com.likhon.totomusic.player.PlaybackService

/**
 * Home-screen widget. Layout: R.layout.widget_toto with ids
 * widget_root / widget_art / widget_title / widget_artist / widget_showcase /
 * widget_prev / widget_play / widget_next.
 *
 * State is read from SharedPreferences "widget_state", written by
 * [WidgetUpdater] whenever the song or play state changes.
 * Buttons send explicit service intents to [PlaybackService]; tapping the
 * body opens MainActivity.
 */
class TotoWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val views = buildRemoteViews(context)
        for (id in appWidgetIds) {
            appWidgetManager.updateAppWidget(id, views)
        }
    }

    companion object {
        const val PREFS_NAME = "widget_state"
        const val KEY_TITLE = "title"
        const val KEY_ARTIST = "artist"
        const val KEY_IS_PLAYING = "is_playing"
        const val KEY_SHOWCASE = "showcase"
        const val KEY_ARTWORK_URI = "artwork_uri"
        const val KEY_STYLE = "widget_style"
        const val KEY_IS_FAVORITE = "is_favorite"

        fun buildRemoteViews(context: Context): RemoteViews {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val title = prefs.getString(KEY_TITLE, null)?.takeIf { it.isNotBlank() }
                ?: "VEXON MUSIC"
            val artist = prefs.getString(KEY_ARTIST, null) ?: ""
            val isPlaying = prefs.getBoolean(KEY_IS_PLAYING, false)
            val showcase = prefs.getString(KEY_SHOWCASE, null) ?: ""
            val artworkUri = prefs.getString(KEY_ARTWORK_URI, null)

            val layout = when (prefs.getString(KEY_STYLE, "CLASSIC")) {
                "GHOST_RED" -> R.layout.widget_ghost_red
                "MINIMAL" -> R.layout.widget_minimal
                else -> R.layout.widget_toto
            }
            val views = RemoteViews(context.packageName, layout)
            views.setTextViewText(R.id.widget_title, title)
            views.setTextViewText(R.id.widget_artist, artist)
            views.setTextViewText(R.id.widget_showcase, showcase)
            views.setTextViewText(R.id.widget_play, if (isPlaying) "❚❚" else "▶")
            val isFavorite = prefs.getBoolean(KEY_IS_FAVORITE, false)
            views.setTextViewText(R.id.widget_fav, if (isFavorite) "♥" else "♡")
            views.setTextColor(
                R.id.widget_fav,
                if (isFavorite) android.graphics.Color.parseColor("#E30613")
                else android.graphics.Color.parseColor(
                    if (prefs.getString(KEY_STYLE, "CLASSIC") == "MINIMAL") "#141416" else "#FFFFFF"
                )
            )
            if (!artworkUri.isNullOrBlank()) {
                try {
                    views.setImageViewUri(R.id.widget_art, Uri.parse(artworkUri))
                } catch (e: Exception) {
                    // Artwork unavailable; layout placeholder stays.
                }
            }

            views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
            views.setOnClickPendingIntent(
                R.id.widget_prev,
                serviceIntent(context, PlaybackService.ACTION_PREV, REQUEST_PREV)
            )
            views.setOnClickPendingIntent(
                R.id.widget_play,
                serviceIntent(context, PlaybackService.ACTION_TOGGLE, REQUEST_PLAY)
            )
            views.setOnClickPendingIntent(
                R.id.widget_fav,
                serviceIntent(context, PlaybackService.ACTION_FAVORITE, REQUEST_FAV)
            )
            views.setOnClickPendingIntent(
                R.id.widget_next,
                serviceIntent(context, PlaybackService.ACTION_NEXT, REQUEST_NEXT)
            )
            return views
        }

        private fun openAppIntent(context: Context): PendingIntent {
            val intent = Intent().apply {
                component = ComponentName(
                    context.packageName,
                    "com.likhon.totomusic.MainActivity"
                )
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(
                context,
                REQUEST_OPEN,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun serviceIntent(
            context: Context,
            action: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, PlaybackService::class.java).setAction(action)
            return PendingIntent.getService(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private const val REQUEST_OPEN = 1001
        private const val REQUEST_PREV = 1002
        private const val REQUEST_PLAY = 1003
        private const val REQUEST_NEXT = 1004
        private const val REQUEST_FAV = 1005
    }
}

/** Pushes the latest playback info to every placed widget. */
object WidgetUpdater {

    /**
     * Saves title/artist/isPlaying (and showcase/artwork when given) and
     * refreshes all widgets. An empty [showcase] keeps the previous showcase
     * text, so playback updates don't wipe what the UI set.
     */
    /** Applies a widget style (CLASSIC / GHOST_RED / MINIMAL) and refreshes widgets. */
    fun setStyle(context: Context, styleName: String) {
        val appContext = context.applicationContext
        appContext.getSharedPreferences(TotoWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(TotoWidgetProvider.KEY_STYLE, styleName).apply()
        val manager = AppWidgetManager.getInstance(appContext)
        val ids = manager.getAppWidgetIds(
            ComponentName(appContext, TotoWidgetProvider::class.java)
        )
        if (ids.isEmpty()) return
        val views = TotoWidgetProvider.buildRemoteViews(appContext)
        for (id in ids) manager.updateAppWidget(id, views)
    }

    fun update(
        context: Context,
        title: String,
        artist: String,
        isPlaying: Boolean,
        showcase: String = "",
        artworkUri: String? = null,
        isFavorite: Boolean? = null
    ) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(
            TotoWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE
        )
        prefs.edit().apply {
            putString(TotoWidgetProvider.KEY_TITLE, title)
            putString(TotoWidgetProvider.KEY_ARTIST, artist)
            putBoolean(TotoWidgetProvider.KEY_IS_PLAYING, isPlaying)
            if (showcase.isNotEmpty()) {
                putString(TotoWidgetProvider.KEY_SHOWCASE, showcase)
            }
            if (artworkUri != null) {
                putString(TotoWidgetProvider.KEY_ARTWORK_URI, artworkUri)
            }
            if (isFavorite != null) {
                putBoolean(TotoWidgetProvider.KEY_IS_FAVORITE, isFavorite)
            }
            apply()
        }

        val manager = AppWidgetManager.getInstance(appContext)
        val ids = manager.getAppWidgetIds(
            ComponentName(appContext, TotoWidgetProvider::class.java)
        )
        if (ids.isEmpty()) return
        val views = TotoWidgetProvider.buildRemoteViews(appContext)
        for (id in ids) {
            manager.updateAppWidget(id, views)
        }
    }
}
