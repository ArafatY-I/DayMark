package com.example.daymark

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject

data class Reminder(
    val id: Long,
    val title: String,
    val triggerMillis: Long
)

/** Your reminders. Saved on the phone, and each one sets a real alarm. */
class ReminderStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    val reminders = mutableStateListOf<Reminder>().apply { addAll(loadAll(appContext)) }

    fun add(title: String, triggerMillis: Long) {
        val reminder = Reminder(System.currentTimeMillis(), title.trim(), triggerMillis)
        val sorted = (reminders + reminder).sortedBy { it.triggerMillis }
        reminders.clear()
        reminders.addAll(sorted)
        save()
        Notifier.scheduleReminder(appContext, reminder.id, reminder.title, reminder.triggerMillis)
    }

    fun delete(id: Long) {
        reminders.removeAll { it.id == id }
        save()
        Notifier.cancelReminder(appContext, id)
    }

    fun clearPast() {
        val now = System.currentTimeMillis()
        reminders.removeAll { it.triggerMillis <= now }
        save()
    }

    private fun save() {
        val arr = JSONArray()
        reminders.forEach { r ->
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("title", r.title)
                    .put("triggerMillis", r.triggerMillis)
            )
        }
        prefs.edit().putString("list", arr.toString()).apply()
    }

    companion object {
        private const val PREFS = "daymark_reminders"

        fun loadAll(context: Context): List<Reminder> {
            val text = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString("list", null) ?: return emptyList()
            return try {
                val arr = JSONArray(text)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    Reminder(o.getLong("id"), o.getString("title"), o.getLong("triggerMillis"))
                }
            } catch (e: Exception) {
                emptyList()
            }
        }

        fun rescheduleAll(context: Context) {
            val now = System.currentTimeMillis()
            loadAll(context).filter { it.triggerMillis > now }.forEach {
                Notifier.scheduleReminder(context, it.id, it.title, it.triggerMillis)
            }
        }
    }
}