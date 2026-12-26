package com.example.daymark

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(
    state: DaymarkState,
    onOpenCalendar: () -> Unit,
    onOpenTrackers: () -> Unit,
    onOpenTracker: (Long) -> Unit,
    onOpenNote: () -> Unit,
    onOpenReminders: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hour = LocalTime.now().hour
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
    val dateLabel = state.selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMMM d")).uppercase()
    val monthLabel = state.selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
    val activeTrackers = state.trackers.filter { !it.archived }

    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        // ---- app name on the left, reminders bell on the right ----
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "D",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                "Daymark",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .clickable(onClick = onOpenReminders),
                contentAlignment = Alignment.Center
            ) {
                Text("🔔", fontSize = 18.sp)
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            dateLabel,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            "A little progress is still progress.",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            "$greeting, ${state.profile.name}. Make today count, one thing at a time.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // ---- your week ----
        Spacer(Modifier.height(16.dp))
        SoftCard {
            SectionHeader("Your week", actionLabel = "$monthLabel ›", onAction = onOpenCalendar)
            Spacer(Modifier.height(8.dp))
            DateStrip(state.selectedDate, onDateClick = state::selectDate)
        }

        // ---- how much of the day has passed ----
        Spacer(Modifier.height(12.dp))
        DayProgressCard()

        // ---- tasks ----
        Spacer(Modifier.height(12.dp))
        SoftCard { TaskSection(state) }

        // ---- trackers ----
        Spacer(Modifier.height(12.dp))
        SoftCard {
            SectionHeader(
                "Your trackers",
                actionLabel = "+ Add new",
                onAction = onOpenTrackers
            )
            Spacer(Modifier.height(8.dp))
            if (activeTrackers.isEmpty()) {
                Text(
                    "Track something like Sleep or Exercise, then log it here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeTrackers.take(3).forEach { tracker ->
                        TrackerTile(
                            tracker = tracker,
                            value = state.totalFor(tracker.id, state.selectedDate),
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenTracker(tracker.id) }
                        )
                    }
                }
                if (activeTrackers.size > 3) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "+${activeTrackers.size - 3} more in Trackers",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable(onClick = onOpenTrackers)
                    )
                }
            }
        }

        // ---- note ----
        Spacer(Modifier.height(12.dp))
        NoteRow(state, onOpenNote)

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun TrackerTile(
    tracker: Tracker,
    value: Double,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val color = trackerColor(tracker.colorIndex)
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(color.copy(alpha = 0.15f))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Text(
            tracker.formatValue(value),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            tracker.name,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            tracker.targetLabel(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}