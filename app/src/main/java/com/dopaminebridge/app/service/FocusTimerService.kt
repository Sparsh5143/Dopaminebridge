package com.dopaminebridge.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.dopaminebridge.app.MainActivity

data class FocusTimerState(
    val isRunning: Boolean = false,
    val totalDurationMs: Long = 0L,
    val remainingMs: Long = 0L,
    val targetText: String = "",
    val justCompleted: Boolean = false
)

/**
 * Keeps counting down via SystemClock.elapsedRealtime() so the remaining time survives
 * process scheduling jitter while the app is backgrounded or the screen is off.
 */
class FocusTimerService : LifecycleService() {

    companion object {
        const val ACTION_START = "com.dopaminebridge.app.action.START"
        const val ACTION_STOP = "com.dopaminebridge.app.action.STOP"
        const val EXTRA_DURATION_MS = "duration_ms"
        const val EXTRA_TARGET_TEXT = "target_text"
        private const val CHANNEL_ID = "focus_timer_channel"
        private const val NOTIFICATION_ID = 42
        private const val TICK_INTERVAL_MS = 500L

        private val _state = MutableStateFlow(FocusTimerState())
        val state: StateFlow<FocusTimerState> = _state.asStateFlow()

        fun start(context: Context, durationMs: Long, targetText: String) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_DURATION_MS, durationMs)
                putExtra(EXTRA_TARGET_TEXT, targetText)
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun consumeCompletion() {
            _state.value = _state.value.copy(justCompleted = false)
        }
    }

    private var endAtElapsedMs: Long = 0L
    private var totalDurationMs: Long = 0L
    private var targetText: String = ""
    private var tickerJob: kotlinx.coroutines.Job? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_START -> {
                totalDurationMs = intent.getLongExtra(EXTRA_DURATION_MS, 15 * 60 * 1000L)
                targetText = intent.getStringExtra(EXTRA_TARGET_TEXT).orEmpty()
                endAtElapsedMs = SystemClock.elapsedRealtime() + totalDurationMs
                _state.value = FocusTimerState(
                    isRunning = true,
                    totalDurationMs = totalDurationMs,
                    remainingMs = totalDurationMs,
                    targetText = targetText
                )
                startForeground(NOTIFICATION_ID, buildNotification(totalDurationMs))
                startTicker()
            }
            ACTION_STOP -> {
                stopTickerAndSelf(completed = false)
            }
        }
        return START_STICKY
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = lifecycleScope.launch {
            while (true) {
                val remaining = (endAtElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                _state.value = _state.value.copy(remainingMs = remaining, isRunning = remaining > 0)
                updateNotification(remaining)
                if (remaining <= 0L) {
                    stopTickerAndSelf(completed = true)
                    break
                }
                kotlinx.coroutines.delay(TICK_INTERVAL_MS)
            }
        }
    }

    private fun stopTickerAndSelf(completed: Boolean) {
        tickerJob?.cancel()
        _state.value = _state.value.copy(isRunning = false, remainingMs = 0L, justCompleted = completed)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Focus Sessions",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows the remaining time in an active Focus Lock session"
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(remainingMs: Long): Notification {
        val minutes = remainingMs / 60000
        val seconds = (remainingMs % 60000) / 1000
        val contentIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val title = targetText.ifBlank { "Deep Focus" }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(String.format("%02d:%02d remaining", minutes, seconds))
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(contentIntent)
            .build()
    }

    private fun updateNotification(remainingMs: Long) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(remainingMs))
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        super.onDestroy()
    }
}
