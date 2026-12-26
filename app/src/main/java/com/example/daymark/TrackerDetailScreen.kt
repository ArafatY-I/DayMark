package com.example.daymark

import androidx.compose.foundation.background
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun TrackerDetailScreen(
    state: DaymarkState,
    trackerId: Long,
    onBack: () -> Unit,
    onOpenStopwatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tracker = state.trackers.firstOrNull { it.id == trackerId }
    if (tracker == null) {
        LaunchedEffect(Unit) { onBack() }
    } else {
        TrackerDetailContent(state, tracker, onBack, onOpenStopwatch, modifier)
    }
}

@Composable
private fun TrackerDetailContent(
    state: DaymarkState,
    tracker: Tracker,
    onBack: () -> Unit,
    onOpenStopwatch: () -> Unit,
    modifier: Modifier
) {
    val date = state.selectedDate
    val color = trackerColor(tracker.colorIndex)
    val total = state.totalFor(tracker.id, date)
    val dayEntries = state.entries.filter { it.trackerId == tracker.id && it.date == date }

    var hours by remember { mutableStateOf("") }
    var minutes by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(Modifier.fillMaxWidth()) { Spacer(Modifier.weight(1f)); Button(onClick = onBack) { Text("Done") } }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(14.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(10.dp))
            Text(
                tracker.name,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            "${tracker.kind.label} · ${tracker.targetLabel()}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // ---- date picker row ----
        Spacer(Modifier.height(12.dp))
        SoftCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { state.selectDate(date.minusDays(1)) }) { Text("‹") }
                Text(
                    date.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { state.selectDate(date.plusDays(1)) }) { Text("›") }
            }
            if (date != LocalDate.now()) {
                TextButton(onClick = { state.selectDate(LocalDate.now()) }) {
                    Text("Jump to today")
                }
            }
        }

        // ---- summary + progress ----
        Spacer(Modifier.height(12.dp))
        SoftCard {
            val summary = if (tracker.kind == TrackerKind.YES_NO) {
                if (total > 0) "Done" else "Not done yet"
            } else {
                tracker.formatValue(total)
            }
            Text(
                summary,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            val target = tracker.target
            if (target != null && target > 0 && tracker.kind != TrackerKind.YES_NO) {
                Spacer(Modifier.height(8.dp))
                val fraction = (total / target).coerceIn(0.0, 1.0).toFloat()
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = color,
                    trackColor = color.copy(alpha = 0.2f)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${(total / target * 100).toInt()}% of ${tracker.formatValue(target)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ---- add a record ----
        Spacer(Modifier.height(12.dp))
        SoftCard {
            Text(
                "Log it",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            when (tracker.kind) {
                TrackerKind.YES_NO -> {
                    val done = total > 0
                    Button(onClick = { state.setYesNo(tracker.id, date, !done) }) {
                        Text(if (done) "Mark as not done" else "Mark as done")
                    }
                }
                TrackerKind.DURATION -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hours,
                            onValueChange = { hours = it },
                            label = { Text("Hours") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minutes,
                            onValueChange = { minutes = it },
                            label = { Text("Minutes") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                else -> {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = {
                            Text(
                                if (tracker.unit.isBlank()) "Amount"
                                else "Amount (${tracker.unit})"
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (tracker.kind != TrackerKind.YES_NO) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        val value = if (tracker.kind == TrackerKind.DURATION) {
                            (hours.replace(',', '.').toDoubleOrNull() ?: 0.0) * 60 +
                                    (minutes.toDoubleOrNull() ?: 0.0)
                        } else {
                            amount.replace(',', '.').toDoubleOrNull() ?: 0.0
                        }
                        if (value > 0) {
                            state.addEntry(tracker.id, date, value, note.trim())
                            hours = ""
                            minutes = ""
                            amount = ""
                            note = ""
                        }
                    }) { Text("Add") }
                    if (tracker.kind == TrackerKind.COUNT) {
                        OutlinedButton(onClick = { state.addEntry(tracker.id, date, 1.0) }) {
                            Text("+1")
                        }
                    }
                    if (tracker.kind == TrackerKind.DURATION) {
                        OutlinedButton(onClick = {
                            state.swPrepare(tracker.id)
                            onOpenStopwatch()
                        }) { Text("Time it") }
                    }
                }
            }
        }

        // ---- records for this day ----
        if (tracker.kind != TrackerKind.YES_NO) {
            Spacer(Modifier.height(12.dp))
            SoftCard {
                SectionHeader("Logged this day")
                if (dayEntries.isEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Nothing logged for this day yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                dayEntries.forEach { e ->
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(tracker.formatValue(e.value), fontWeight = FontWeight.SemiBold)
                            if (e.note.isNotBlank()) {
                                Text(
                                    e.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(onClick = { state.deleteEntry(e.id) }) { Text("✕") }
                    }
                }
            }
        }

        // ---- last 7 days ----
        Spacer(Modifier.height(12.dp))
        SoftCard {
            SectionHeader("Last 7 days")
            Spacer(Modifier.height(8.dp))
            val days = (6 downTo 0).map { date.minusDays(it.toLong()) }
            val totals = days.map { state.totalFor(tracker.id, it) }
            val maxValue = maxOf(totals.maxOrNull() ?: 0.0, tracker.target ?: 0.0, 1.0)
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                days.forEachIndexed { i, d ->
                    Column(
                        Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        val barHeight = (80 * (totals[i] / maxValue)).coerceAtLeast(3.0)
                        Box(
                            Modifier
                                .width(18.dp)
                                .height(barHeight.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (totals[i] > 0) color else color.copy(alpha = 0.2f))
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // ---- archive / delete ----
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                state.archiveTracker(tracker.id)
                onBack()
            }) { Text("Archive") }
            OutlinedButton(onClick = { confirmDelete = true }) { Text("Delete tracker")}
        }
        Spacer(Modifier.height(24.dp))
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${tracker.name}?") },
            text = { Text("This also deletes everything you logged for it.") },
            confirmButton = {
                TextButton(onClick = {
                    state.deleteTracker(tracker.id)
                    onBack()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}