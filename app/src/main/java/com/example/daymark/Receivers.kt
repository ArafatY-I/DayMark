package com.example.daymark

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Wakes up when a reminder or timer alarm goes off, even if the app is closed. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getStringExtra(Notifier.EXTRA_KIND)) {
            Notifier.KIND_TIMER ->
                Notifier.timerDone(
                    context,
                    intent.getBooleanExtra(Notifier.EXTRA_WAS_FOCUS, true)
                )
            Notifier.KIND_REMINDER ->
                Notifier.reminderDue(
                    context,
                    intent.getLongExtra(Notifier.EXTRA_ID, 0L),
                    intent.getStringExtra(Notifier.EXTRA_TITLE) ?: "Reminder"
                )
        }
    }
}

/** After the phone restarts, alarms are wiped. This puts them back. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            ReminderStore.rescheduleAll(context)
            FocusTimer.rescheduleAfterReboot(context)
        }
    }
}