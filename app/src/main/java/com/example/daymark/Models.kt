package com.example.daymark

import java.time.LocalDate
import kotlin.math.roundToLong

data class Task(
    val id: Long,
    val date: LocalDate,
    val title: String,
    val done: Boolean = false
)

enum class TrackerKind(val label: String) {
    DURATION("Time"),
    NUMBER("Number"),
    COUNT("Count"),
    YES_NO("Yes / No")
}

data class Tracker(
    val id: Long,
    val name: String,
    val kind: TrackerKind,
    val unit: String,
    val target: Double?,      // daily goal. For DURATION it is stored in minutes.
    val colorIndex: Int,
    val archived: Boolean = false
)

data class TrackerEntry(
    val id: Long,
    val trackerId: Long,
    val date: LocalDate,
    val value: Double,        // DURATION = minutes, YES_NO = 1.0
    val note: String = ""
)

data class TimeSession(
    val id: Long,
    val name: String,
    val trackerId: Long?,
    val date: LocalDate,
    val endMillis: Long,
    val durationMillis: Long,
    val entryId: Long? = null   // the tracker record this session created, if any
)

fun trimNumber(v: Double): String =
    if (v % 1.0 == 0.0) v.toLong().toString() else "%.1f".format(v)

fun formatClock(ms: Long): String {
    val totalSeconds = ms / 1000
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return "%02d:%02d:%02d".format(h, m, s)
}

fun formatMinutes(minutes: Double): String {
    val total = minutes.roundToLong()
    val h = total / 60
    val m = total % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "$m min"
    }
}

fun Tracker.formatValue(value: Double): String = when (kind) {
    TrackerKind.DURATION -> formatMinutes(value)
    TrackerKind.YES_NO -> if (value > 0) "Done" else "Not done"
    else -> "${trimNumber(value)} $unit".trim()
}

fun Tracker.targetLabel(): String =
    if (target == null || kind == TrackerKind.YES_NO) "No goal"
    else "Goal ${formatValue(target)}"