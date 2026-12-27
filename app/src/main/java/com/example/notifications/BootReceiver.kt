package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Restores scheduled reminders and active persistent fasting notifications after device reboots,
 * app updates, or manual clock/timezone changes so alarms and status-bar timers stay reliable.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                ReminderScheduler(context).rescheduleAllFromStore()
                FastingNotificationHelper(context).restoreFromPersistedState()
                EcosystemReminderScheduler(context).syncAllFromPrefs()
            }
        }
    }
}
