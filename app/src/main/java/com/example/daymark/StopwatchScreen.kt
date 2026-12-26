package com.example.daymark

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** The current time in milliseconds. It updates 4 times a second while [running] is true. */
@Composable
fun rememberNow(running: Boolean): Long {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(running) {
        now = System.currentTimeMillis()
        while (running) {
            delay(250)
            now = System.currentTimeMillis()
        }
    }
    return now
}

@Composable
fun StopwatchScreen(
    state: DaymarkState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val now = rememberNow(state.swRunning)
    val elapsed = state.swElapsed(now)
    val durationTrackers = state.trackers.filter { !it.archived && it.kind == TrackerKind.DURATION }
    val todayMs = state.sessions.filter { it.date == LocalDate.now() }.sumOf { it.durationMillis }
    val allMs = state.sessions.sumOf { it.durationMillis }
    var message by remember { mutableStateOf<String?>(null) }

    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(Modifier.fillMaxWidth()) { Spacer(Modifier.weight(1f)); Button(onClick = onBack) { Text("Done") } }
        Text(
            "Stopwatch",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Time anything: sleep, exercise, studying, reading.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(12.dp))
        SoftCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
            Text(
                formatClock(elapsed),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                when {
                    state.swRunning -> "Running"
                    elapsed > 0 -> "Paused"
                    else -> "Ready"
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { if (state.swRunning) state.swPause() else state.swStart() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        when {
                            state.swRunning -> "Pause"
                            elapsed > 0 -> "Resume"
                            else -> "Start"
                        }
                    )
                }
                OutlinedButton(
                    onClick = { state.swReset() },
                    enabled = elapsed > 0,
                    modifier = Modifier.weight(1f)
                ) { Text("Reset") }
            }
        }

        Spacer(Modifier.height(12.dp))
        SoftCard {
            Text(
                "What are you timing?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = state.swName,
                onValueChange = { state.swSetLabel(it, state.swTrackerId) },
                label = { Text("Session name") },
                placeholder = { Text("e.g. Coding, Reading, Morning run") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Count this time toward a tracker:",
                style = MaterialTheme.typography.labelMedium
            )
            Spacer(Modifier.height(6.dp))
            ChipRow {
                ChoiceChip(
                    "None",
                    state.swTrackerId == null,
                    onClick = { state.swSetLabel(state.swName, null) }
                )
                durationTrackers.forEach { t ->
                    ChoiceChip(
                        t.name,
                        state.swTrackerId == t.id,
                        onClick = { state.swSetLabel(t.name, t.id) }
                    )
                }
            }
            if (durationTrackers.isEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Add a Time tracker (like Sleep) in the Trackers tab to link sessions to it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    message = if (state.swSave()) "Session saved." else "Run the stopwatch first."
                },
                enabled = elapsed >= 1000,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save session") }
            message?.let {
                Spacer(Modifier.height(6.dp))
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        SoftCard {
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Today",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        formatMinutes(todayMs / 60000.0),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        "All time",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        formatMinutes(allMs / 60000.0),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        SoftCard {
            SectionHeader("Session history")
            if (state.sessions.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "No saved sessions yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            state.sessions.take(50).forEach { s ->
                val linked = state.trackerById(s.trackerId)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(s.name, fontWeight = FontWeight.SemiBold)
                        Text(
                            s.date.format(DateTimeFormatter.ofPattern("EEE, MMM d")) +
                                    (if (linked != null) " · ${linked.name}" else ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(formatClock(s.durationMillis), fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = { state.deleteSession(s.id) }) { Text("✕") }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}