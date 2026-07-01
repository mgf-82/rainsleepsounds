package com.example.endlessrain

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

class RainPlaybackService : Service() {
    private var player: ExoPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var timerRunnable: Runnable? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
        player = ExoPlayer.Builder(this).build().apply {
            repeatMode = Player.REPEAT_MODE_ALL
            setWakeMode(C.WAKE_MODE_LOCAL)
            setMediaItem(MediaItem.fromUri("android.resource://$packageName/${R.raw.rain_loop_placeholder}"))
            prepare()
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    RainPlayerState.update { it.copy(isPlaying = isPlaying) }
                    if (isPlaying) {
                        startForeground(NOTIFICATION_ID, buildNotification())
                    } else {
                        notifyPlaybackChanged()
                    }
                }
            })
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> togglePlayback()
            ACTION_PLAY -> play()
            ACTION_PAUSE -> pause()
            ACTION_STOP -> stopPlayback()
            ACTION_SET_TIMER -> setTimer(intent.getStringExtra(EXTRA_TIMER_OPTION))
            else -> notifyPlaybackChanged()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        clearTimer()
        player?.release()
        player = null
        RainPlayerState.update { PlaybackUiState() }
        super.onDestroy()
    }

    private fun togglePlayback() {
        if (player?.isPlaying == true) pause() else play()
    }

    private fun play() {
        player?.play()
        startForeground(NOTIFICATION_ID, buildNotification())
    }

    private fun pause() {
        player?.pause()
        notifyPlaybackChanged()
    }

    private fun stopPlayback() {
        clearTimer()
        player?.pause()
        player?.seekTo(0)
        RainPlayerState.update { PlaybackUiState() }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun setTimer(optionName: String?) {
        val option = TimerOption.entries.firstOrNull { it.name == optionName } ?: TimerOption.Off
        clearTimer()

        val durationMillis = option.durationMillis
        if (durationMillis == null) {
            RainPlayerState.update {
                it.copy(
                    timerOption = TimerOption.Off,
                    timerEndEpochMillis = null,
                    remainingMillis = null,
                )
            }
            notifyPlaybackChanged()
            return
        }

        val endAt = System.currentTimeMillis() + durationMillis
        RainPlayerState.update {
            it.copy(
                timerOption = option,
                timerEndEpochMillis = endAt,
                remainingMillis = durationMillis,
            )
        }
        play()
        scheduleTimerTick()
    }

    private fun scheduleTimerTick() {
        val runnable = object : Runnable {
            override fun run() {
                val state = RainPlayerState.state.value
                val endAt = state.timerEndEpochMillis
                if (endAt == null) {
                    clearTimer()
                    return
                }

                val remaining = (endAt - System.currentTimeMillis()).coerceAtLeast(0L)
                RainPlayerState.update { it.copy(remainingMillis = remaining) }

                if (remaining == 0L) {
                    stopPlayback()
                } else {
                    handler.postDelayed(this, ONE_SECOND_MILLIS)
                }
            }
        }
        timerRunnable = runnable
        handler.post(runnable)
    }

    private fun clearTimer() {
        timerRunnable?.let(handler::removeCallbacks)
        timerRunnable = null
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        )
        notificationManager.createNotificationChannel(channel)
    }

    private fun notifyPlaybackChanged() {
        notificationManager.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val isPlaying = player?.isPlaying == true
        val playPauseAction = if (isPlaying) ACTION_PAUSE else ACTION_PLAY
        val playPauseIcon = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
        val playPauseTitle = if (isPlaying) "Pause" else "Play"
        val status = statusText(RainPlayerState.state.value)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_rain)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(status)
            .setOngoing(isPlaying)
            .setOnlyAlertOnce(true)
            .setContentIntent(activityPendingIntent())
            .addAction(playPauseIcon, playPauseTitle, servicePendingIntent(playPauseAction))
            .addAction(R.drawable.ic_stop, "Stop", servicePendingIntent(ACTION_STOP))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun statusText(state: PlaybackUiState): String {
        val remaining = state.remainingMillis
        return when {
            state.timerOption == TimerOption.Off -> "Playing until you stop it"
            remaining == null -> "Timer set"
            else -> "Stops in ${formatRemaining(remaining)}"
        }
    }

    private fun formatRemaining(remainingMillis: Long): String {
        val totalMinutes = (remainingMillis + 59_999L) / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return if (hours > 0L) "${hours}h ${minutes}m" else "${minutes}m"
    }

    private fun activityPendingIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java)
        return PendingIntent.getActivity(this, 0, intent, pendingIntentFlags)
    }

    private fun servicePendingIntent(action: String): PendingIntent {
        val intent = Intent(this, RainPlaybackService::class.java).setAction(action)
        return PendingIntent.getService(this, action.hashCode(), intent, pendingIntentFlags)
    }

    private val notificationManager: NotificationManager
        get() = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private val pendingIntentFlags: Int
        get() = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0

    companion object {
        private const val CHANNEL_ID = "rain_playback"
        private const val NOTIFICATION_ID = 1001
        private const val ONE_SECOND_MILLIS = 1000L
        const val ACTION_PLAY_PAUSE = "com.example.endlessrain.action.PLAY_PAUSE"
        const val ACTION_PLAY = "com.example.endlessrain.action.PLAY"
        const val ACTION_PAUSE = "com.example.endlessrain.action.PAUSE"
        const val ACTION_STOP = "com.example.endlessrain.action.STOP"
        const val ACTION_SET_TIMER = "com.example.endlessrain.action.SET_TIMER"
        const val EXTRA_TIMER_OPTION = "timer_option"
    }
}
