package com.pandemonium.ui

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.content.ServiceConnection
import android.os.IBinder
import android.widget.RemoteViews

class PandemoniumMediaListener : NotificationListenerService() {
    companion object {
        const val ACTION_PREVIOUS = "com.pandemonium.ui.MEDIA_PREVIOUS"
        const val ACTION_PLAY_PAUSE = "com.pandemonium.ui.MEDIA_PLAY_PAUSE"
        const val ACTION_NEXT = "com.pandemonium.ui.MEDIA_NEXT"
        @Volatile private var activeController: MediaController? = null
        @Volatile private var listenerInstance: PandemoniumMediaListener? = null
        @Volatile private var rotation = 0f

        fun refreshWidgets() {
            listenerInstance?.refreshController()
        }

        fun control(action: String) {
            val controls = activeController?.transportControls ?: return
            when (action) {
                ACTION_PREVIOUS -> controls.skipToPrevious()
                ACTION_PLAY_PAUSE -> {
                    val playing = activeController?.playbackState?.state == PlaybackState.STATE_PLAYING
                    if (playing) controls.pause() else controls.play()
                }
                ACTION_NEXT -> controls.skipToNext()
            }
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var selected: MediaController? = null
    private val tick = object : Runnable {
        override fun run() {
            val playing = selected?.playbackState?.state == PlaybackState.STATE_PLAYING
            if (playing) {
                rotation = (rotation + 12f) % 360f
                refreshMusicWidgets()
                handler.postDelayed(this, 2000L)
            }
        }
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = refreshMusicWidgets()
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            handler.removeCallbacks(tick)
            if (state?.state == PlaybackState.STATE_PLAYING) handler.post(tick)
            refreshMusicWidgets()
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        listenerInstance = this
        refreshController()
    }

    override fun onNotificationPosted(sbn: android.service.notification.StatusBarNotification?) {
        refreshController()
    }

    override fun onNotificationRemoved(sbn: android.service.notification.StatusBarNotification?) {
        refreshController()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        selected?.unregisterCallback(controllerCallback)
        activeController = null
        if (listenerInstance === this) listenerInstance = null
        super.onDestroy()
    }

    private fun refreshController() {
        try {
            val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val sessions = manager.getActiveSessions(ComponentName(this, PandemoniumMediaListener::class.java))
            val next = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
                ?: sessions.firstOrNull()
            if (selected !== next) {
                selected?.unregisterCallback(controllerCallback)
                selected = next
                selected?.registerCallback(controllerCallback)
            }
            activeController = selected
            handler.removeCallbacks(tick)
            if (selected?.playbackState?.state == PlaybackState.STATE_PLAYING) handler.post(tick)
            refreshMusicWidgets()
        } catch (_: SecurityException) {
            refreshMusicWidgets()
        }
    }

    private fun refreshMusicWidgets() {
        val manager = AppWidgetManager.getInstance(this)
        val ids = manager.getAppWidgetIds(ComponentName(this, PandemoniumMusicWidget::class.java))
        if (ids.isEmpty()) return
        val controller = selected
        val metadata = controller?.metadata
        val state = controller?.playbackState
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "Ничего не играет"
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "Запусти музыку"
        val playing = state?.state == PlaybackState.STATE_PLAYING
        val artwork = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val views = RemoteViews(packageName, R.layout.widget_music)
        views.setTextViewText(R.id.music_title, title)
        views.setTextViewText(R.id.music_artist, artist)
        views.setTextViewText(R.id.music_play_pause, if (playing) "Ⅱ" else "▶")
        views.setImageViewBitmap(R.id.vinyl_disc, makeVinyl(artwork))
        if (Build.VERSION.SDK_INT >= 31) views.setFloat(R.id.vinyl_disc, "setRotation", rotation)
        views.setOnClickPendingIntent(R.id.music_previous, controlPendingIntent(ACTION_PREVIOUS, 201))
        views.setOnClickPendingIntent(R.id.music_play_pause, controlPendingIntent(ACTION_PLAY_PAUSE, 202))
        views.setOnClickPendingIntent(R.id.music_next, controlPendingIntent(ACTION_NEXT, 203))
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    private fun controlPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, PandemoniumMediaControlReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(this, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun makeVinyl(cover: Bitmap?): Bitmap {
        val size = 320
        val result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val center = size / 2f
        paint.color = 0xFF09080D.toInt()
        canvas.drawCircle(center, center, 158f, paint)
        for (radius in listOf(145f, 136f, 126f, 112f, 96f)) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.5f
            paint.color = 0xFF49404D.toInt()
            canvas.drawCircle(center, center, radius, paint)
        }
        paint.style = Paint.Style.FILL
        if (cover != null) {
            val save = canvas.save()
            val clip = android.graphics.Path().apply { addCircle(center, center, 70f, android.graphics.Path.Direction.CW) }
            canvas.clipPath(clip)
            val src = RectF(0f, 0f, cover.width.toFloat(), cover.height.toFloat())
            val dst = RectF(center - 70f, center - 70f, center + 70f, center + 70f)
            canvas.drawBitmap(cover, null, dst, paint)
            canvas.restoreToCount(save)
        } else {
            paint.color = 0xFFE58BCB.toInt()
            canvas.drawCircle(center, center, 70f, paint)
            paint.color = 0xFF211827.toInt()
            canvas.drawCircle(center, center, 9f, paint)
        }
        paint.color = 0xFFBDAFC4.toInt()
        canvas.drawCircle(center, center, 4f, paint)
        return result
    }
}

class PandemoniumMediaControlReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        intent.action?.let { PandemoniumMediaListener.control(it) }
    }
}

class PandemoniumMusicWidget : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_music)
            views.setOnClickPendingIntent(R.id.music_previous, controlIntent(context, PandemoniumMediaListener.ACTION_PREVIOUS, 201))
            views.setOnClickPendingIntent(R.id.music_play_pause, controlIntent(context, PandemoniumMediaListener.ACTION_PLAY_PAUSE, 202))
            views.setOnClickPendingIntent(R.id.music_next, controlIntent(context, PandemoniumMediaListener.ACTION_NEXT, 203))
            manager.updateAppWidget(id, views)
        }
        PandemoniumMediaListener.refreshWidgets()
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: android.os.Bundle) {
        val views = RemoteViews(context.packageName, R.layout.widget_music)
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
        val diameter = (width * 0.48f).coerceIn(112f, 190f)
        if (Build.VERSION.SDK_INT >= 31) {
            views.setViewLayoutWidth(R.id.vinyl_disc, diameter, android.util.TypedValue.COMPLEX_UNIT_DIP)
            views.setViewLayoutHeight(R.id.vinyl_disc, diameter, android.util.TypedValue.COMPLEX_UNIT_DIP)
        }
        views.setOnClickPendingIntent(R.id.music_previous, controlIntent(context, PandemoniumMediaListener.ACTION_PREVIOUS, 201))
        views.setOnClickPendingIntent(R.id.music_play_pause, controlIntent(context, PandemoniumMediaListener.ACTION_PLAY_PAUSE, 202))
        views.setOnClickPendingIntent(R.id.music_next, controlIntent(context, PandemoniumMediaListener.ACTION_NEXT, 203))
        manager.updateAppWidget(id, views)
        PandemoniumMediaListener.refreshWidgets()
    }

    private fun controlIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, PandemoniumMediaControlReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
}