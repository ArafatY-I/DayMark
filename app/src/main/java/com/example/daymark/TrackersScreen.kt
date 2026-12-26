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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@Composable
fun TrackersScreen(
    state: DaymarkState,
    timer: FocusTimer,
    onOpenTracker: (Long) -> Unit,
    onOpenStopwatch: () -> Unit,
    onOpenTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = state.trackers.filter { !it.archived }
    val archived = state.trackers.filter { it.archived }
    val today = LocalDate.now()

    val swNow = rememberNow(state.swRunning)
    val swElapsed = state.swElapsed(swNow)
    val timerNow = rememberNow(timer.running)
    val timerRemaining = timer.remaining(timerNow)

    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text(
            "Your trackers",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Measure what matters to you.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // ---- stopwatch and timer ----
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SoftCard(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenStopwatch),
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    "STOPWATCH",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    formatClock(swElapsed),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    when {
                        state.swRunning -> "Running"
                        swElapsed > 0 -> "Paused"
                        else -> "Tap to start"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            SoftCard(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenTimer),
                containerColor = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Text(
                    "TIMER",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    formatCountdown(timerRemaining),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    timer.justFinished
                        ?: ((if (timer.mode == TimerMode.FOCUS) "Focus" else "Break") +
                                (if (timer.running) " · running" else " · ready")),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    maxLines = 2
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        CreateTrackerCard(state)

        Spacer(Modifier.height(12.dp))
        SoftCard {
            SectionHeader("What you're tracking")
            if (active.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Nothing yet. Add something above, like Sleep or Exercise.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            active.forEach { tracker ->
                TrackerRow(
                    tracker = tracker,
                    todayValue = state.totalFor(tracker.id, today),
                    onClick = { onOpenTracker(tracker.id) }
                )
            }
        }

        if (archived.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            SoftCard {
                SectionHeader("Archived")
                archived.forEach { tracker ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onOpenTracker(tracker.id) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tracker.name, modifier = Modifier.weight(1f))
                        TextButton(onClick = { state.unarchiveTracker(tracker.id) }) {
                            Text("Restore")
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun TrackerRow(tracker: Tracker, todayValue: Double, onClick: () -> Unit) {
    val color = trackerColor(tracker.colorIndex)
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(tracker.name, fontWeight = FontWeight.SemiBold)
            Text(
                "${tracker.kind.label} · ${tracker.targetLabel()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            tracker.formatValue(todayValue),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CreateTrackerCard(state: DaymarkState) {
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(TrackerKind.DURATION) }
    var unit by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var colorIndex by remember { mutableStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }

    SoftCard {
        Text(
            "Track something new",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            "Sleep, water, reading, workouts, anything you like.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("What do you want to track?") },
            placeholder = { Text("e.g. Sleep, Water, Reading") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))
        Text("How do you measure it?", style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(6.dp))
        ChipRow {
            TrackerKind.entries.forEach { k ->
                ChoiceChip(k.label, kind == k, onClick = { kind = k })
            }
        }

        Spacer(Modifier.height(8.dp))
        when (kind) {
            TrackerKind.DURATION -> Text(
                "You'll log time in hours and minutes.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TrackerKind.YES_NO -> Text(
                "You'll mark it done or not done each day.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            else -> OutlinedTextField(
                value = unit,
                onValueChange = { unit = it },
                label = { Text("Unit (optional)") },
                placeholder = { Text("e.g. pages, ml, km, kg") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (kind != TrackerKind.YES_NO) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = target,
                onValueChange = { target = it },
                label = {
                    Text(
                        if (kind == TrackerKind.DURATION) "Daily goal in hours (optional)"
                        else "Daily goal (optional)"
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(12.dp))
        Text("Pick a color", style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(6.dp))
        ColorSwatches(colorIndex) { colorIndex = it }

        error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                val parsed = target.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }
                val finalTarget = when (kind) {
                    TrackerKind.YES_NO -> null
                    TrackerKind.DURATION -> parsed?.times(60)
                    else -> parsed
                }
                val finalUnit =
                    if (kind == TrackerKind.NUMBER || kind == TrackerKind.COUNT) unit else ""
                val ok = state.addTracker(name, kind, finalUnit, finalTarget, colorIndex)
                if (ok) {
                    name = ""
                    unit = ""
                    target = ""
                    error = null
                } else {
                    error = "Give it a name first."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Start tracking") }
    }
}