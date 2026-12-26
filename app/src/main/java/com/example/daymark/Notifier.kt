package com.example.daymark

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** Everything about alarms, notifications and the sound that goes with them. */
object Notifier {
    private const val CHANNEL_TIMER = "daymark_timer_v1"
    private const val CHANNEL_REMINDER = "daymark_reminder_v1"
    private const val TIMER_NOTIFICATION_ID = 1001
    private const val TIMER_CODE = 1001

    const val EXTRA_KIND = "kind"
    const val EXTRA_TITLE = "title"
    const val EXTRA_ID = "id"
    const val EXTRA_WAS_FOCUS = "wasFocus"
    const val KIND_TIMER = "timer"
    const val KIND_REMINDER = "reminder"

    // ---------- permission ----------

    fun canNotify(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun needsPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED

    fun openSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(Uri.parse("package:" + context.packageName))
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    // ---------- channels (where the sound is set) ----------

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        fun make(id: String, name: String, about: String) {
            val channel = NotificationChannel(id, name, NotificationManager.IMPORTANCE_HIGH)
            channel.description = about
            channel.setSound(sound, attrs)
            channel.enableVibration(true)
            manager.createNotificationChannel(channel)
        }
        make(CHANNEL_TIMER, "Timer", "Rings when your focus or break time is up")
        make(CHANNEL_REMINDER, "Reminders", "Rings at the time of your reminders")
    }

    // ---------- scheduling ----------

    fun scheduleTimer(context: Context, endMillis: Long, wasFocus: Boolean) {
        // Clear the previous "done" notification so the new one can ring again.
        NotificationManagerCompat.from(context).cancel(TIMER_NOTIFICATION_ID)
        schedule(context, TIMER_CODE, endMillis) {
            putExtra(EXTRA_KIND, KIND_TIMER)
            putExtra(EXTRA_WAS_FOCUS, wasFocus)
        }
    }

    fun cancelTimer(context: Context) = cancel(context, TIMER_CODE)

    fun scheduleReminder(context: Context, id: Long, title: String, atMillis: Long) {
        schedule(context, id.hashCode(), atMillis) {
            putExtra(EXTRA_KIND, KIND_REMINDER)
            putExtra(EXTRA_ID, id)
            putExtra(EXTRA_TITLE, title)
        }
    }

    fun cancelReminder(context: Context, id: Long) = cancel(context, id.hashCode())

    private fun schedule(context: Context, code: Int, at: Long, extras: Intent.() -> Unit) {
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = broadcast(context, code, extras)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarms.canScheduleExactAlarms()) {
                    alarms.setAlarmClock(
                        AlarmManager.AlarmClockInfo(at, openAppIntent(context)),
                        pendingIntent
                    )
                } else {
                    alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pendingIntent)
                }
            } else {
                alarms.setAlarmClock(
                    AlarmManager.AlarmClockInfo(at, openAppIntent(context)),
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            try {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pendingIntent)
            } catch (_: Exception) {
            }
        } catch (e: Exception) {
            // Prevent app crash if alarm scheduling fails
        }
    }

    private fun cancel(context: Context, code: Int) {
        try {
            val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pending = broadcast(context, code) {}
            alarms.cancel(pending)
            pending.cancel()
        } catch (e: Exception) {
            // Prevent app crash
        }
    }

    private fun broadcast(context: Context, code: Int, extras: Intent.() -> Unit): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            code,
            Intent(context, AlarmReceiver::class.java).apply(extras),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    private fun openAppIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    // ---------- showing ----------

    fun timerDone(context: Context, wasFocus: Boolean, soundFallback: Boolean = false) {
        if (!canNotify(context)) {
            if (soundFallback) playSound(context)
            return
        }
        val title = if (wasFocus) "Focus session complete" else "Break's over"
        val text = if (wasFocus) "Nice work. Time for a break." else "Ready for the next focus?"
        show(context, CHANNEL_TIMER, TIMER_NOTIFICATION_ID, title, text)
    }

    fun reminderDue(context: Context, id: Long, title: String) {
        show(context, CHANNEL_REMINDER, id.hashCode(), "Reminder", title)
    }

    @SuppressLint("MissingPermission")
    private fun show(context: Context, channel: String, id: Int, title: String, text: String) {
        ensureChannels(context)
        if (!canNotify(context)) return
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setOnlyAlertOnce(true) // if the app and the alarm both post it, ring only once
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    fun playSound(context: Context) {
        try {
            RingtoneManager.getRingtone(
                context,
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            )?.play()
        } catch (e: Exception) {
            // no sound is better than a crash
        }
    }
}