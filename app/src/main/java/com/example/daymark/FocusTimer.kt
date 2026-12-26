package com.example.daymark

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class TimerMode { FOCUS, BREAK }

data class FocusSession(
    val id: Long,
    val name: String,
    val date: LocalDate,
    val minutes: Int,
    val endMillis: Long
)

fun formatCountdown(ms: Long): String {
    val totalSeconds = (ms + 999) / 1000
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

/**
 * The focus timer. It stores the moment it will finish (not a counter), so it stays
 * correct if you leave the screen or close the app. It also sets a real alarm so you
 * get a notification and a sound when time is up.
 */
class FocusTimer(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("daymark_timer", Context.MODE_PRIVATE)

    var focusMinutes by mutableStateOf(prefs.getInt("focusMinutes", 25))
        private set
    var breakMinutes by mutableStateOf(prefs.getInt("breakMinutes", 5))
        private set
    var mode by mutableStateOf(loadMode())
        private set
    var label by mutableStateOf(prefs.getString("label", "") ?: "")
        private set
    var endMillis by mutableStateOf(prefs.getLong("endMillis", 0L)) // 0 = not running
        private set
    var remainingMillis by mutableStateOf(
        prefs.getLong("remainingMillis", -1L).let { if (it < 0) focusMinutes * 60_000L else it }
    )
        private set
    var justFinished by mutableStateOf<String?>(null)
        private set

    val history = mutableStateListOf<FocusSession>().apply { addAll(loadHistory()) }

    val running: Boolean get() = endMillis != 0L

    init {
        val now = System.currentTimeMillis()
        if (running && endMillis > now) {
            // Make sure the alarm exists (harmless if it already does).
            Notifier.scheduleTimer(appContext, endMillis, mode == TimerMode.FOCUS)
        }
        // If a session ended while the app was closed, record it now.
        // (The alarm already showed the notification, so don't show it twice.)
        tick(now, notify = false)
    }

    fun fullMillis(m: TimerMode): Long =
        (if (m == TimerMode.FOCUS) focusMinutes else breakMinutes) * 60_000L

    fun remaining(now: Long): Long =
        if (endMillis != 0L) (endMillis - now).coerceAtLeast(0L) else remainingMillis

    fun start() {
        if (running) return
        if (remainingMillis <= 0L) remainingMillis = fullMillis(mode)
        endMillis = System.currentTimeMillis() + remainingMillis
        persist()
        Notifier.scheduleTimer(appContext, endMillis, mode == TimerMode.FOCUS)
    }

    fun pause() {
        if (!running) return
        remainingMillis = remaining(System.currentTimeMillis())
        endMillis = 0L
        persist()
        Notifier.cancelTimer(appContext)
    }

    fun reset() {
        endMillis = 0L
        remainingMillis = fullMillis(mode)
        persist()
        Notifier.cancelTimer(appContext)
    }

    fun switchMode() {
        mode = if (mode == TimerMode.FOCUS) TimerMode.BREAK else TimerMode.FOCUS
        reset()
    }

    fun setDurations(focus: Int, breakLength: Int) {
        focusMinutes = focus
        breakMinutes = breakLength
        mode = TimerMode.FOCUS
        reset()
    }

    fun updateLabel(text: String) {
        label = text
        persist()
    }

    fun dismissMessage() {
        justFinished = null
    }

    fun deleteSession(id: Long) {
        history.removeAll { it.id == id }
        persist()
    }

    fun minutesOn(date: LocalDate): Int =
        history.filter { it.date == date }.sumOf { it.minutes }

    /** Call regularly. If the running timer has reached its end, finish it. */
    fun tick(now: Long, notify: Boolean = true) {
        if (running && now >= endMillis) complete(endMillis, notify)
    }

    private fun complete(at: Long, notify: Boolean) {
        val wasFocus = mode == TimerMode.FOCUS
        if (wasFocus) {
            val date = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalDate()
            history.add(0, FocusSession(at, label.trim().ifEmpty { "Focus" }, date, focusMinutes, at))
            justFinished = "Focus session complete. Time for a break."
            mode = TimerMode.BREAK
            remainingMillis = fullMillis(TimerMode.BREAK)
        } else {
            justFinished = "Break over. Ready for the next focus?"
            mode = TimerMode.FOCUS
            remainingMillis = fullMillis(TimerMode.FOCUS)
        }
        endMillis = 0L
        persist()
        Notifier.cancelTimer(appContext)
        if (notify) Notifier.timerDone(appContext, wasFocus, soundFallback = true)
    }

    private fun loadMode(): TimerMode {
        val saved = prefs.getString("mode", null)
        return TimerMode.entries.firstOrNull { it.name == saved } ?: TimerMode.FOCUS
    }

    private fun loadHistory(): List<FocusSession> {
        val text = prefs.getString("history", null) ?: return emptyList()
        return try {
            val arr = JSONArray(text)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                FocusSession(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    date = LocalDate.parse(o.getString("date")),
                    minutes = o.getInt("minutes"),
                    endMillis = o.getLong("endMillis")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    var onHistoryChanged: ((List<FocusSession>) -> Unit)? = null

    fun applyRemoteHistory(remote: List<FocusSession>) {
        history.clear()
        history.addAll(remote)
        val arr = JSONArray()
        remote.forEach { s ->
            arr.put(
                JSONObject()
                    .put("id", s.id)
                    .put("name", s.name)
                    .put("date", s.date.toString())
                    .put("minutes", s.minutes)
                    .put("endMillis", s.endMillis)
            )
        }
        prefs.edit().putString("history", arr.toString()).apply()
    }

    private fun persist() {
        val currentHistory = history.toList()
        val arr = JSONArray()
        currentHistory.forEach { s ->
            arr.put(
                JSONObject()
                    .put("id", s.id)
                    .put("name", s.name)
                    .put("date", s.date.toString())
                    .put("minutes", s.minutes)
                    .put("endMillis", s.endMillis)
            )
        }
        prefs.edit()
            .putInt("focusMinutes", focusMinutes)
            .putInt("breakMinutes", breakMinutes)
            .putString("mode", mode.name)
            .putString("label", label)
            .putLong("endMillis", endMillis)
            .putLong("remainingMillis", remainingMillis)
            .putString("history", arr.toString())
            .apply()

        onHistoryChanged?.invoke(currentHistory)
    }

    companion object {
        /** Called after the phone restarts, when the timer was running. */
        fun rescheduleAfterReboot(context: Context) {
            val prefs = context.getSharedPreferences("daymark_timer", Context.MODE_PRIVATE)
            val end = prefs.getLong("endMillis", 0L)
            if (end == 0L) return
            val wasFocus = prefs.getString("mode", TimerMode.FOCUS.name) != TimerMode.BREAK.name
            if (end > System.currentTimeMillis()) {
                Notifier.scheduleTimer(context, end, wasFocus)
            } else {
                Notifier.timerDone(context, wasFocus)
            }
        }
    }
}