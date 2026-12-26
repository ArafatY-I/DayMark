package com.example.daymark

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate
import java.time.YearMonth

class DaymarkState(private val storage: Storage) {
    private val loaded = storage.load()

    // ---- what the screens are showing ----
    var selectedDate by mutableStateOf(LocalDate.now())
        private set
    var visibleMonth by mutableStateOf(YearMonth.now())
        private set

    // ---- saved data ----
    val tasks = mutableStateListOf<Task>().apply { addAll(loaded.tasks) }
    private val notes = mutableStateMapOf<LocalDate, String>().apply { putAll(loaded.notes) }
    val trackers = mutableStateListOf<Tracker>().apply { addAll(loaded.trackers) }
    val entries = mutableStateListOf<TrackerEntry>().apply { addAll(loaded.entries) }
    val sessions = mutableStateListOf<TimeSession>().apply { addAll(loaded.sessions) }

    // ---- stopwatch (saved, so it survives closing the app) ----
    var swAccumulated by mutableStateOf(loaded.swAccumulated)
        private set
    var swStartMillis by mutableStateOf(loaded.swStartMillis) // 0 = not running
        private set
    var swName by mutableStateOf(loaded.swName)
        private set
    var swTrackerId by mutableStateOf<Long?>(loaded.swTrackerId)
        private set

    private var nextId = loaded.nextId

    val noteCount: Int get() = notes.size
    val swRunning: Boolean get() = swStartMillis != 0L

    // ---- profile ----
    var profile by mutableStateOf(storage.loadProfile())
        private set
    val hasProfile: Boolean get() = profile.name.isNotBlank()

    fun saveProfile(name: String, age: Int?, photoPath: String?) {
        profile = Profile(name.trim(), age, photoPath)
        storage.saveProfile(profile)
    }

    private fun newId(): Long = nextId++

    var onAppDataChanged: ((AppData) -> Unit)? = null

    fun applyRemoteData(remote: AppData) {
        tasks.clear()
        tasks.addAll(remote.tasks)
        notes.clear()
        notes.putAll(remote.notes)
        trackers.clear()
        trackers.addAll(remote.trackers)
        entries.clear()
        entries.addAll(remote.entries)
        sessions.clear()
        sessions.addAll(remote.sessions)
        swAccumulated = remote.swAccumulated
        swStartMillis = remote.swStartMillis
        swName = remote.swName
        swTrackerId = remote.swTrackerId
        nextId = maxOf(nextId, remote.nextId)
        storage.save(remote)
    }

    private fun persist() {
        val data = AppData(
            tasks = tasks.toList(),
            notes = notes.toMap(),
            trackers = trackers.toList(),
            entries = entries.toList(),
            sessions = sessions.toList(),
            swAccumulated = swAccumulated,
            swStartMillis = swStartMillis,
            swName = swName,
            swTrackerId = swTrackerId,
            nextId = nextId
        )
        storage.save(data)
        onAppDataChanged?.invoke(data)
    }

    // ---- dates ----
    fun selectDate(date: LocalDate) {
        selectedDate = date
        visibleMonth = YearMonth.from(date)
    }

    fun showMonth(month: YearMonth) {
        visibleMonth = month
    }

    // ---- tasks ----
    fun addTask(title: String) {
        val clean = title.trim()
        if (clean.isNotEmpty()) {
            tasks.add(Task(newId(), selectedDate, clean))
            persist()
        }
    }

    fun toggleTask(id: Long) {
        val i = tasks.indexOfFirst { it.id == id }
        if (i >= 0) {
            tasks[i] = tasks[i].copy(done = !tasks[i].done)
            persist()
        }
    }

    fun deleteTask(id: Long) {
        tasks.removeAll { it.id == id }
        persist()
    }

    // ---- notes ----
    fun noteFor(date: LocalDate): String = notes[date] ?: ""

    fun setNote(date: LocalDate, text: String) {
        if (text.isEmpty()) notes.remove(date) else notes[date] = text
        persist()
    }

    // ---- trackers (variables) ----
    fun trackerById(id: Long?): Tracker? = trackers.firstOrNull { it.id == id }

    fun addTracker(
        name: String,
        kind: TrackerKind,
        unit: String,
        target: Double?,
        colorIndex: Int
    ): Boolean {
        val clean = name.trim()
        if (clean.isEmpty()) return false
        trackers.add(Tracker(newId(), clean, kind, unit.trim(), target, colorIndex))
        persist()
        return true
    }

    fun archiveTracker(id: Long) {
        val i = trackers.indexOfFirst { it.id == id }
        if (i >= 0) {
            trackers[i] = trackers[i].copy(archived = true)
            persist()
        }
    }

    fun unarchiveTracker(id: Long) {
        val i = trackers.indexOfFirst { it.id == id }
        if (i >= 0) {
            trackers[i] = trackers[i].copy(archived = false)
            persist()
        }
    }

    fun deleteTracker(id: Long) {
        trackers.removeAll { it.id == id }
        entries.removeAll { it.trackerId == id }
        for (i in sessions.indices) {
            if (sessions[i].trackerId == id) sessions[i] = sessions[i].copy(trackerId = null)
        }
        if (swTrackerId == id) swTrackerId = null
        persist()
    }

    fun addEntry(trackerId: Long, date: LocalDate, value: Double, note: String = "") {
        entries.add(TrackerEntry(newId(), trackerId, date, value, note))
        persist()
    }

    fun deleteEntry(id: Long) {
        entries.removeAll { it.id == id }
        persist()
    }

    fun setYesNo(trackerId: Long, date: LocalDate, done: Boolean) {
        entries.removeAll { it.trackerId == trackerId && it.date == date }
        if (done) entries.add(TrackerEntry(newId(), trackerId, date, 1.0))
        persist()
    }

    fun totalFor(trackerId: Long, date: LocalDate): Double =
        entries.filter { it.trackerId == trackerId && it.date == date }.sumOf { it.value }

    // ---- stopwatch ----
    fun swElapsed(now: Long): Long =
        swAccumulated + if (swStartMillis != 0L) (now - swStartMillis).coerceAtLeast(0L) else 0L

    fun swStart() {
        if (swRunning) return
        swStartMillis = System.currentTimeMillis()
        persist()
    }

    fun swPause() {
        if (!swRunning) return
        swAccumulated = swElapsed(System.currentTimeMillis())
        swStartMillis = 0L
        persist()
    }

    fun swReset() {
        swAccumulated = 0L
        swStartMillis = 0L
        persist()
    }

    fun swSetLabel(name: String, trackerId: Long?) {
        swName = name
        swTrackerId = trackerId
        persist()
    }

    /** Pre-selects a variable for the stopwatch, but only if the stopwatch is idle. */
    fun swPrepare(trackerId: Long) {
        if (!swRunning && swAccumulated == 0L) {
            swName = trackerById(trackerId)?.name ?: ""
            swTrackerId = trackerId
            persist()
        }
    }

    fun swSave(): Boolean {
        val now = System.currentTimeMillis()
        val total = swElapsed(now)
        if (total < 1000L) return false
        val tracker = trackerById(swTrackerId)
        val label = swName.trim().ifEmpty { tracker?.name ?: "Session" }
        val today = LocalDate.now()

        val sessionId = newId()
        var entryId: Long? = null
        if (tracker != null && tracker.kind == TrackerKind.DURATION) {
            val newEntryId = newId()
            entries.add(TrackerEntry(newEntryId, tracker.id, today, total / 60000.0, "Stopwatch: $label"))
            entryId = newEntryId
        }
        sessions.add(0, TimeSession(sessionId, label, tracker?.id, today, now, total, entryId))

        swAccumulated = 0L
        swStartMillis = 0L
        persist()
        return true
    }

    fun deleteSession(id: Long) {
        val session = sessions.firstOrNull { it.id == id }
        sessions.removeAll { it.id == id }
        // Also remove the tracker record this session created, so totals stay correct.
        session?.entryId?.let { linked -> entries.removeAll { it.id == linked } }
        persist()
    }
}