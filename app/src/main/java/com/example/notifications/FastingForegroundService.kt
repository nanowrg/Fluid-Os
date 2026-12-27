package com.example.notifications

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.ServiceCompat

/**
 * Foreground Service keeping the intermittent fasting status-bar notification truly persistent,
 * updating the remaining time, progress bar, and metabolic phase every minute even in the background.
 */
class FastingForegroundService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var fastId: String = ""
    private var startMillis: Long = 0L
    private var targetHours: Long = 16L
    private var isLoopRunning = false

    private val tickRunnable = object : Runnable {
        override fun run() {
            val helper = FastingNotificationHelper(this@FastingForegroundService)
            if (!helper.isFastPersistedActive()) {
                stopAndClear()
                return
            }
            val notification = helper.buildOngoingNotification(
                fastId = fastId,
                startMillis = startMillis,
                targetHours = targetHours
            )
            helper.notifyOngoingSafe(notification)
            handler.postDelayed(this, UPDATE_INTERVAL_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action == ACTION_STOP) {
            stopAndClear()
            return START_NOT_STICKY
        }

        val helper = FastingNotificationHelper(this)
        FastingNotificationHelper.ensureChannels(this)

        val incomingId = intent?.getStringExtra(FastingNotificationHelper.EXTRA_FAST_ID)
        val incomingStart = intent?.getLongExtra(FastingNotificationHelper.EXTRA_START_MS, 0L) ?: 0L
        val incomingTarget = intent?.getLongExtra(FastingNotificationHelper.EXTRA_TARGET_HOURS, 0L) ?: 0L

        if (!incomingId.isNullOrBlank() && incomingStart > 0L && incomingTarget > 0L) {
            fastId = incomingId
            startMillis = incomingStart
            targetHours = incomingTarget
        } else {
            val saved = helper.readPersistedFast()
            if (saved == null) {
                stopAndClear()
                return START_NOT_STICKY
            }
            fastId = saved.fastId
            startMillis = saved.startMillis
            targetHours = saved.targetHours
        }

        val notification = helper.buildOngoingNotification(
            fastId = fastId,
            startMillis = startMillis,
            targetHours = targetHours
        )

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }

        val startedOk = runCatching {
            ServiceCompat.startForeground(
                this,
                FastingNotificationHelper.ONGOING_NOTIFICATION_ID,
                notification,
                type
            )
        }.isSuccess

        if (!startedOk) {
            helper.notifyOngoingSafe(notification)
            stopSelf()
            return START_NOT_STICKY
        }

        if (!isLoopRunning) {
            isLoopRunning = true
            handler.postDelayed(tickRunnable, UPDATE_INTERVAL_MS)
        } else {
            handler.removeCallbacks(tickRunnable)
            handler.postDelayed(tickRunnable, UPDATE_INTERVAL_MS)
        }

        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(tickRunnable)
        isLoopRunning = false
        super.onDestroy()
    }

    private fun stopAndClear() {
        handler.removeCallbacks(tickRunnable)
        isLoopRunning = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    companion object {
        const val ACTION_START_OR_UPDATE = "com.example.fluidos.ACTION_FASTING_FGS_START"
        const val ACTION_STOP = "com.example.fluidos.ACTION_FASTING_FGS_STOP"
        private const val UPDATE_INTERVAL_MS = 60_000L

        fun startOrUpdate(
            context: Context,
            fastId: String,
            startMillis: Long,
            targetHours: Long
        ): Boolean {
            val intent = Intent(context, FastingForegroundService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(FastingNotificationHelper.EXTRA_FAST_ID, fastId)
                putExtra(FastingNotificationHelper.EXTRA_START_MS, startMillis)
                putExtra(FastingNotificationHelper.EXTRA_TARGET_HOURS, targetHours)
            }
            return runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }.isSuccess
        }

        fun stop(context: Context) {
            val intent = Intent(context, FastingForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.stopService(intent) }
        }
    }
}
