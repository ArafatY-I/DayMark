package com.example.daymark

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private fun formatSpan(ms: Long): String {
    val seconds = ms / 1000
    return if (seconds < 60) "${seconds}s" else formatMinutes(seconds / 60.0)
}

/** Shows the stopwatch sessions saved on the selected date, grouped by variable. */
@Composable
fun TimeLogCard(state: DaymarkState) {
    val sessions = state.sessions.filter { it.date == state.selectedDate }
    val total = sessions.sumOf { it.durationMillis }
    val groups = sessions.groupBy { it.trackerId?.toString() ?: ("name:" + it.name.lowercase()) }

    SoftCard {
        SectionHeader("Time tracked")
        Spacer(Modifier.height(4.dp))
        if (sessions.isEmpty()) {
            Text(
                "No stopwatch time saved for this day.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                formatSpan(total),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            groups.values.forEach { list ->
                val first = list.first()
                val label = state.trackerById(first.trackerId)?.name ?: first.name
                val count = list.size
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(
                        "$count ${if (count == 1) "session" else "sessions"} · " +
                                formatSpan(list.sumOf { it.durationMillis }),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                list.forEach { s ->
                    val extra = if (s.name != label) " · ${s.name}" else ""
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            formatClock(s.durationMillis) + extra,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { state.deleteSession(s.id) }) { Text("✕") }
                    }
                }
            }
        }
    }
}